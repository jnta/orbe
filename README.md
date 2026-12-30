# Orbe

O Orbe é um sistema pessoal de gestão da rotina que reúne finanças, saúde e estudos, com a promessa de tornar o invisível visível: a IA ajuda a registrar acontecimentos e destaca mudanças que podem ser conferidas nos dados de origem.

Projeto pessoal de `jnta`, em português brasileiro, para uso individual em desktop e celular.

## Estado atual

**Walking skeleton Tasks/Focus validado por Jonata em 29/12/2026 (v0.1) + Hoje real (#7) e Captura textual global (#8) em `main` (em homologação).** O recorte entrega o caminho completo UI → API → PostgreSQL → UI: login local por sessão em cookie (com botão acessível de mostrar/ocultar senha), criar/ver/concluir tarefa, iniciar/pausar/retomar/encerrar foco, histórico de sessões com duração trabalhada, troca de rota sem perder o relógio e restauração da sessão ativa no reload. Hoje (`/`) traz data local, próximo compromisso em destaque sem evidência, foco em andamento, próxima tarefa, indicadores separados (foco realizado, tempo reservado na agenda e tarefas concluídas), agenda do dia com criar/remover e `Desfazer`, e descoberta contextual (`Orbe · Sinal`) apenas com evidência mínima (≥4 dias em cada uma das duas janelas de 7 dias comparadas), com registros de origem e sem causalidade. A Captura textual global fica no shell em qualquer rota autenticada (botão `+ Capturar` e atalho `C` fora de campos/diálogo), abre `<dialog>` acessível sem pausar o foco em andamento, interpreta texto em português por adapter determinístico atrás da porta `InterpretadorDeCaptura` (sem IA/rede), preserva o texto original, mantém rascunho editável no backend entre fechar/recarregar, sinaliza inválido/ambíguo/duplicata/estudo pendente sem bloquear os prontos e confirma explicitamente apenas itens `Tarefa` prontos com idempotência; itens `Estudo` ficam editáveis e pendentes até o #9. O polimento de frontend (#15, PR #17, `1b9ca29`, em homologação) corrige o shell recolhido/mobile, navegação com títulos/foco/404, estados compartilhados, validação de Login, botões/tokens e o diálogo de Captura no mobile, sem alterar API/schema/regras de produto.

O scaffold Flutter antigo (Orbe v1 / Orbit) foi removido. Os documentos antigos seguem em [docs/legacy-orbit/](docs/legacy-orbit/README.md) apenas como histórico.

Fora do escopo deste recorte: Pomodoro configurável, fila do dia, outros domínios (Finanças, Saúde, Estudos/#9 e confirmação de itens de estudo na captura), IA/Assistente e adapter de modelo externo, captura por voz/foto/arquivo, offline com IndexedDB/outbox, Pluggy/Open Finance, exportação/restauração completa, multiusuário/passkey e personalização de painéis.

## Estrutura do monorepo

```text
orbe/
  backend/      # Java 25 + Spring Boot 4.2.1 (monólito modular: shared, identity, tasks, today, capture)
  frontend/     # Vite 8 + React 19 + TypeScript strict + TanStack Router/Query (PWA shell)
  docs/         # PRD, ADRs, plano do walking skeleton, Design System 2.0, legacy
  scripts/      # exportação do OpenAPI e execução do stack/e2e
  Makefile      # check, integration, build, e2e, gate-pr, mutation, openapi
```

Backend em módulos Spring Modulith (`dev.jnta.orbe.shared`, `identity`, `tasks`, `today`, `capture`) com ports/adapters, domínio em Java puro, PostgreSQL + Flyway (migrações `db/migration`), Error Prone + NullAway, Spotless, ArchUnit/Modulith, JUnit 5 + AssertJ + jqwik, Testcontainers e PIT. Frontend com tokens do Design System 2.0 (`frontend/src/design-system/tokens.css`), cliente gerado do OpenAPI em `frontend/src/api/generated/` (não editar à mão) e shell PWA mínimo (`manifest.webmanifest` + service worker apenas para assets shell).

## Fluxo de UI/UX e frontend

Todo trabalho de interface — design (Orbe · Vitrine), implementação (Orbe · Obra) e review/QA visual (Orbe · Prova) — deve carregar e usar a skill **`taste-impeccable`** antes de propor, implementar ou validar tela, além de seguir o [Design System 2.0](docs/design-system/README.md) e a acessibilidade (teclado, foco visível, alvos ≥44px, estado por texto/ícone além da cor). O template de issue do fluxo está em [.github/ISSUE_TEMPLATE/fluxo-orbe.md](.github/ISSUE_TEMPLATE/fluxo-orbe.md).

## Como rodar localmente

Pré-requisitos: Java 25, Docker (PostgreSQL via Testcontainers/e2e e para subir o banco local), Node.js ≥ 22.12 e npm.

### Provisionamento do usuário local (sem credenciais versionadas)

Não existe registro público nem usuário/senha padrão no repositório. O único usuário é provisionado na subida do backend a partir de `ORBE_SEED_USERNAME` e `ORBE_SEED_PASSWORD`; a senha é gravada apenas como hash Argon2id no PostgreSQL. Sem as duas variáveis, o app sobe avisando no log e o login fica indisponível até provisionar.

1. Exporte os segredos apenas no seu shell (ou em `.env` ignorado; veja [.env.example](.env.example)):

   ```bash
   export ORBE_DB_USER=orbe
   export ORBE_DB_PASSWORD='<defina-uma-senha-local-forte>'
   export ORBE_SEED_USERNAME='<defina-o-usuario-local>'
   export ORBE_SEED_PASSWORD='<defina-uma-senha-forte-para-o-login>'
   # Apenas em HTTP local; o padrão do app é ORBE_COOKIE_SECURE=true.
   export ORBE_COOKIE_SECURE=false
   ```

2. Suba um PostgreSQL local descartável:

   ```bash
   docker run --rm --name orbe-pg \
     -e POSTGRES_DB=orbe -e POSTGRES_USER="$ORBE_DB_USER" -e POSTGRES_PASSWORD="$ORBE_DB_PASSWORD" \
     -p 5432:5432 postgres:17-alpine
   ```

3. Rode o backend (migrações Flyway aplicadas na subida; padrão `http://localhost:8080`):

   ```bash
   cd backend && ./gradlew bootRun --console=plain
   ```

4. Em outro terminal, rode o frontend (proxy de `/api` para `http://localhost:8080`):

   ```bash
   cd frontend && npm install && npm run dev
   ```

Abra `http://localhost:5173`, entre com o usuário/senha definidos no passo 1 e use Hoje, Tasks e a captura global (`+ Capturar` ou `C`). Variáveis opcionais: `ORBE_DB_URL` (padrão `jdbc:postgresql://localhost:5432/orbe`), `ORBE_PORT` (padrão `8080`) e `ORBE_TIMEZONE` (fuso do dia local, padrão `America/Sao_Paulo`).

### Segurança e sessão

- Sessão de servidor em cookie `JSESSIONID` `HttpOnly`, `SameSite=Lax` e `Secure` por padrão (`ORBE_COOKIE_SECURE=false` só para HTTP local).
- CSRF ativo em todas as mutações: `GET /api/v1/auth/session` emite o cookie `XSRF-TOKEN`; o cliente envia `X-XSRF-TOKEN` nos POSTs. `POST /api/v1/auth/login` recebe JSON `{username, password}` e `POST /api/v1/auth/logout` encerra a sessão.
- No login, o campo Senha tem botão `type="button"` de mostrar/ocultar (ícones de olho do DS 2.0, alvo ≥44px, foco visível, `aria-label` alternando “Mostrar senha”/“Ocultar senha” e `aria-pressed`), operável por clique e teclado sem perder valor nem foco.
- Senha com Argon2id; limite de tentativas de login em memória (5 falhas em 5 na janela bloqueiam por 1 minuto, retorno 429 com Problem Details). O limitador normaliza a chave (caixa/trim/tamanho), expira entradas antigas e tem teto de 1.024 chaves, para não crescer sem limite com nomes enviados pelo cliente.
- Rotas de dados sem sessão retornam 401 com Problem Details (RFC 9457). Erros de domínio/validação/rota seguem o mesmo formato (`type`, `title`, `status`, `detail`, `instance`, além de `erros` em validação de campos).

### API e OpenAPI

Rotas versionadas em `/api/v1`:

| Método | Rota | Uso |
| --- | --- | --- |
| GET | `/api/v1/auth/session` | Sessão atual + emissão do cookie CSRF |
| POST | `/api/v1/auth/login` | Login local (JSON) |
| POST | `/api/v1/auth/logout` | Encerra a sessão (204) |
| GET/POST | `/api/v1/tarefas` | Lista / cria tarefa |
| POST | `/api/v1/tarefas/{id}/concluir` | Conclui tarefa (idempotente; exige foco encerrado) |
| GET | `/api/v1/foco/ativa` | Sessão ativa/pausada, se houver |
| POST | `/api/v1/foco/iniciar` | Inicia foco (`{tarefaId}`; idempotente na mesma tarefa) |
| POST | `/api/v1/foco/{id}/pausar` | Pausa |
| POST | `/api/v1/foco/{id}/retomar` | Retoma |
| POST | `/api/v1/foco/{id}/encerrar` | Encerra (idempotente; não conclui a tarefa) |
| GET | `/api/v1/foco/historico` | Sessões encerradas com duração trabalhada |
| GET | `/api/v1/hoje` | Leitura do dia: agenda, próximo compromisso, próxima tarefa, indicadores (`0` observado × `null`) e descoberta contextual |
| POST | `/api/v1/hoje/compromissos` | Cria compromisso no dia local (`{titulo, inicio, fim?}`, horários `HH:mm`) |
| DELETE | `/api/v1/hoje/compromissos/{id}` | Remove compromisso (204; a UI oferece `Desfazer` recriando) |
| GET | `/api/v1/capturas/rascunho` | Rascunho de captura aberto, se houver (`{captura: ... \| null}`) |
| POST | `/api/v1/capturas` | Interpreta texto em português e cria/replaya rascunho (`{texto, chaveIdempotencia}`; 201/200, 400/409) |
| PATCH | `/api/v1/capturas/{id}/itens/{itemId}` | Edita tipo/título/estimativa/URL de um item e recalcula status/erros |
| POST | `/api/v1/capturas/{id}/itens/{itemId}/manter-como-novo` | Marca duplicata para ser mantida como nova (`forcarNovo`) |
| POST | `/api/v1/capturas/{id}/itens/{itemId}/confirmar-interpretacao` | Resolve ambiguidade do item |
| DELETE | `/api/v1/capturas/{id}/itens/{itemId}` | Descarta um item do rascunho sem gravar no domínio |
| POST | `/api/v1/capturas/{id}/confirmar` | Confirma explicitamente tarefas prontas, idempotente (`{chaveIdempotencia}`; cria pendências restantes) |
| DELETE | `/api/v1/capturas/{id}` | Descarta rascunho aberto e itens sem gravar no domínio (204) |

O contrato OpenAPI 3.1 gerado pelo backend fica em [frontend/openapi/orbe-v1.json](frontend/openapi/orbe-v1.json) e o cliente em `frontend/src/api/generated/`. O contrato documenta as respostas de erro `ProblemDetails` (400/401/403/404/409/429 conforme a rota) e os campos obrigatórios/anuláveis (ex.: `RespostaSessao.usuario`, `SessaoAtivaResposta.sessao`, `SessaoFocoResposta.encerradaEm`, `IntervaloResposta.fimEm`, `HojeResposta.proximoCompromisso/proximaTarefa/descoberta`, os indicadores numéricos do dia, `RascunhoResposta.captura`, `ConfirmacaoResposta.captura` e `ItemCapturaResposta.estimativaMinutos/referenciaUrl`). Regras e decisões de Hoje em [docs/planos/hoje-real.md](docs/planos/hoje-real.md) e de Captura em [docs/planos/captura-textual.md](docs/planos/captura-textual.md). Para regenerar (sobe PostgreSQL descartável em Docker e o backend temporariamente):

```bash
make openapi   # scripts/export-openapi.sh + npm run api:generate
```

A exportação grava em arquivo temporário e só substitui o contrato versionado após `/v3/api-docs` responder HTTP 200; a geração do cliente acontece em diretório temporário vazio e substitui `src/api/generated/` por inteiro, evitando arquivos órfãos.

### Relógio de foco no cliente

A regra de duração continua exclusivamente no backend, calculada a partir dos intervalos persistidos. O frontend exibe `duracaoTrabalhadaMs` devolvido pelo servidor como base e, somente enquanto a sessão está `ativa`, soma o delta monotônico de apresentação desde a resposta usando `performance.now()` (imune a relógio de parede atrasado/adiantado). Sessão `pausada` não avança; no reload a base vem de nova resposta do servidor. O cliente não recalcula intervalos nem pausas. Abrir/fechar a captura global ou trocar de rota não pausa nem encerra o foco em andamento.

## Verificação e gates

Estratégia completa no [ADR 0002](docs/adr/0002-verificacao-gates.md). Comandos reais na raiz:

| Comando | O que roda |
| --- | --- |
| `make check` | Backend: compilação com Error Prone + NullAway, Spotless, ArchUnit, Spring Modulith `verify`, domínio JUnit 5 + AssertJ + jqwik. Frontend: `tsc --noEmit` strict, ESLint, Prettier, Knip, dependency-cruiser, Vitest. |
| `make integration` | Testcontainers PostgreSQL real: migrações Flyway (identity, tasks, today, capture), adapters JDBC, casos de uso, duração com pausa e recorte diário, idempotência de iniciar/encerrar, auth/CSRF/401, 401 após logout, 429 do rate limit, CRUD/validação/CSRF de compromissos, agregação e descoberta de Hoje, captura (interpretação inclusive acentos em caixa alta, edição/validação, parcial, duplicata, estudo pendente, idempotência de criação/confirmação sob concorrência sem 500/duplicatas, descarte, OpenAPI), isolamento Modulith/ArchUnit. |
| `make build` | `bootJar` + build de produção do frontend (Vite). |
| `make e2e` | Build + Playwright + axe default no fluxo crítico de Tasks/Focus (login → criar tarefa → iniciar → pausar → retomar → trocar rota → reload com timer restaurado/avançando → encerrar → reload → histórico/concluir), em Hoje (sem evidência com zero observado, validação acessível, criar/remover/desfazer/persistir; com evidência abrindo/fechando registros por teclado com período e sem causalidade), em Captura (botão/atalho `C`, foco/Esc, foco em andamento correndo, interpretar por `Ctrl+Enter`, editar/inválido, duplicata/estudo pendentes sem bloquear, confirmar parcial, rascunho preservado no reload, revisar pendentes, descartar com confirmação; validação vazia, erro/retry mantendo texto; geometria/rodapé/rail mobile) e no polimento de shell/navegação/estados (shell recolhido com foco/pendência e persistência, shell mobile compacto/320px, títulos/foco/ativo/back/404, validação de Login, erro inicial de Hoje sem esqueleto de data, erro/carregando de Tasks e anúncio de sucesso), em 1440×900 e 390×844, com backend real e PostgreSQL descartável. |
| `make gate-pr` | `check` + `integration` + `e2e`. |
| `make mutation` | PIT em `dev.jnta.orbe.tasks.domain` (gate profundo; threshold 85%). |

O e2e gera credenciais descartáveis por execução (`scripts/e2e.mjs`), sobe PostgreSQL 17 e o jar do backend via `scripts/e2e-backend.sh`, e usa Vite preview com proxy para `/api`; nada é fixo no repositório. Requer Docker e o Chromium do Playwright (`cd frontend && npx playwright install chromium`).

### Tempos medidos (gate de PR)

Medição em 30/12/2026, máquina de desenvolvimento de 16 threads (i7-1260P, 15 GiB RAM), executando sob o wrapper `heavy-run` do time (escopo com limite de 10G/1400%). Inclui atualização incremental e build real; primeira execução baixa dependências e não representa o caminho quente.

| Etapa | Comando | Tempo real |
| --- | --- | --- |
| Check local | `make check` | 16,45 s (backend Gradle up-to-date; frontend completo) |
| Gate de PR do zero | `make clean && make gate-pr` | 141,35 s (e2e 14/14 em ~66 s) |
| Gate de PR completo (aquecido) | `make gate-pr` | 91,03 s (e2e 14/14 em ~66 s) |
| Gate profundo (PIT) | `make mutation` | 18,96 s |

O gate local fica bem abaixo do alvo de ~90 s e o gate de PR completo abaixo do alvo de ~8–10 min. Contagens atuais: 99 testes rápidos de backend (domínio/arquitetura/Modulith), 20 testes de integração, 36 testes Vitest no frontend (10 arquivos) e 14 execuções e2e (7 cenários × 1440×900 e 390×844) com axe default sem violações. PIT em `tasks.domain`: 143 mutantes, 131 mortos (**92%**), 174/174 linhas cobertas, threshold 85%.

Limitações conhecidas deste recorte: sessão e limite de tentativas vivem em memória (um processo; limitador com TTL e teto de chaves); indicadores de Hoje são anuláveis no contrato/UI, mas no backend atual estão sempre disponíveis e retornam `0` observado sem registros; Hoje não atualiza sozinho na virada da meia-noite; a captura mantém um único rascunho aberto por servidor, itens `Estudo` ficam pendentes até o #9, não há `Desfazer` pós-confirmar nem tela de histórico de capturas, a interpretação é determinística (sem IA/rede, sem extração de URL) e o PIT profundo cobre apenas `tasks.domain`; o polimento de frontend não criou tokens DS 2.1 (ícones 16/20 via `Icone` e sucesso com `--orbe-action`), o toast de Desfazer não pausa o timeout em hover/focus (o foco é preservado se sumir) e `interactive-widget`/teclado virtual real não foram validados em aparelho físico; o PWA cobre shell/assets e não implementa dados offline/outbox; o e2e local exige Docker no host; não há testes contra provedores externos (nenhum foi integrado).

## Documentação

| Documento | Conteúdo |
| --- | --- |
| [PRD 0.1](docs/prd.md) | Visão, jornada, escopo funcional, regras de cálculo, qualidade e pilotos |
| [ADR 0001 — Stack e arquitetura](docs/adr/0001-stack-arquitetura.md) | Monorepo, módulos, persistência, auth, sync offline seletivo, IA/Pluggy por portas |
| [ADR 0002 — Verificação e gates](docs/adr/0002-verificacao-gates.md) | Ferramentas, camadas de teste, orçamento de tempo e gates |
| [Plano do walking skeleton Tasks/Focus](docs/planos/walking-skeleton-tasks-focus.md) | Escopo, critérios de aceite, passos e evidências |
| [Plano técnico — Hoje real (#7)](docs/planos/hoje-real.md) | Módulo `today`, API pública de `tasks`, regras de cálculo/descoberta, contrato `0` × `null`, UI e evidências |
| [Plano técnico — Captura textual global (#8)](docs/planos/captura-textual.md) | Módulo `capture`, `InterpretadorDeCaptura` determinístico, regras de status/duplicata/idempotência, contrato REST, UI e evidências |
| [Plano UX/UI — Rotina diária](docs/planos/rotina-diaria.md) | Plano e protótipo aprovados de Hoje, Captura e Estudos |
| [Plano de polimento de frontend (#15)](docs/planos/polimento-frontend.md) | Diagnóstico e especificação (Vitrine) + implementação, decisões e evidências (Obra) de shell/menu, padronização visual e mobile |
| [Design System 2.0](docs/design-system/README.md) | Tokens, marca, Inter + OFL e HTML de referência |
| [Legacy Orbit](docs/legacy-orbit/README.md) | Documentos antigos supersedidos |

## O que ainda está em aberto

- Provedor bancário definitivo (Pluggy Passport é candidato) e validação de acesso pessoal ao Open Finance.
- Hospedagem do servidor pessoal e topologia de implantação.
- Grau exato de offline por módulo e política de conflitos fina.
- Experiência completa de Tasks (Pomodoro configurável, fila do dia) e personalização de painéis.

Decisões novas ou mudanças de direção devem ser registradas em ADR em `docs/adr/`.
