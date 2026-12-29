# ADR 0002 — Estratégia de verificação e gates

- **Status:** aceito (direção confirmada por Jonata em 29/12/2026)
- **Data:** 29/12/2026

## Contexto

O Orbe tem regras de cálculo que precisam ser confiáveis (tempo de foco com pausas, saldo após vencimentos, autonomia da reserva, sono que cruza a meia-noite, idempotência de extrato) e um frontend grande o suficiente para acumular acoplamento e código morto. Ao mesmo tempo é um projeto pessoal: a máquina também é usada para outros trabalhos, então o gate precisa ser rápido e provar o que importa, sem uma pirâmide de testes cerimonial.

A estratégia é **estático primeiro, domínio rápido, integração enxuta, mutação nos módulos críticos e e2e só no que quebra o usuário**.

## Decisão

### 1. Pirâmide enxuta por tipo de risco

| Camada | O que prova | Ferramenta | Onde roda |
| --- | --- | --- | --- |
| Estático backend | tipos/nulidade, estilo, camadas e fronteiras | Error Prone + NullAway, Spotless, ArchUnit, Spring Modulith `verify()` | todo PR |
| Domínio backend | regras e cálculos, casos de borda e propriedades | JUnit 5 + AssertJ + **jqwik** | todo PR |
| Integração backend | SQL/Flyway, mapeamentos, adapters HTTP, idempotência | Testcontainers PostgreSQL + MockWebServer/WireMock quando houver HTTP | PR (alvo enxuto) |
| Mutação backend | força dos testes dos módulos críticos | **PIT (pitest)** em `tasks` (cálculo de foco) e `finance` (saldo/autonomia/extrato) | agendado/antes de release |
| Estático frontend | tipos, lint, dependências, código morto, fronteiras | TypeScript strict, ESLint, Prettier, Knip, dependency-cruiser | todo PR |
| Unit/componente frontend | lógica de apresentação, formulários e acessibilidade básica | Vitest + Testing Library | todo PR |
| E2E | fluxos críticos funcionando de ponta a ponta | Playwright + axe-core | PR (smoke crítico) / agendado (ampliado) |

Regras:

- **Sem teste inútil.** Não duplicar regra no frontend para depois testar duas vezes; não testar getter/setter, DTO ou framework. Cada teste tem nome de comportamento e falha por um motivo real.
- **Regras de cálculo são testadas no domínio com jqwik + exemplos.** Propriedades obrigatórias: soma de intervalos trabalhados ignora pausas; pausa não gera tempo negativo; encerrar sessão preserva a tarefa; relógio sobrevive a troca de módulo/reload; saldo/autonomia respeitam as definições do PRD; "sem registro" ≠ zero; reimportar extrato não duplica.
- **Determinismo:** tempo e aleatoriedade injetados (`Clock`, geradores fixos); nenhum `sleep` em teste; datas em UTC nas bordas e `LocalDate` no domínio conforme o significado.
- **Integração enxuta:** Testcontainers sobe um PostgreSQL compartilhado por suíte (reuso), sem H2; controllers são testados pelo adapter/caso de uso + contrato, não com dezenas de testes de serialização.
- **PIT** não vira meta de cobertura global: roda só nos pacotes de regra dos módulos críticos e gateia mutantes sobreviventes relevantes (threshold acordado ao introduzir o módulo; falha se cair).
- **Playwright + axe** cobre apenas os fluxos críticos (ex.: walking skeleton de Tasks/Focus; depois captura e importação de extrato), contra backend real/teste com banco limpo. Auditoria de acessibilidade roda no fluxo coberto — teclado, foco visível, nomes acessíveis e contraste dos tokens.
- **Nada de teste desabilitado/afrouxado para passar.** Check que falha é corrigido na causa; exceção precisa de justificativa curta no código/PR e data para reavaliar.

### 2. Gates e orçamento de tempo

O gate tem três velocidades; a soma do caminho rápido fica abaixo de ~3 minutos em máquina aquecida, e o PR completo abaixo de ~8–10 minutos. Se estourar, corta-se escopo do gate (mais coisa para o agendado), não se reduz a prova.

1. **`check` local (a cada edição, alvo ≤ 90 s em máquina aquecida):**
   - backend: compilação, Spotless check, Error Prone/NullAway, ArchUnit/Modulith verify e testes de domínio (JUnit + jqwik);
   - frontend: `tsc --noEmit`, ESLint, Prettier check, Knip, dependency-cruiser e Vitest.
   - Um script na raiz (`make check` ou script documentado no README) orquestra os dois lados.
2. **Gate de PR (obrigatório para merge, alvo ≤ 8–10 min em CI local/runner):**
   - tudo do `check`;
   - integração backend com Testcontainers PostgreSQL (migrações + adapters dos módulos tocados);
   - build de produção do frontend (`vite build`);
   - Playwright + axe do caminho crítico do recorte atual.
3. **Gate profundo (agendado/noturno e antes de release; não bloqueia cada push):**
   - PIT nos módulos críticos;
   - suíte Playwright ampliada (matriz desktop/celular relevante, 390×844 e 1440×900);
   - dependências: auditoria de vulnerabilidades e atualização;
   - restauração de backup exportado validada com dados de teste.

**Orçamento e disciplina:** medir e registrar o tempo do gate ao introduzir cada ferramenta; ferramenta que não pega defeito real em duas iterações sai ou vai para o gate profundo. Relatório de cobertura não é gate; mutação e comportamento são.

### 3. Configuração esperada no walking skeleton

- Backend: Gradle com tasks `check` (Spotless + Error Prone/NullAway + ArchUnit/Modulith + testes rápidos) e `integrationTest` separada; PIT em task dedicada (`mutationTest`).
- Frontend: scripts `check` (`tsc`, lint, format, knip, dependency-cruiser, Vitest), `build`, `e2e` e `e2e:a11y`; configuração Playwright com webServer apontando para backend de teste.
- CI (ou script local equivalente) rodando o gate de PR em cada branch de trabalho.

## Consequências

- Regras de negócio críticas passam a ter prova forte e rápida; UI tem garantia de contrato/types e um e2e real nos fluxos que importam.
- Ferramentas extras (Knip, dependency-cruiser, PIT, jqwik, Testcontainers) exigem configuração inicial e manutenção; entram no primeiro recorte já com o caminho de escape para o gate profundo se o tempo estourar.
- O gate profundo cobre dívida de mutação/e2e sem transformar cada push em espera longa.
