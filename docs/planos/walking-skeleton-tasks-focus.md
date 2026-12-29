# Plano — Walking skeleton Tasks/Focus

- **Status:** concluído, homologado e aceito por Jonata em 29/12/2026 (“já validei”); PR #3 mergeado em `main` (`c55e4d1`) e ajuste UI do login (issue #4, PR #5) mergeado em `e30c31f`
- **Data:** 29/12/2026
- **Base:** [PRD 0.1](../prd.md), [ADR 0001](../adr/0001-stack-arquitetura.md), [ADR 0002](../adr/0002-verificacao-gates.md)

## Objetivo

Provar o caminho completo de ponta a ponta no menor recorte útil: **criar uma tarefa → iniciar foco → pausar/retomar → encerrar → sessão persistida e visível no histórico**, com stack real (Java 25/Spring Boot 4.2.x, PostgreSQL/Flyway, React 19/Vite 8/TypeScript strict, OpenAPI gerado, tokens do DS 2.0) e gates verdes.

É um walking skeleton: todas as camadas existem e conversam, mas com escopo mínimo. Nada de IA, Open Finance, offline amplo ou outros domínios.

## Regras de produto que o recorte deve honrar

- Tempo de foco soma os intervalos efetivamente trabalhados; pausas são descontadas e não podem gerar tempo negativo.
- Encerrar uma sessão preserva a tarefa até o usuário concluí-la (encerrar foco ≠ concluir tarefa).
- Trocar de módulo/rota mantém o relógio ativo; recarregar a página restaura a sessão ativa a partir do servidor.
- Dados ausentes aparecem como “Sem registro”; zero é um valor observado.
- Acesso exige autenticação; o recorte pode ter um único usuário provisionado localmente, sem tela de cadastro.

## Escopo (entra)

### Backend

1. **Esqueleto do monorepo** conforme ADR 0001: `backend/` Gradle Kotlin DSL + `frontend/` Vite; remover o scaffold Flutter antigo nesta mudança (primeiro recorte de implementação) ou em commit imediatamente anterior, sem tocar em `.agents/`, `.claude/`, `.cursor/`, `.windsurf/`.
2. **`identity` mínimo:** usuário único provisionado por configuração/seed local, login por sessão de servidor (cookie), proteção de rotas; sem registro público.
3. **`tasks` (domínio + application + adapters):**
   - Tarefa: `id`, `titulo`, `status` (`aberta`/`concluida`), `criadaEm`, `atualizadaEm`, `versao`.
   - Sessão de foco: `id`, `tarefaId`, `iniciadaEm`, `encerradaEm?`, `status` (`ativa`/`pausada`/`encerrada`), intervalos de trabalho e pausas (com instantes), duração trabalhada calculada em Java puro.
   - Casos de uso: criar/listar/concluir tarefa; iniciar foco (uma sessão ativa por vez), pausar, retomar, encerrar; consultar sessão ativa e histórico.
   - API REST versionada (`/api/v1`), contrato OpenAPI gerado; erros com Problem Details.
4. **Persistência:** migrações Flyway `tasks` (`tarefas`, `sessoes_foco`, `intervalos_sessao`) e `identity`; constraints e versão otimista; PostgreSQL via Testcontainers na integração.
5. **Fronteiras verificadas:** Spring Modulith + ArchUnit no build; domínio sem imports de Spring/JPA.

### Frontend

6. **App shell PWA mínimo:** rotas `/login`, `/` (Hoje placeholder simples que mostra a tarefa em foco e link para Tasks), `/tasks` (lista + criação + histórico de sessões). Design System 2.0 (`tokens.css`, `data-orbe="global"`, componentes acessíveis) e navegação entre módulos/rotas sem desmontar o estado do foco.
7. **Cliente de API gerado** do OpenAPI do backend (TanStack Query para cache/mutações), com tratamento de erro e estado vazio "Sem registro".
8. **Tela de Tasks/Focus:** criar tarefa (título obrigatório), iniciar foco a partir da tarefa, ver relógio, pausar/retomar, encerrar e ver sessão no histórico com duração trabalhada; concluir tarefa separada de encerrar foco.
9. **Persistência da sessão ativa:** ao recarregar, o app consulta a sessão ativa e retoma a exibição do tempo decorrido (calculado a partir dos intervalos, não de um `setInterval` acumulado).

### Verificação

10. **Backend:** Error Prone + NullAway, Spotless, ArchUnit/Modulith; JUnit 5 + AssertJ + jqwik para regras de foco (soma de intervalos, pausas descontadas, pausa/retomada múltipla, encerrar preserva tarefa, não-negatividade, monotonicidade); integração enxuta com Testcontainers (migração + casos de uso + idempotência de iniciar/encerrar); PIT configurado em `tasks.domain` como gate profundo.
11. **Frontend:** TS strict, ESLint, Prettier, Knip, dependency-cruiser, Vitest para lógica de exibição; Playwright + axe no fluxo crítico (login → criar tarefa → iniciar → pausar → retomar → trocar de rota → encerrar → recarregar → histórico), em 390×844 e 1440×900.
12. **Gate de PR** conforme ADR 0002 com orçamento medido e registrado no README.

## Fora do escopo deste recorte

- Pomodoro configurável (ciclos/durações), fila do dia, prioridades, etiquetas e recorrência.
- Outros módulos (Hoje completo, Captura, Finanças, Saúde, Estudos) e IA/Assistente.
- Sincronização offline com IndexedDB/outbox (o modelo de dados nasce compatível, mas a fila offline fica para o recorte seguinte de Tasks).
- Pluggy/Open Finance, importação de extrato, exportação/restauração completa.
- Multiusuário, passkey/OIDC e personalização de painéis.

## Critérios de aceite (conferíveis)

1. Subir backend + PostgreSQL com migrações aplicadas e frontend com login funcional para o usuário provisionado; rotas de dados sem sessão retornam 401.
2. Criar uma tarefa pela UI e vê-la persistida após reload.
3. Iniciar foco na tarefa, pausar por um intervalo conhecido, retomar e encerrar; a duração trabalhada persistida é a soma dos intervalos ativos, sem contar pausas (prova em teste de domínio + integração).
4. Trocar de rota/módulo durante foco não perde o relógio; recarregar a página mostra a sessão ativa retomada do servidor.
5. Encerrar a sessão mantém a tarefa aberta; concluir a tarefa é ação separada e aparece no histórico.
6. Lista vazia/sem sessões exibe "Sem registro"; histórico mostra sessões encerradas com duração.
7. `check` do backend e do frontend passam; gate de PR passa com integração Testcontainers e Playwright + axe do fluxo crítico; PIT de `tasks.domain` configurado e rodando no gate profundo sem mutantes relevantes sobreviventes.
8. README documenta comandos reais, tempos do gate e como provisionar o usuário local sem credenciais versionadas.

## Ordem sugerida de execução

1. Remover/congelar scaffold Flutter e criar esqueletos `backend` e `frontend` com checks estáticos mínimos (um commit).
2. Domínio `tasks` + testes JUnit/jqwik das regras de foco + ArchUnit/Modulith (um commit).
3. Flyway/PostgreSQL + adapters + casos de uso + contrato OpenAPI + integração Testcontainers (um commit).
4. `identity` mínimo + login por sessão (um commit).
5. Shell React/DS 2.0 + cliente gerado + telas Tasks/Focus (um commit).
6. E2E Playwright + axe, PIT, scripts de gate e documentação de comandos/tempos (um commit).

## Riscos e pontos de atenção

- **Orçamento do gate:** se integração/e2e estourar tempo, mover E2E ampliado para o gate profundo mantendo o fluxo crítico no PR.
- **Auth mínimo:** o login local usa senha provisionada por configuração/seed com sessão de servidor, conforme o ADR 0001; não deixar autenticação para depois do primeiro e2e e nunca versionar credenciais.
- **Relógio:** usar `Clock` injetado e calcular a partir de intervalos persistidos; nunca confiar em contador em memória.
- **Escopo:** o recorte só está pronto quando o caminho completo UI → API → Postgres → UI passa; módulos extras devem esperar.

## Evidências da implementação (29/12/2026)

- **Branch/worktree:** `feat/walking-skeleton-tasks-focus` em `/home/jnta/Documents/Code/worktrees/orbe-walking-skeleton-tasks-focus`, derivada de `origin/main` (`9980a03`).
- **Commits focados:** `08d1115` (remoção do Flutter + esqueletos/configs), `b0c6485` (domínio tasks + jqwik), `e922169` (Flyway/PostgreSQL, adapters JDBC, `/api/v1` e OpenAPI), `b3ff0ea` (identity: login/sessão/CSRF/seed/rate limit + integração), `b3e5657` (frontend PWA/DS 2.0/Tasks-Focus/cliente gerado), seguido de `test/docs` (Playwright+axe, PIT, Makefile, README/AGENTS e este registro).
- **Checks reais (máquina aquecida, 16 threads, via `heavy-run`):** `make check` 8,17 s (backend 3,62 s; frontend 7,37 s), `make integration` 13,62 s, `make build` 3,47 s, `make e2e` 27,54 s (Playwright + axe em 1440×900 e 390×844), `make gate-pr` 37,06 s, `make mutation` 15,12 s (PIT em `tasks.domain`: 116/127 mortos = 91,3%, 158/158 linhas, threshold 85%; 11 sobreviventes em guardas defensivas de nulo/validação).
- **Critérios 1–8:** cobertos no README, nos testes de domínio/integração/e2e e no contrato gerado (`frontend/openapi/orbe-v1.json` → `frontend/src/api/generated/`).
- **Limitações:** sessão e limite de login em memória (processo único); PWA só shell/assets (sem offline IndexedDB/outbox); e2e exige Docker local; nenhuma integração externa (IA/Open Finance) foi incluída.

### Correções da revisão independente (29/12/2026)

- **Commits:** `5fbcad7` (contrato OpenAPI documentado: Problem Details, obrigatórios e anuláveis, spec 3.1 + cliente regenerado), `1467f7c` (higiene da geração/exportação: diretório temporário sem órfãos e export só substitui após HTTP 200), `20b2a5b` (relógio do frontend usa `duracaoTrabalhadaMs` do servidor + delta monotônico `performance.now()`; testes de formatação/tick; e2e prova timer restaurado e avançando após reload), `87aff7c` (limitador com TTL, normalização e teto de 1.024 chaves; integração cobre 401 após logout e 429 do rate limit), seguido do commit de evidências/tempos.
- **Checks reais após correções (máquina aquecida, via `heavy-run`):** `make check` 7,31 s (53 testes rápidos backend + 8 Vitest), `./gradlew integrationTest --rerun-tasks` 22,96 s (9 testes), `make build` 3,35 s, `make e2e` 28,33 s (2/2 viewports, axe zero violações), `make gate-pr` 38,03 s aquecido e 64,53 s do zero (`make clean && make gate-pr`), `make mutation` 14,74 s (PIT 116/127 = 91,3%, 158/158 linhas, threshold 85%, 11 sobreviventes em guardas defensivas de validação/nulo).
