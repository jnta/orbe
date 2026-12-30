# Plano técnico — Hoje real (#7)

- **Status:** concluído; revisão independente + verify APPROVE em `1b6a002`; PR #11 mergeado em `main` (`efcc915`, 30/12/2026); aguardando homologação de Jonata
- **Data:** 30/12/2026
- **Base:** `origin/main` em `35dc887` (PR #10 — plano UX/UI e protótipo da Rotina diária)
- **Issue:** [#7 Hoje real](https://github.com/jnta/orbe/issues/7)
- **Fontes:** [PRD](../prd.md), [ADR 0001](../adr/0001-stack-arquitetura.md), [ADR 0002](../adr/0002-verificacao-gates.md), [plano UX/UI da Rotina diária](rotina-diaria.md) §3/§6–§10, [Design System 2.0](../design-system/README.md) e skill `taste-impeccable` (modo Operate + DS 2.0 preservado)

## 1. Objetivo e escopo

Substituir o placeholder de **Hoje** (`/`) pela leitura real do dia: data local, prioridade (descoberta contextual quando houver evidência; senão próximo compromisso em destaque), foco em andamento, próxima tarefa, três indicadores estáveis (tempo de foco realizado hoje, tempo reservado na agenda e tarefas concluídas hoje), agenda do dia com criar/remover (remoção imediata com `Desfazer`) e descoberta contextual que abre os registros de origem.

Fora do escopo: os demais módulos (Captura #8, Estudos #9), IA/Assistente, offline/IndexedDB/outbox, outros dias da agenda, edição de compromisso, Pomodoro/fila do dia e alterações no fluxo de foco/tarefas existente.

## 2. Decisões confirmadas e assunções do plano técnico

### 2.1 Confirmadas (PRD, ADRs, issue #7 e decisões do líder em 30/12/2026)

- Tempo reservado ≠ tempo realizado; reservado soma apenas compromissos com início e fim, com aviso dos sem duração.
- `0` observado é distinto de `null`/ausente (`Sem registro`); zero aparece como `0`/`0 min` com legenda.
- Descoberta contextual só com evidência mínima: **≥ 4 dias com registro em cada uma das duas semanas comparadas** e diferença arredondada ao minuto **≠ 0**; período/comparação explícitos, registros de origem e nenhuma afirmação de causalidade.
- Sem evidência, `descoberta = null` e o próximo compromisso ocupa o destaque.
- Próxima tarefa = tarefa aberta mais antiga (ordem de criação; desempate por id).
- Remoção de compromisso = imediata com `Desfazer` (ação reversível de baixo risco).
- UI/UX segue o plano/protótipo aprovado, tokens do DS 2.0 e `taste-impeccable`; acessibilidade (teclado, foco visível, alvos ≥ 44px, estado por texto/ícone além da cor) e axe sem violações sérias/críticas.

### 2.2 Assunções técnicas registradas na implementação

- **Janelas da descoberta:** 7 dias completos terminando **ontem** (período recente chamado de “semana atual”) contra os 7 dias imediatamente anteriores. Em 29/12/2026 isso resulta em `22–28 dez` vs `15–21 dez`, exatamente como no protótipo aprovado. Assim o dia corrente não entra na evidência até amanhã e as duas janelas têm o mesmo tamanho.
- **Dia com registro:** dia local com duração de trabalho > 0 (pausas não contam; intervalo ativo é recortado no instante atual). Registros zerados são ignorados; registros duplicados do mesmo dia somam.
- **Próximo compromisso:** primeiro um compromisso em andamento (`início <= agora < fim`, somente com `fim` informado); se não houver, o primeiro com início `>= agora` (inclui compromisso sem fim). Compromisso sem fim já iniciado no passado não é tratado como em andamento nem como próximo (não se inventa duração).
- **Fuso/dia local:** `ZoneId` injetado via `orbe.tempo.fuso` (padrão `America/Sao_Paulo`, sobrescrevível por `ORBE_TIMEZONE`); relógio `Clock` injetado (`Clock.systemUTC()` em produção; `RelogioMutavel` nos testes).
- **Contrato de indicadores:** `focoTrabalhadoMs`, `tempoReservadoMs` e `tarefasConcluidasHoje` são campos obrigatórios e **anuláveis** no OpenAPI (`integer | null`), para distinguir `0` observado de `null`/indisponível. No recorte atual `today` sempre consegue calcular os três valores (retorna `0` observado quando não há registros); `null` permanece suportado no contrato e na apresentação (com testes de componente), sem ser confundido com zero.
- **Remoção/Desfazer:** o `DELETE` remove de fato; `Desfazer` recria o compromisso com os mesmos dados via `POST` (novo id, mesma semântica visível), com botão desabilitado enquanto restaura e aviso temporário de 8 s. O foco vai para o título da agenda após remover e o anúncio vai para região viva.
- **Horários do formulário:** o contrato usa `HH:mm` (string validada por `@Pattern`), compatível com `<input type="time">`; o domínio usa `LocalTime` e valida `fim > início` (fim estritamente posterior).

## 3. Arquitetura e fronteiras

### Backend

- Novo módulo Spring Modulith `dev.jnta.orbe.today`:
  - `today/domain`: `Compromisso`, `AgendaDoDia` (ordenação, próximo compromisso, resumo reservado), `RegraDeDescoberta` + `RegistroFocoDiario`/`ResultadoDeDescoberta` (evidência, janelas e registros), tudo em Java puro.
  - `today/application`: `ServicoHoje` (casos de uso e agregação), portas `CompromissoRepositorio` e DTOs internos `LeituraDeHoje`, `IndicadoresDoDia`.
  - `today/adapter/in`: `HojeController`, DTOs com `@Schema`/`@ApiResponses` (Problem Details) e validação Bean Validation.
  - `today/adapter/out`: `JdbcCompromissoRepositorio` (única tabela do módulo, `today_compromissos`).
- Migração Flyway `V202612300001__today_criar_compromissos.sql`: `today_compromissos` (`id`, `titulo`, `dia`, `inicio`, `fim`, `criado_em`, checks de título e `fim > inicio`, índice `dia/inicio/criado_em`). Nenhum módulo lê tabelas de outro.
- API pública de `tasks` (pacote base `dev.jnta.orbe.tasks`, exposto pelo Modulith):
  - `ConsultasDeTasks`: `proximaTarefaAberta()`, `focosPorDia(inicio, fim, fuso)` (apenas dias com duração > 0, em ordem crescente), `tarefasConcluidasNoDia(dia, fuso)`.
  - Projeções públicas `TarefaAbertaResumo` e `FocoDiario`.
  - Implementação interna `ServicoConsultasDeTasks` em `tasks.application`; `today` depende apenas do pacote base (verificado por ArchUnit e `ApplicationModules.verify()`).
  - Cálculo diário usa o novo método puro `SessaoFoco.duracaoTrabalhadaEntre(inicioJanela, fimJanela, agora)` / `IntervaloSessao.duracaoTrabalhoEntre(...)`: recorta intervalos que cruzam a meia-noite, ignora pausas, limita intervalo aberto ao agora e nunca retorna negativo. Nenhuma regra de foco é duplicada em `today`.
  - `proximaTarefaAberta`: `WHERE status = 'aberta' ORDER BY criada_em ASC, id ASC LIMIT 1`. `tarefasConcluidasNoDia`: `status = 'concluida'` com `atualizada_em` na janela local do dia (instante de conclusão). `listarTodas` de sessões é usado por `focosPorDia` (uso pessoal; volume pequeno).
- Relógio/fuso: `shared/config/ConfiguracaoDeTempo` provê `Clock` e `ZoneId` (`orbe.tempo.fuso`).
- OpenAPI 3.1: o customizer `ConfiguracaoOpenApi.ajustarReferenciasAnulaveis` generaliza a correção de `$ref` anulável para todos os schemas (`oneOf [$ref, {type: null}]`); o cliente TypeScript é regenerado por `npm run api:generate` (sem edição manual) e passa a ter campos obrigatórios e uniões `T | null`.

### Contrato REST (`/api/v1`)

| Método | Rota | Resposta / erros |
| --- | --- | --- |
| GET | `/api/v1/hoje` | 200 `HojeResposta`; 401/403 Problem Details |
| POST | `/api/v1/hoje/compromissos` | 201 `CompromissoResposta`; 400/401/403 Problem Details |
| DELETE | `/api/v1/hoje/compromissos/{id}` | 204; 400/401/403/404 Problem Details |

`HojeResposta`: `dia` (date), `geradoEm` (date-time), `compromissos` (ordenados), `proximoCompromisso` (nullable `{compromisso, emAndamento}`), `proximaTarefa` (nullable `{id, titulo}`), `indicadores` (`focoTrabalhadoMs`, `tempoReservadoMs`, `compromissosSemDuracao`, `tarefasConcluidasHoje`), `descoberta` (nullable com `periodoInicio/Fim`, `comparacaoInicio/Fim`, totais em ms, `diasComRegistroPeriodo/Comparacao` e `registros` com `dia`, `semana` atual/anterior e `duracaoMs`).

Criar compromisso: `{titulo, inicio, fim?}` com `titulo` 1–120, `inicio` `HH:mm`, `fim` opcional `HH:mm`; erros de validação usam `ProblemDetails` e `erros` por campo. O dia é atribuído pelo servidor ao dia local corrente.

## 4. Regras de cálculo (resumo reproduzível)

1. **Compromisso:** título trim não vazio ≤ 120; `fim` nulo ou estritamente posterior a `inicio`; dia local.
2. **Agenda:** ordenada por `inicio`, depois `criadoEm`, depois id. Próximo compromisso e reservado conforme §2.2; `tempoReservadoMs = Σ (fim - inicio)` apenas dos que têm fim; `compromissosSemDuracao` conta os demais.
3. **Foco do dia:** para cada dia local `[00:00, 24:00)` no fuso, somar a interseção de cada intervalo de trabalho com a janela, descontando pausas; intervalo aberto limitado a `agora`; nunca negativo. Se o dia não tem trabalho, não gera registro; o indicador de hoje usa `0` observado.
4. **Tarefas concluídas hoje:** contagem de tarefas com `status = concluida` cujo `atualizada_em` cai no dia local.
5. **Próxima tarefa:** tarefa aberta mais antiga por `criada_em` (desempate por id).
6. **Descoberta:** com `hoje`, `fimPeriodo = hoje - 1`, `inicioPeriodo = hoje - 7`, `fimComparacao = hoje - 8`, `inicioComparacao = hoje - 14`; filtrar registros com duração > 0 nessas janelas; exige ≥ 4 dias em cada; compara `round(totalMinutosPeriodo) != round(totalMinutosComparacao)`; se faltar evidência ou a diferença arredondada for zero, retorna `null`. Os registros de origem incluem ambas as janelas e a UI exibe a nota “Os dados mostram associação nos registros; não indicam causa.” e a legenda de evidência.

## 5. Frontend e Design System

- `TodayPage` substitui o placeholder em `/`, em `data-orbe="global"` e `data-density="contemplative"`, seguindo a ordem do plano: data longa + título → faixa de prioridade (descoberta ou próximo compromisso em destaque) → indicadores em 3 posições estáveis → agenda + próxima tarefa. No mobile (≤760px) tudo vira uma coluna na ordem briefing → prioridade → indicadores → agenda → próxima tarefa; sem overflow horizontal.
- Componentes apresentacionais em `modules/today/componentes.tsx` (`CartaoDescoberta`, `IndicadoresHoje`, `ListaCompromissos`, `FormularioCompromisso`) e helpers puros em `modules/today/formato.ts` (datas, período curto, duração, texto da descoberta sem causalidade). Tokens e componentes existentes do DS 2.0; ícones novos (`IconeMais`, `IconeRelogio`, `IconeInfo`, `IconeAlerta`, `IconeLixeira`, `IconeLivro`, `IconeX`, `IconeAtualizar`) no mesmo wrapper `aria-hidden`.
- **Estados:** carregando com esqueleto de altura reservada + `role="status"` “Carregando Hoje…”; erro total com alerta, `Última leitura às HH:MM` quando há leitura anterior em cache e `Tentar novamente` (o conteúdo anterior permanece); erro do cartão de foco com alerta/retry; vazios com `Sem registro` e ações (`Adicionar compromisso`, `Abrir Tasks`).
- **Descoberta:** `Abrir registros`/`Fechar registros` com `aria-expanded` e `aria-controls`; tabela semântica com `caption`, `th scope`, as duas semanas e totais; foco permanece no botão ao alternar por clique/teclado.
- **Agenda:** formulário inline com rótulos visíveis, `aria-invalid`, `aria-describedby="erro-compromisso"`, alerta com mensagens e foco no primeiro campo inválido; `time` nativo para início/fim; compromisso sem fim aparece com aviso e fica fora do reservado; remoção imediata com `Desfazer`, região viva de anúncio, toast com botão ≥44px e foco no título da agenda; `Desfazer` recria via API e restaura a lista.
- **Foco:** cartão de foco em andamento consome a query compartilhada (`opcoesFocoAtivo`), mostra estado (texto+ícone), título e cronômetro baseado no servidor + tick monotônico; o chip do shell continua fora da página, preservando o relógio ao trocar de rota. Próxima tarefa oferece `Iniciar foco` apenas sem foco ativo; com foco ativo explica e mantém `Abrir Tasks`.
- **Acessibilidade:** um `h1`, seções com títulos, listas reais, botões nativos, alvos ≥44px, foco visível global (`--orbe-focus`), texto além de cor, regiões vivas, `prefers-reduced-motion` preservado. Blocos 1440×900 e 390×844 verificados por e2e com axe default (sem filtro de tags), overflow horizontal e alvo ≥44px dos controles.

## 6. Testes e evidências

- **Domínio backend (JUnit 5 + AssertJ + jqwik):** `CompromissoTest`, `AgendaDoDiaTest` (próximo/reservado + propriedades), `RegraDeDescobertaTest` (janelas 22–28/15–21, evidência mínima, diferença arredondada, registros fora/duplicados + propriedade), `SessaoFocoJanelaTest` (recorte por meia-noite, pausas, ativo aberto, janela vazia/invertida + propriedade de partição). Total de testes rápidos backend (inclui domínio/arquitetura/Modulith): **78**, 0 falhas.
- **Integração (Testcontainers PostgreSQL 17):** Flyway com 3 migrações; `/api/v1/hoje` sem sessão 401; CRUD/validação/CSRF/404 de compromissos; próximo em andamento; indicadores `0` observados; agregação com tarefas/sessões e descoberta com evidência (totais 4 h vs 2 h, 4+4 dias, 8 registros); contrato OpenAPI publicado (rotas, Problem Details, `oneOf` anulável, required). **12 testes**, 0 falhas. ArchUnit verifica que `today` só acessa a API pública de `tasks` e `tasks` não depende de `today`; `ModulithTest` inclui `Today` e valida ausência de ciclos.
- **Frontend (Vitest + Testing Library):** `hoje-formato.test.ts` (datas/período/duração/zero vs <1min/texto da descoberta), `hoje-componentes.test.tsx` (descoberta expandir/recolher por clique e teclado, indicadores `0` × `Sem registro`/aviso sem duração, validação/foco/erro do formulário, lista vazia/remover), mais testes existentes de foco/login/componentes. **19 testes** em 5 arquivos, 0 falhas.
- **E2E (Playwright + axe default):** 3 testes × 2 viewports (1440×900 e 390×844) = **6 execuções**, 0 falhas: fluxo crítico Tasks/Focus com Hoje exibindo foco em andamento; Hoje sem evidência (zero observado, validação acessível, criar com/sem fim, remover + `Desfazer` + persistência, sem overflow, axe); Hoje com evidência (descoberta com período/registros, abrir/fechar por teclado, tabela com 8 registros, nota de associação sem causalidade, axe). axe default sem violações.
- **Checks reais (30/12/2026, via `heavy-run --project orbe`, máquina aquecida):**

| Check | Resultado | Tempo |
| --- | --- | --- |
| `make check` | PASS — 78 testes backend + 19 Vitest | 14,83 s |
| `make clean && make gate-pr` | PASS — check + 12 integração + build + e2e 6/6 (axe default) | 84,85 s |
| `make gate-pr` (aquecido) | PASS — e2e 6/6 (34,5 s) | 50,87 s |
| `make mutation` (PIT `tasks.domain`, threshold 85%) | PASS — 143 mutantes, 131 mortos (**92%**), 174/174 linhas | 15,76 s |

## 7. Limitações e pontos não cobertos

- Os campos numéricos dos indicadores são anuláveis no contrato e a UI tem estado `Sem registro` testado em componentes; no backend atual o cálculo está sempre disponível e retorna `0` observado quando não há registros (não há fonte externa que possa falhar parcialmente).
- `Hoje` é agregado em uma única leitura; só o cartão de foco tem erro/retry parcial próprio (além do erro total com última leitura preservada). Não há atualização automática na virada da meia-noite sem refetch/navegação.
- Compromissos são apenas do dia local corrente (sem criar/editar para outros dias); `Desfazer` recria com novo id (não preserva o id original), suficiente para a UX de recriação segura.
- E2E roda em Chromium emulando 390×844/1440×900 (não Safari/Firefox nem dispositivo físico); acessibilidade foi verificada por axe automatizado e teclado no fluxo, sem leitor de tela manual. HTTPS/`Secure` cookie atrás de proxy e dados de produção não foram exercitados.
- Demais módulos (Captura #8, Estudos #9), IA, offline/IndexedDB/outbox e PIT de `today` (o gate profundo atual cobre `tasks.domain`) ficam fora deste recorte.
