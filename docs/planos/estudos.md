# Plano técnico — Estudos (#9)

- **Status:** implementado na branch `feat/estudos` (worktree `/home/jnta/Documents/Code/worktrees/orbe-estudos`), 30/12/2026; aguardando revisão independente + verify da Orbe · Prova e decisão de PR/merge do 👑 Orbe
- **Data:** 30/12/2026
- **Base:** `origin/main` em `1cca7d3` (inclui Hoje real #7, Captura textual #8 corrigida e Polimento de frontend #15)
- **Issue:** [#9 Estudos — mesa de estudos, fila, referência externa, sessões e próxima revisão](https://github.com/jnta/orbe/issues/9)
- **Fontes:** [PRD](../prd.md) §3/§4/§8, [ADR 0001](../adr/0001-stack-arquitetura.md), [ADR 0002](../adr/0002-verificacao-gates.md), [plano UX/UI da Rotina diária](rotina-diaria.md) §5–§10, [plano de Captura](captura-textual.md), [plano de Hoje](hoje-real.md), [plano de Polimento](polimento-frontend.md) §10, [Design System 2.0](../design-system/README.md), protótipo em [docs/prototipos/rotina-diaria](../prototipos/rotina-diaria/index.html), issue #9 e comentários (decisão de modelagem de 30/12/2026) e skill `taste-impeccable` (modo Operate + DS 2.0 preservado)

## 1. Objetivo e escopo

Entregar a **mesa de Estudos** da Rotina diária: fila ordenável de itens de estudo (título, duração estimada, referência externa, posição, status e próxima revisão), realização de sessões de estudo com foco/intervalos reutilizados de `tasks`, histórico de sessões, resumo observado e extensão da **Captura (#8)** para confirmar itens `Estudo`.

**Critérios de produto cobertos:**

- O usuário autenticado cria, lista, reordena, remove (com `Desfazer` quando não há sessões ou confirmação inline quando há), conclui explicitamente e reabre itens.
- Sessões usam o foco/intervalos de `tasks` sem duplicar regra de tempo; duas sessões de 20 min resultam em **40 min estudados**, sem presumir domínio.
- Encerrar sessão não conclui o item por padrão; revisão opcional congela a leitura, `Cancelar` restaura o relógio, próxima revisão só muda quando informada, e a sugestão visual é `+7 dias` (nunca preenchida sozinha).
- Abrir referência externa em nova aba não pausa/encerra o foco; trocar de rota ou recarregar mantém o relógio global.
- Conflito com foco de tarefa ativo abre diálogo `Já existe um foco em andamento` com `Continuar foco atual` e `Encerrar e iniciar estudo` (encerrar foco não conclui a tarefa). Outra sessão de estudo ativa orienta encerrar/ir para a sessão.
- Estados carregando/erro com retry e última leitura em cache/fila vazia/zero observado × `Sem registro`; acessibilidade, DS 2.0, mobile 390×844 e desktop 1440×900 sem overflow.
- Captura confirma itens `Estudo` prontos criando o item de estudo e a tarefa compartilhada associada via API pública de `study`.

**Fora do escopo:** conteúdo/aulas/tutoria (permanecem externos), algoritmo adaptativo de revisão/espaçamento, proficiência/domínio, edição de título/estimativa/URL de item já criado, Pomodoro configurável, captura por voz/foto/arquivo, offline/outbox, alteração do foco de `tasks` além da API pública necessária.

## 2. Decisões confirmadas e assunções registradas

### 2.1 Decisão de modelagem aprovada por Jonata em 30/12/2026

> O módulo `study` é dono do item de estudo (título, duração estimada, referência externa, posição na fila, status, próxima revisão e sessões), referenciando a **tarefa compartilhada de `tasks` via `tarefaId`** pela API pública, reutilizando o foco/intervalos já validados (sem duplicar regra de tempo); a tarefa aparece em Tasks e na fila de Estudos. O #9 também habilita a confirmação de itens de Estudo na Captura (#8).

- **Fronteira de dados:** `study_itens` guarda o item e `tarefa_id` (unique), sem FK cross-module para `tarefas`; `study_sessoes` guarda apenas metadados de revisão por `sessao_foco_id` (unique), sem FK cross-module para `sessoes_foco`, e **não** armazena intervalos nem recalcula duração. A coerência referencial é garantida pelos casos de uso via API pública.
- **Dono da regra de tempo:** continua sendo `tasks` (`FocoDeTasks`/`ServicoFoco`/`SessaoFoco`/`IntervaloSessao`). `study` apenas inicia/pausa/retoma/encerra a sessão de foco pela API pública e lê a duração líquida e os horários calculados pelo servidor.
- **Tarefa compartilhada:** criar item de estudo cria a tarefa aberta correspondente por `ComandosDeTasks.criarTarefa`; concluir/concluir-na-revisão conclui a tarefa; reabrir reabre a tarefa. A tarefa aparece em Tasks e pode receber foco por lá; `study` não altera o status de tarefas por conta própria fora dessas transições.
- **Sessões encerradas por Tasks:** como o histórico de sessões de estudo é montado a partir das sessões de foco encerradas da tarefa (`FocoDeTasks.encerradasDaTarefa`) + metadados de revisão de `study_sessoes`, uma sessão de foco iniciada/encerrada em Tasks sobre a tarefa compartilhada também aparece no histórico e soma no tempo estudado (sem revisão registrada → `nao_informar`/sem dificuldade). Sessões encerradas por `/estudos` registram a revisão opcional e as transições explícitas. O status efetivo do item é reconciliado na leitura com o foco aberto atual (`em_foco` se a sessão aberta é da tarefa do item; senão `na_fila`, salvo `concluido`).

### 2.2 Decisões fechadas na implementação

- **Próxima revisão:** data manual opcional na criação ou ao encerrar sessão; a UI mostra dica `+7 dias` no encerramento, mas o campo nasce vazio e não é preenchido silenciosamente. Em branco não altera a revisão atual; não há cálculo adaptativo nem presunção de domínio. Revisão vencida (`< hoje` local) exibe texto + ícone `Revisão atrasada` sem bloquear a fila.
- **Encerramento e conclusão:** `POST /estudos/{id}/sessao/{sessaoFocoId}/encerrar` recebe `{decisaoConclusao?, dificuldade?, proximaRevisao?}`; `decisaoConclusao` aceita `nao_informar` (padrão), `concluir` (marca o item como `concluido` e conclui a tarefa compartilhada) ou `continua`. Encerrar sem escolha explícita mantém o item `na_fila`.
- **Duração mínima:** sessões com menos de **1 minuto** de trabalho líquido não são registradas (`400 Problem Details` no backend; o diálogo alerta e desabilita `Salvar e encerrar`). Zero observado continua sendo exibido como `0 min estudados · nenhuma sessão` quando não há sessões.
- **Congelamento do relógio:** ao clicar `Encerrar sessão` com foco ativo, o frontend pausa a sessão de foco via API antes de abrir a revisão; o diálogo mostra a leitura parada. `Cancelar` retoma se estava ativa (ou mantém pausada se já estava) e devolve o foco ao botão; os segundos gastos na revisão não entram no tempo trabalhado. Se a sessão já estava pausada, o diálogo abre direto com a duração pausada.
- **Reordenação:** movimentação adjacente (`cima`/`baixo`) por endpoint próprio, normalizando posições `0..n-1`; cada item alterado incrementa versão. Extremos devolvem `409`; a UI desabilita os botões e anuncia a nova posição preservando o foco no botão correspondente (ou no oposto quando o primeiro fica desabilitado no extremo). Itens concluídos permanecem visíveis na ordem atual com selo `Concluído` e `Reabrir`, e o primeiro item ativo (não concluído) é a próxima sessão.
- **Remoção:** `DELETE /estudos/{id}` faz soft delete (`removido_em`), remove os metadados de revisão de `study_sessoes` e mantém o item fora da fila/resumo; sem sessões a UI remove imediatamente e oferece `Desfazer` (restaura pelo mesmo `id`/`tarefaId`); com sessões pede confirmação inline (“Remover item e histórico de N sessões?”). A restauração só é permitida para itens sem sessões encerradas na tarefa (`409` caso contrário). A tarefa compartilhada e o histórico de foco em `tasks` não são apagados por `DELETE` (limitação registrada).
- **Foco de item ativo:** remover um item com sessão de estudo aberta devolve `409`; concluir com foco aberto devolve `409`; iniciar sessão em item concluído devolve `409`.
- **Abrir referência:** link nativo `target="_blank" rel="noopener noreferrer"` com texto visível `Abrir referência` + texto acessível informando nova aba e manutenção da sessão; nenhum handler de pausa/encerramento é chamado. O relógio global (chip do shell e cartão) continua pelo tempo do servidor.
- **Chip global:** quando o foco ativo pertence à tarefa de um item de estudo, o chip do shell aponta para `/estudos` (`Abrir Estudos`); caso contrário continua apontando para `/tasks`.
- **Captura (#8):** `status = pendente_estudo` foi removido. Estudo válido, sem duplicata e sem ambiguidade fica `pronto` e é confirmado como qualquer tarefa. A confirmação cria estudo e tarefa compartilhada na mesma transação via `ComandosDeEstudos.criarItem` + `ComandosDeTasks.criarTarefa`; duplicata compara também com estudos persistidos via `ConsultasDeEstudos.buscarPorTituloSemelhante` (estudo existente tem prioridade na mensagem “Já existe um estudo…”), além de tarefas e itens irmãos da captura. Idempotência/concorrência existentes foram preservadas e cobertas para confirmação mista estudo+tarefa.
- **CORS/CSRF/auth:** rotas `/api/v1/estudos/**` usam a mesma sessão em cookie e CSRF das demais; sem sessão retornam 401/403 em Problem Details. Nenhuma rota pública nova.

## 3. Arquitetura e fronteiras

### Backend

- Novo módulo Spring Modulith `dev.jnta.orbe.study`:
  - `study/domain` (Java puro): `ItemEstudo` (validação/normalização, transições de status, revisão, posição, remoção/restauração, versão), `StatusItemEstudo`, `DecisaoConclusao`, `Dificuldade`, `DirecaoMovimento`, `SessaoEstudo` (metadados persistidos), `SessaoRealizada` (visão com duração vinda de `tasks`), `ResumoDeEstudo` e `FilaDeEstudos` (ordenação, primeiro ativo, movimentação adjacente com normalização de posições, agregação/soma, revisão atrasada, duração mínima).
  - `study/application`: `ServicoEstudos` (implementa `ComandosDeEstudos`/`ConsultasDeEstudos` e casos de uso HTTP), `EstudoDetalhado`, `LeituraDeEstudos`, `SessaoAtivaDeEstudo`, `SessaoEncerradaDeEstudo`, `RevisaoDeEncerramento`, porta de saída `EstudoRepositorio`.
  - `study/adapter/out`: `JdbcEstudoRepositorio` (somente `study_itens` e `study_sessoes`; lock consultivo `pg_advisory_xact_lock` para operações de fila; lock de linha `FOR UPDATE` por item; atualização otimista por versão).
  - `study/adapter/in`: `EstudosController` (`/api/v1/estudos`), DTOs com `@Schema`, Bean Validation defensiva e `@ApiResponses` com `ProblemDetails`; ids de operação estáveis para geração do cliente.
  - APIs públicas do pacote base `dev.jnta.orbe.study`: `ComandosDeEstudos.criarItem(NovoItemDeEstudo)`, `ConsultasDeEstudos.buscarPorTituloSemelhante(titulo)`, `ItemEstudoCriado`, `EstudoResumo`, `NovoItemDeEstudo`.
- Migração Flyway `V202612300003__study_criar_tabelas.sql`:
  - `study_itens`: `id`, `tarefa_id` único, `titulo` (check não vazio), `estimativa_minutos` (check 1..1440), `referencia_url`, `posicao >= 0`, `status` (`na_fila|em_foco|concluido`), `proxima_revisao date`, `criado_em`, `atualizado_em`, `versao`, `removido_em`; índice parcial da fila ativa.
  - `study_sessoes`: `id`, `item_id` FK cascade, `sessao_foco_id` único, `decisao_conclusao` (`nao_informar|concluir|continua`), `dificuldade` (`tranquila|alguma_dificuldade|dificil`) anulável, `criada_em`; índice por item. Sem colunas de duração/intervalos: o tempo vem de `tasks`.
- API pública adicionada a `tasks` (pacote base `dev.jnta.orbe.tasks`, sem expor tipos internos):
  - `FocoDeTasks` + `FocoResumo`: `iniciar`, `pausar`, `retomar`, `encerrar` (idempotente), `ativa`, `buscar`, `encerradasDaTarefa`; implementação `ServicoFocoPublico` delega ao `ServicoFoco` existente. `SessaoFoco`/`IntervaloSessao`/`SessaoFocoResposta` continuam donos do cálculo de trabalho/pausa.
  - `ComandosDeTasks.concluirTarefa`/`reabrirTarefa` e `Tarefa.reabrir`/`ServicoTarefas.reabrir` para as transições compartilhadas; `ServicoFoco` ganhou consultas públicas por id/tarefa e `SessaoFocoRepositorio.listarEncerradasPorTarefa`.
- Integração da Captura:
  - `ServicoDeCaptura` injeta `ConsultasDeEstudos`/`ComandosDeEstudos`; `AvaliadorDeItens.avaliar` recebe também os títulos de estudos existentes; `StatusItemCaptura` perdeu `PENDENTE_ESTUDO`; `ServicoDeCaptura.confirmar` cria itens `TAREFA` e `ESTUDO` na ordem original usando as APIs públicas e grava o `referenciaId` do domínio de destino (id da tarefa ou id do item de estudo).
- Fronteiras verificadas:
  - ArchUnit: `study` só usa API pública de `tasks`; `capture` só usa APIs públicas de `tasks` e `study`; `tasks` não depende de `study`/`capture`/`today`; `study` e `today` não dependem de `capture`; `today` não depende de `study`.
  - Spring Modulith `ApplicationModules.verify()` inclui `Study` e verifica ausência de ciclos.

### Contrato REST (`/api/v1`)

Todas as rotas exigem sessão em cookie e mutações exigem `X-XSRF-TOKEN`. Erros seguem RFC 9457 (`ProblemDetails`) com 400/401/403/404/409 conforme a operação. O contrato OpenAPI 3.1 fica em [frontend/openapi/orbe-v1.json](../../frontend/openapi/orbe-v1.json), regenerado por `make openapi`, e o cliente em `frontend/src/api/generated/` (não editado à mão).

| Método | Rota | Sucesso | Erros principais |
| --- | --- | --- | --- |
| GET | `/api/v1/estudos` | 200 `EstudosResposta{itens, resumo{totalSessoes, totalDuracaoMs}}` | 401/403 |
| POST | `/api/v1/estudos` | 201 `ItemEstudoResposta` (cria item + tarefa) | 400 título/estimativa/URL; 401/403 |
| GET | `/api/v1/estudos/{id}` | 200 `ItemEstudoResposta` | 400; 401/403; 404 (inexistente/removido) |
| POST | `/api/v1/estudos/{id}/mover` | 200 `EstudosResposta` (fila reordenada) | 400 direção; 401/403; 404; 409 extremo/versão |
| DELETE | `/api/v1/estudos/{id}` | 204 | 400; 401/403; 404; 409 sessão de estudo aberta |
| POST | `/api/v1/estudos/{id}/restaurar` | 200 `ItemEstudoResposta` | 400; 401/403; 404; 409 item com sessões |
| POST | `/api/v1/estudos/{id}/concluir` | 200 `ItemEstudoResposta` | 400; 401/403; 404; 409 foco aberto/versão |
| POST | `/api/v1/estudos/{id}/reabrir` | 200 `ItemEstudoResposta` | 400; 401/403; 404; 409 versão |
| POST | `/api/v1/estudos/{id}/sessao/iniciar` | 200 `SessaoEstudoEmAndamentoResposta` | 400; 401/403; 404; 409 outro foco/item concluído/versão |
| POST | `/api/v1/estudos/{id}/sessao/{sessaoFocoId}/pausar` | 200 `SessaoEstudoEmAndamentoResposta` (idempotente se já pausada) | 400; 401/403; 404; 409 encerrada/versão |
| POST | `/api/v1/estudos/{id}/sessao/{sessaoFocoId}/retomar` | 200 `SessaoEstudoEmAndamentoResposta` (idempotente se já ativa) | 400; 401/403; 404; 409 encerrada/versão |
| POST | `/api/v1/estudos/{id}/sessao/{sessaoFocoId}/encerrar` | 200 `SessaoEstudoEncerradaResposta{item, sessao}` (idempotente pela sessão de foco) | 400 ids/opções ou <1 min; 401/403; 404; 409 sessão de outro item/registro/versão |

Schemas principais:

- `ItemEstudoResposta`: `id`, `tarefaId`, `titulo`, `estimativaMinutos` (nullable), `referenciaUrl` (nullable), `posicao`, `status` (`na_fila|em_foco|concluido` efetivo), `proximaRevisao` (date nullable), `criadoEm`, `atualizadoEm`, `versao`, `totalSessoes`, `totalDuracaoMs`, `sessoes[]`.
- `SessaoEstudoResposta`: `sessaoFocoId`, `iniciadaEm`, `encerradaEm`, `duracaoTrabalhadaMs`, `decisaoConclusao`, `dificuldade` (nullable).
- `SessaoEstudoEmAndamentoResposta`: `itemId`, `itemTitulo`, `sessaoFocoId`, `statusSessao` (`ativa|pausada`), `iniciadaEm`, `duracaoTrabalhadaMs`.
- `EstudosResposta`/`ResumoEstudoResposta`: fila ordenada + `totalSessoes`/`totalDuracaoMs` (0 observado quando vazio; nunca `null` no recorte atual).
- Requisições: `CriarItemEstudoRequisicao{titulo, estimativaMinutos?, referenciaUrl?, proximaRevisao?}`, `MoverItemEstudoRequisicao{direcao}`, `EncerrarSessaoEstudoRequisicao{decisaoConclusao?, dificuldade?, proximaRevisao?}`.

## 4. Regras de domínio e agregação

1. **Item:** título trim 1..200; estimativa opcional inteira 1..1440; referência opcional URL absoluta `http(s)` com host/autoridade ≤2000 (vazia → `null`); posição ≥0; próxima revisão opcional; versão ≥0. `posicao` de criação é `max(posicao)+1` sob lock consultivo da fila.
2. **Status:** persistido `na_fila`/`em_foco`/`concluido`; resposta usa status efetivo reconciliado com a sessão aberta atual. Iniciar sessão em item concluído é conflito. Encerrar com `concluir` marca `concluido` e conclui a tarefa; qualquer outra decisão volta para `na_fila`.
3. **Ordenação:** itens ativos ordenados por `posicao`, `criado_em`, `id`. Mover uma posição troca com o vizinho e renumera os itens alterados; versões dos não alterados são preservadas.
4. **Sessões e tempo:** cada sessão de estudo é uma sessão de foco de `tasks` para `tarefaId`. O backend chama `FocoDeTasks.encerrar` e recebe `duracaoTrabalhadaMs`/horários calculados por `SessaoFoco`/`IntervaloSessao` (pausas descontadas, nunca negativo). `study` não calcula intervalos. Exige-se ≥1 minuto líquido para registrar; replay do encerramento pela mesma `sessaoFocoId` devolve o resultado salvo.
5. **Agregação:** total do item e do resumo = soma das durações líquidas das sessões realizadas; duas sessões de 20 min = 40 min e 2 sessões. `0` sessões → `0 min estudados · nenhuma sessão`; ausência de estimativa/referência/revisão → `Sem registro`; fila vazia → `Sem registro`. `FilaDeEstudos.resumir` é puro e testado com jqwik (independe da ordem, nunca negativo).
6. **Revisão:** `proximaRevisao` só é alterada quando o campo vem preenchido no encerramento; `null` preserva a anterior. `revisaoAtrasada` é regra pura (`proximaRevisao < hoje local`). Sem algoritmo adaptativo.
7. **Remoção/restauração:** `remover` grava `removido_em` (soft delete) e apaga metadados de sessão do item; `restaurar` só permite item sem sessões encerradas e mantém `id`/`tarefaId`. A listagem ignora removidos e soma apenas itens ativos.

## 5. Frontend e Design System

- **Rota e shell:** `/estudos` registrada no TanStack Router; link `Estudos` na navegação (desktop e mobile, ordem `Hoje`, `Estudos`, `Tasks`) com `aria-current`, peso 700 e acento Lavender; shell e página usam `data-orbe="learn"`, página `data-density="immersive"`; título `Estudos · Orbe` via `useTituloPagina`; foco no `<h1>` após navegação SPA (padrão pós-#15). Mobile ≤760px em 3 abas cabe em 390px e 320px (gap/padding ajustados; e2e valida alvos ≥44px e ausência de overflow).
- **Layout desktop (1440×900):** cabeçalho → cartão de sessão em destaque → grade `Fila de estudos` (esquerda) + lateral `Resumo de estudo`/`Adicionar item` (direita), largura máxima 1040px herdada. **Mobile (390×844):** coluna única na ordem sessão → fila → resumo → formulário.
- **Cartão de sessão:** estados de foco (cronômetro `TempoDaSessao` com base do servidor + delta monotônico, selo Em foco/Pausada com ícone, estimativa, referência, `Pausar sessão`/`Retomar sessão`, `Encerrar sessão`), foco de tarefa em andamento (título, estado, tempo, explicação e `Iniciar sessão de estudo`/`Abrir Tasks`), `Próxima sessão` (primeiro item ativo, estimativa, referência, `Iniciar sessão`) e vazio (`Sem registro`).
- **Fila:** `<ol>` semântica com posição, título, selo (Na fila/Em foco/Pausada/Concluído com ícone), `<dl>` de estimativa/referência externa/tempo estudado/próxima revisão (e `Revisão atrasada` com `IconeAlerta`), link externo `Abrir referência` (`target="_blank"`, `rel="noopener noreferrer"`, texto sr-only informando nova aba e manutenção da sessão), disclosure `Ver/Ocultar sessões (N)` (`aria-expanded`/`aria-controls`, lista data/duração + total + nota “Tempo estudado não indica domínio do assunto.”), ações `Iniciar sessão`/`Ir para a sessão`/`Reabrir`, botões de ícone `Mover {título} para cima/baixo` (desabilitados nos extremos; anúncio da posição; foco preservado), `Remover {título}` (imediato + `Desfazer` sem sessões; confirmação inline com foco em `Cancelar` quando há sessões).
- **Resumo:** tempo total observado (`formatarMinutosEstudo`), total de sessões e nota fixa “Tempo estudado mede dedicação, não domínio.”.
- **Adicionar item:** formulário inline com `Título` (obrigatório ≤200), `Duração estimada (min)` (inteiro 1..1440), `Próxima revisão` (date opcional) e `Referência externa (URL)` (http(s) opcional), rótulos visíveis, validação por campo com `aria-invalid`/`aria-describedby`/`Alerta` e foco no primeiro inválido; `Adicionar primeiro item` no vazio foca o título; sucesso limpa e anuncia em região viva.
- **Diálogos acessíveis nativos (`<dialog>`):** `Já existe um foco em andamento` (`Continuar foco atual`/`Encerrar e iniciar estudo`), `Já existe uma sessão de estudo em andamento` (`Continuar na atual`/`Ir para a sessão`) e `Revisar sessão de estudo` (relógio congelado, título/tempo, selects `A tarefa terminou?`, `Dificuldade`, data `Próxima revisão` com dica `+7 dias` e revisão atual, aviso/ bloqueio `<1 min`, erro de API; `Cancelar` retoma ou mantém pausa e devolve foco ao botão; `Salvar e encerrar` anuncia “Sessão de X min registrada em ‘…’.” e conclusão explícita quando escolhida). Foco inicial no título (`tabIndex=-1`), `Esc`/fechar cancelam a revisão com retorno de foco, `Tab` preso dentro do diálogo, rótulos `aria-labelledby`/`aria-describedby`.
- **Estados:** carregando com `EstadoCarregando` “Carregando Estudos…” e esqueleto de altura reservada (sessão + grade/lateral); erro `BlocoErro` “Não foi possível atualizar Estudos.” + `Tentar novamente` + `Última leitura às HH:MM` quando há cache, mantendo a última fila visível; erro inicial sem cache; erro de foco com retry; vazio `EstadoVazio`; `Alerta` para erros de ação; `RegiaoViva` para anúncios de criação/reordenação/remoção/desfazer/sessão/reabertura. `F0` de erro de carregamento não apaga cache.
- **Captura:** itens `Estudo` agora exibem `Pronto para confirmar` e entram na contagem/botão de confirmação; ao confirmar, `DialogoCaptura` invalida também `chaves.estudos`; `StatusItemCaptura`/`logica.ts`/`cliente.ts`/OpenAPI sem `pendente_estudo`.
- **DS 2.0/taste-impeccable:** apenas tokens `--orbe-*` (sem hex/rgb novo), Inter 400/700, Carbon/Graphite/Glacier/Lavender (`data-orbe=learn`), foco visível global 2px, alvos ≥44px, estado por texto/ícone, `prefers-reduced-motion`, `color-scheme: dark`; novos ícones `IconeSetaCima`, `IconeSetaBaixo`, `IconeLinkExterno` no wrapper `Icone` (`sm`/`md`, `aria-hidden`). Estilos `.estudos-*`/`.sessao-estudo`/`.estudo-*`/`.sessoes-*`/`.dialogo-estudo` em `frontend/src/design-system/app.css` com breakpoint único 760px.

## 6. Testes e evidências

- **Domínio backend (JUnit 5 + AssertJ + jqwik):** `ItemEstudoTest` (normalização/campos opcionais, validações de título/estimativa/URL/posição, url http(s), foco idempotente/conflito com concluído, encerramento sem conclusão/revisão só quando informada, concluir/reabrir idempotentes, mover/remover/restaurar, enums), `FilaDeEstudosTest` (ordenação/filtro de removidos, primeiro ativo, movimentação cima/baixo normalizando posições e preservando versões, extremos/inexistente, resumo 20+20=40 min, revisão atrasada, duração mínima, validações de `SessaoRealizada`/`ResumoDeEstudo`, propriedades jqwik de soma independente da ordem e movimentação preservando itens/posições), `AvaliadorDeItensTest` atualizado (estudo pronto, duplicata contra estudo/tarefa/irmão, precedência) e `TarefaTest` (reabrir). Contagem final de testes rápidos backend em [README.md](../../README.md#verificação-e-gates) (rodada final registrada abaixo).
- **Integração (Testcontainers PostgreSQL 17):** migração até `202612300003` (5 migrações), `/api/v1/estudos` 401 em Problem Details; CRUD/fila com validação 400/CSRF/404/409, ordenação e restauração; fluxo de sessões com `ServicoFoco` real: iniciar idempotente, pausar/retomar idempotentes, encerrar com duração líquida, replay idempotente, próxima revisão manual, duas sessões de 20 min somando 40 min, encerrar sem concluir + tarefa aberta, concluir explicitamente + tarefa concluída + reabrir; duração <1 min → 400 mantendo foco aberto; conflito com foco de tarefa ativo (409) e encerrar foco não conclui tarefa; conflito com outro estudo; remoção bloqueada com sessão aberta, remoção com histórico e restauração bloqueada; captura confirmando estudo (cria item + tarefa compartilhada, campos persistidos), duplicata contra estudo persistido sem bloquear tarefa pronta, acentos em caixa alta com estudo pronto, confirmação concorrente idempotente de estudo+tarefa (`[200,200,200,200]`, 1 estudo, 1 tarefa compartilhada + 1 tarefa, 1 confirmação); OpenAPI com rotas/schemas/required de Estudos. **24 testes de integração** (20 preexistentes, com os de captura atualizados, + 4 novos de Estudos/captura de estudo).
- **Frontend (Vitest + Testing Library):** novos `estudo-logica.test.ts` (formatação zero/positivo, 20+20=40 em 2 sessões, revisão/atraso/sugestão +7 dias sem preencher, validação título/estimativa/URL/data) e `estudo-dialogos.test.tsx` (diálogo de conflito de foco e sessão ocupada, revisão com padrões `nao_informar`/sem dificuldade/sem revisão, envio explícito de conclusão/dificuldade/revisão, alerta e bloqueio <1 min, erro de API e cancelar); `captura-logica`/`captura-componentes` atualizados (estudo confirmável) e `shell` (mock de `listarEstudos`). Total final: **47 testes Vitest em 12 arquivos**.
- **E2E (Playwright + axe default) em 1440×900 e 390×844:** 9 cenários × 2 viewports = **18 execuções**. Fluxos novos de Estudos:
  1. criar/validar com erros acessíveis e foco no primeiro inválido; `0 min estudados · nenhuma sessão` × `Sem registro`; reordenar com foco preservado e anúncio; remover sem sessões + `Desfazer`; conflito com foco de tarefa (`Já existe um foco em andamento`, `Continuar foco atual`, `Encerrar e iniciar estudo` sem concluir a tarefa); abrir referência externa em nova aba mantendo foco/relógio; conflito com outra sessão de estudo; relógio congelado no diálogo e `Cancelar` retomando; duas sessões de 20 min → `40 min em 2 sessões`, `40 min` no resumo, disclosure com total/nota sem domínio; concluir só por escolha explícita, selo `Concluído` + `Reabrir` e sincronização com Tasks; remover com sessões via confirmação inline e cancelar devolvendo foco ao botão; axe default e overflow em cada etapa.
  2. carregando (`Carregando Estudos…` + esqueleto), vazio com `Adicionar primeiro item`, item com estimativa/referência/revisão ausentes e `Revisão atrasada` com texto+ícone, erro de atualização preservando cache e `Última leitura às HH:MM` + retry, captura de estudo confirmável criando item e tarefa compartilhada, erro inicial sem cache + retry; axe/overflow.
  - Cenários anteriores (Login/Tasks-Focus/Hoje/Captura/Polimento) atualizados para 3 abas e captura de estudo e mantidos verdes.
- **Checks reais (30/12/2026, `heavy-run` v2, `--resource worktree:/home/jnta/Documents/Code/worktrees/orbe-estudos`):**

| Check | Resultado | Tempo |
| --- | --- | --- |
| `make check` (medium; backend Gradle up-to-date + frontend completo) | PASS — 124 testes rápidos backend + 47 Vitest em 12 arquivos | 26,21 s |
| `make clean && make gate-pr` (heavy) | PASS — check + 24 integração Testcontainers + bootJar/build Vite + e2e 18/18 (~1,5 min; axe default) | 159,93 s |
| `make gate-pr` (heavy, aquecido) | PASS — check + integração em cache + build + e2e 18/18 (~1,5 min; axe default) | 116,62 s |
| `make mutation` (heavy; PIT `tasks.domain`, threshold 85%) | PASS — 148 mutantes, 136 mortos (**92%**), 178/178 linhas | 15,29 s |

- **Evidências consolidadas:** contagens atuais **124/24/47/18** (rápidos backend, integração, Vitest/arquivos, execuções e2e) e PIT 148/136/178 registradas também no [README.md](../../README.md#verificação-e-gates). Axe default (sem filtro de tags) sem violações em todos os pontos verificados dos cenários; overflow horizontal verificado em 1440×900 e 390×844 (e 320px herdado do shell).

## 7. Limitações e pontos em aberto

- Conteúdo, aulas e tutoria continuam externos; o Orbe apenas referencia e registra rotina.
- Sem algoritmo adaptativo de revisão/espaçamento nem indicação de domínio/proficiência; a próxima revisão é data manual com dica `+7 dias` e sinalização de atraso.
- Não há edição de título/estimativa/URL de item já criado (fora do recorte); para alterar, remove-se e cria-se outro item (com as regras de remoção).
- Remover item de estudo com sessões apaga os metadados de revisão do estudo e esconde o item, mas **não** apaga a tarefa compartilhada nem o histórico de foco em `tasks` (pertencem ao módulo `tasks`); restauração via API só é permitida para itens sem sessões. A tarefa compartilhada permanece visível em Tasks após a remoção do item de estudo.
- Foco iniciado/encerrado diretamente em Tasks sobre a tarefa compartilhada soma no tempo estudado (sessões encerradas lidas de `tasks`), mas não coleta dificuldade/conclusão/próxima revisão; a revisão só é oferecida ao encerrar por Estudos. Encerrar por Estudos exige ≥1 minuto líquido.
- A UI não cria/edita sessões passadas nem permite escolher outro item durante sessão ativa (precisa encerrar a atual); não há tela de histórico global de estudos além do disclosure por item.
- O resumo é sempre observado (`0` quando não há sessões); não há campo `null`/indisponível no contrato de Estudos porque o cálculo é local e determinístico.
- E2E em Chromium emulado 1440×900/390×844 (e 320px herdado do shell), axe automatizado e teclado; sem Safari/Firefox, aparelho físico ou leitor de tela manual. PIT profundo segue cobrindo apenas `tasks.domain`; regras de `study.domain` têm JUnit + jqwik, sem PIT dedicado neste recorte.
- Preparação para a rodada final: `make clean && make gate-pr`, `make check`, `make gate-pr` aquecido e `make mutation` via `heavy-run` v2; tempos/contagens finais anexados ao README e à issue #9.
