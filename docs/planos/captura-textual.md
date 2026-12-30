# Plano técnico — Captura textual global (#8)

- **Status:** concluído; 2ª rodada da revisão independente + verify APPROVE em `b43ebf6`; PR #13 mergeado em `main` (`fac864f`, 30/12/2026); **atualizado pelo #9 Estudos em 30/12/2026** (itens `Estudo` agora são confirmáveis criando item de estudo + tarefa compartilhada; `pendente_estudo` removido; ver [plano de Estudos](estudos.md) e atualização na §6)
- **Data:** 30/12/2026
- **Base:** `origin/main` em `a52164b` (inclui Hoje real #7 e plano/protótipo UX/UI da Rotina diária)
- **Issue:** [#8 Captura textual global](https://github.com/jnta/orbe/issues/8)
- **Fontes:** [PRD](../prd.md), [ADR 0001](../adr/0001-stack-arquitetura.md), [ADR 0002](../adr/0002-verificacao-gates.md), [plano UX/UI da Rotina diária](rotina-diaria.md) §4/§6–§10, [protótipo da Rotina diária](../prototipos/rotina-diaria/index.html), [plano do Hoje real](hoje-real.md), [Design System 2.0](../design-system/README.md) e skill `taste-impeccable` (modo Operate + DS 2.0 preservado)

## 1. Objetivo e escopo

Entregar a **Captura textual global** da Rotina diária: uma entrada global no shell autenticado recebe uma frase em português, interpreta em itens editáveis (`Tarefa`/`Estudo`), preserva o texto original e só grava no domínio após confirmação explícita. O rascunho é persistido no backend entre fechar/recarregar; itens inválidos, ambíguos ou duplicados ficam pendentes sem bloquear a confirmação dos demais.

**Neste recorte:**

- Backend: novo módulo Spring Modulith `capture` com tabelas próprias, domínio puro, portas/adapters, API REST `/api/v1/capturas`, idempotência por chave, Problem Details e OpenAPI/cliente gerado.
- Porta de saída `InterpretadorDeCaptura` com adapter determinístico padrão, sem rede e sem IA; adapter com modelo externo pode ser plugado atrás da mesma porta sem alterar domínio/aplicação.
- Itens `Tarefa` e `Estudo` prontos são confirmados: tarefa via API pública de `tasks`; estudo via API pública de `study` (`ComandosDeEstudos.criarItem`), que cria o item de estudo e a tarefa compartilhada associada na mesma transação (atualização #9). Itens `Estudo` válidos deixam de ficar `pendente_estudo`.
- Confirmação parcial funciona mesmo com duplicata/ambíguo/inválido pendente; itens pendentes continuam no rascunho.
- Frontend: botão `+ Capturar` no shell (qualquer rota autenticada) com dica do atalho `C`, atalho global fora de campos/diálogo, `<dialog>` modal acessível com foco preso/retorno à origem, fluxo escrever → interpretar → revisar → confirmar/descartar, rascunho retomado, badge de pendência/rascunho, texto original sempre visível, status por texto+ícone, validação acessível, estados carregando/erro/retry/vazio, DS 2.0 e responsividade 390×844/1440×900.
- Testes: domínio/interpretação/autonomia/idempotência (JUnit 5 + AssertJ + jqwik), integração Testcontainers (migração, auth/CSRF/401, rascunho/edição/parcial/duplicata/idempotência/OpenAPI/Modulith), Vitest (lógica e componentes), Playwright + axe default (botão e atalho, interpretar, editar/inválido, duplicata pendente, confirmar parcial, rascunho preservado/reload, descartar, erro/retry) nos dois viewports.

**Fora do escopo:** captura por voz/foto/arquivo, integração real de IA/modelo externo, edição do texto original após interpretação, `Desfazer` após confirmar (os domínios ainda não têm exclusão/estorno na captura; registrar como limitação), histórico/lista de capturas passadas na UI. A confirmação de estudos e o módulo `study` foram entregues pelo #9 (ver [plano de Estudos](estudos.md)).

## 2. Decisões confirmadas e assunções do plano técnico

### 2.1 Confirmadas (líder, issue #8 e plano UX)

- **Rascunho persistido no backend**, com idempotência; preservado entre fechar/recarregar.
- **Texto original preservado** e conferível em todas as etapas de revisão/resultado; editar item não altera o texto.
- **Confirmação explícita e parcial**: itens `Tarefa` e `Estudo` com status `pronto` são criados via APIs públicas de `tasks` e `study`; pendentes continuam no rascunho; nada é gravado antes de confirmar. (Atualizado pelo #9.)
- **Duplicata/ambíguo/inválido não bloqueia os prontos** e nunca é gravado silenciosamente; duplicata exige ação explícita `Manter como novo` ou descarte/edição.
- **Estudo confirmável (atualização #9):** interpretado/editável e confirmado como qualquer item pronto; cria o item na mesa de Estudos e a tarefa compartilhada associada. Duplicata compara também estudos existentes; o status `pendente_estudo` foi removido do contrato e do cliente.
- **Núcleo sem IA/externo**: porta `InterpretadorDeCaptura` + adapter determinístico padrão; regras documentadas e testadas.
- **Atalho global `C`** (fora de inputs/textarea/select/contenteditable/diálogo) e `Ctrl/Cmd+Enter` para avançar; botão `+ Capturar` no shell com dica visível do atalho; foco em andamento continua correndo.
- **Fechar/Esc preserva o rascunho**; descartar pede confirmação inline (“Nada será gravado.”); `Desfazer` pós-confirmar não é assumido nesta onda.
- DS 2.0 (`--orbe-*`, Inter, Carbon/Graphite/Glacier), `taste-impeccable`, acessibilidade (teclado, foco visível, alvos ≥ 44px, texto+ícone além de cor, `prefers-reduced-motion`, axe default) e 390×844/1440×900 sem overflow.

### 2.2 Assunções técnicas registradas na implementação

- **Política de rascunho único:** no máximo uma captura `aberta` por vez no servidor (índice único parcial no PostgreSQL). Se já houver rascunho aberto, criar outra com chave nova devolve **409** (“Já existe um rascunho de captura aberto…”); o cliente sempre lê o rascunho aberto ao abrir (`GET /api/v1/capturas/rascunho`). Rascunho com zero itens (todos descartados) permanece aberto com o texto original; o frontend mostra a etapa de escrever e, ao reinterpretar, descarta esse rascunho vazio antes de criar o novo.
- **Idempotência de criação:** `POST /api/v1/capturas` recebe `chaveIdempotencia` (1–120) gerada pelo cliente. Mesma chave + mesmo texto devolve a mesma captura com **200** (inclusive se já confirmada) sem duplicar itens; mesma chave + texto diferente → **409**. O frontend reutiliza a chave em retry após erro de rede enquanto o texto não muda. A chave única é mantida no histórico de capturas. A checagem de chave/rascunho aberto e a inserção rodam em transação sob lock consultivo PostgreSQL (`pg_advisory_xact_lock`) para serializar criações concorrentes (4× mesma chave/texto → um 201 e três 200 de replay); colisões de índice único fora do caminho normal são capturadas fora da transação (rollback) e resolvidas reconsultando por chave (replay 200 se mesmo texto, 409 se texto diferente ou rascunho aberto de outra chave), nunca 500.
- **Idempotência de confirmação:** `POST /api/v1/capturas/{id}/confirmar` recebe chave própria de confirmação. Reenvio da mesma chave para a mesma captura devolve o resultado salvo (**200**, mesmos itens criados/referências) sem criar tarefas/estudos de novo; mesma chave em outra captura → **409**. Na UI, a chave é reutilizada em retry e limpa após sucesso. O resultado salvo registra itens criados em `capture_itens_criados` (ordem, tipo, título, id de referência no domínio). A confirmação trava a linha da captura (`SELECT ... FOR UPDATE`) antes de checar a chave de confirmação, itens prontos, criar tarefas e atualizar o estado; confirmações simultâneas da mesma captura serializam: mesma chave → uma cria e as demais recebem replay 200; chaves diferentes → uma cria e as demais recebem 409 (captura já confirmada ou sem itens prontos, conforme o caso). Colisões de chave única em capturas diferentes são capturadas fora da transação e reconsultadas (replay/409 Problem Details), nunca 500. Edições, ações de item e descarte também travam a linha da captura (`FOR UPDATE`) para serializar mutações concorrentes.
- **Confirmação com pendências:** se após remover os prontos ainda restarem itens, a captura continua `aberta` e a resposta traz `captura` (rascunho remanescente) e `itensCriados`; se ficar vazia, a captura vira `confirmada` e `captura` é `null`. Sem nenhuma tarefa pronta, confirmar devolve **409** (“Não há itens prontos para confirmar.”) e não cria confirmação.
- **Descartar:** `DELETE /api/v1/capturas/{id}` remove somente captura `aberta` (204), em cascata os itens; captura confirmada → **409**; inexistente → **404**. Nada é criado nos domínios. `DELETE /api/v1/capturas/{id}/itens/{itemId}` remove um item do rascunho e recalcula status dos demais (pode deixar captura aberta com 0 itens).
- **Edição de item:** `PATCH /api/v1/capturas/{id}/itens/{itemId}` recebe `{titulo, tipo, estimativaMinutos?, referenciaUrl?}`. Valores inválidos são **persistidos no rascunho** para sinalização (`status = invalido` + `erros` por campo) em vez de rejeitados, exceto corpo malformado/id ausente/tipo fora de `tarefa|estudo` (400). Título é texto livre (até 2000 no payload por defesa; domínio marca >200 inválido). No PostgreSQL os campos são `text`/`integer` anuláveis para guardar rascunhos inválidos.
- **Fluxo de edição no frontend:** o estado local mantém os campos digitados e o servidor é a fonte de status/motivo/erros/flags; `PATCH` é agendado com debounce curto (180 ms), imediato para mudança de tipo e forçado no blur/fechar/confirmar/ações via fila serial (uma requisição por vez, última edição por item vence). Respostas do servidor mesclam apenas avaliação/flags nas edições; campos locais mais novos não são sobrescritos. Falha de edição mantém a edição pendente e oferece `Tentar novamente`. Ao confirmar/descartar/ação de item a fila é drenada antes.
- **Descartar com confirmação inline:** primeiro clique em `Descartar captura` revela bloco com `Cancelar` (foco inicial) e `Descartar tudo`; `Descartar tudo` chama DELETE, limpa cache/estado local, fecha o diálogo e anuncia em região viva “Captura descartada. Nada foi gravado.”.
- **`Desfazer` pós-confirmar:** não implementado nesta onda. As tarefas criadas seguem o ciclo normal de Tasks (não há endpoint de exclusão/estorno); documentado como limitação. O texto original e os itens criados ficam no histórico interno de captura/confirmação, mas não há tela de histórico neste recorte.
- **Duplicata:** compara título normalizado (`trim` + caixa, `Locale.ROOT` no domínio; `lower(btrim(titulo))` no PostgreSQL) com **estudos ativos** via `ConsultasDeEstudos.buscarPorTituloSemelhante`, com **todas as tarefas existentes** via `ConsultasDeTasks.buscarPorTituloSemelhante` e com os **demais itens da mesma captura**. Estudo existente tem prioridade na mensagem (“Já existe um estudo com este título…”), seguido de tarefa (“Já existe uma tarefa…”). Título vazio não é comparado. O motivo cita o registro/irmão encontrado. (Atualizado pelo #9.)
- **Ambiguidade:** heurística determinística do protótipo (`talvez`, `acho que`, `não sei` ou trecho terminado em `?`). `POST .../confirmar-interpretacao` marca `ambiguidade_resolvida=true`; o item deixa de ficar `pendente_revisao` (mas ainda pode ser duplicata ou inválido conforme precedência).
- **Precedência de status:** `invalido` > `pendente_duplicata` (salvo `forcarNovo`) > `pendente_revisao` (salvo `ambiguidadeResolvida`) > `pronto` (tarefa e estudo; `pendente_estudo` removido pelo #9).
- **ID/ordem:** `ordem` é a posição original na interpretação (base 0) e não é renumerada ao descartar itens; a UI mostra “Item X de N” pela posição na lista atual e usa `data-item-id` para foco/escopo.
- **Data/hora:** relógio `Clock` injetado (`RelogioMutavel` nos testes); sem regra de fuso na captura (instantes UTC).
- **Tratamento de erros de validação:** `TratadorGlobalDeErros` recebeu `@Order(HIGHEST_PRECEDENCE)` para prevalecer sobre o handler padrão do Spring Boot 4 em `MethodArgumentNotValidException`/`HttpMessageNotReadableException`, devolvendo o `ProblemDetails` documentado com `erros` por campo em português. Erros de domínio já usavam o mesmo handler.

## 3. Arquitetura e fronteiras

### Backend

- Novo módulo Spring Modulith `dev.jnta.orbe.capture`:
  - `capture/domain`: `Captura`, `ItemDeCaptura`, `TipoItemCaptura`, `StatusCaptura`, `StatusItemCaptura`, `ItemInterpretado`, `AvaliacaoDeItem`, `AvaliadorDeItens`, `ConfirmacaoDeCaptura`, `ItemCriado`; Java puro (sem Spring/Jackson/JDBC).
  - `capture/application`: `ServicoDeCaptura` (casos de uso), `CapturaDetalhada`, `ResultadoDeCriacao`, `ResultadoDeConfirmacao`; portas de saída `CaptureRepositorio` (capturas/itens/confirmações) e `InterpretadorDeCaptura`.
  - `capture/adapter/in`: `CapturasController`, DTOs com `@Schema`, Bean Validation defensiva, `@ApiResponses` com `ProblemDetails` e ids de operação estáveis; mapeia `CapturaDetalhada`/`ResultadoDeConfirmacao` para respostas.
  - `capture/adapter/out`: `JdbcCapturaRepositorio` (somente tabelas `capture_*`) e `InterpretadorDeterministico`.
- Migração Flyway `V202612300002__capture_criar_tabelas.sql`:
  - `capture_capturas`: `id`, `chave_idempotencia` única, `texto_original`, `status` (`aberta|confirmada`), `criada_em`, `atualizada_em`; índice único parcial garantindo no máximo uma captura aberta.
  - `capture_itens`: `id`, `captura_id` FK cascade, `ordem`, `trecho`, `tipo` (`tarefa|estudo`), `titulo`, `estimativa_minutos` anulável, `referencia_url` anulável, `origem_ambigua`, `ambiguidade_resolvida`, `forcar_novo`, `criado_em`, `atualizado_em`; único `(captura_id, ordem)`.
  - `capture_confirmacoes`: `chave_idempotencia` PK, `captura_id` FK, `criada_em`.
  - `capture_itens_criados`: chave composta `(chave_confirmacao, ordem)`, `tipo`, `titulo`, `referencia_id`, `criado_em`; FK para confirmação.
- API pública de `tasks` (pacote base `dev.jnta.orbe.tasks`, sem acesso a tabelas internas):
  - `TarefaResumo(id, titulo)`.
  - `ConsultasDeTasks.buscarPorTituloSemelhante(titulo)` → primeira tarefa cujo título normalizado coincide, para duplicata e motivo.
  - `ComandosDeTasks.criarTarefa(titulo)` → cria tarefa aberta reutilizando `ServicoTarefas`/`Tarefa` (mesmas validações e transação; em rollback da confirmação a tarefa também reverte).
  - Implementação em `ServicoConsultasDeTasks`; `capture` depende apenas do pacote base de `tasks` (verificado por ArchUnit + `ApplicationModules.verify()`), sem ciclo.
- API pública de `study` (pacote base `dev.jnta.orbe.study`, adicionada pelo #9):
  - `ComandosDeEstudos.criarItem(NovoItemDeEstudo)` → `ItemEstudoCriado(id, tarefaId, titulo)`, criando o item de estudo e a tarefa compartilhada na mesma transação.
  - `ConsultasDeEstudos.buscarPorTituloSemelhante(titulo)` → `EstudoResumo`, para duplicata contra estudos persistidos.
  - Implementação em `ServicoEstudos`; `capture` depende apenas do pacote base de `study` (verificado por ArchUnit + `ApplicationModules.verify()`), sem ciclo (`study` depende da API pública de `tasks`; `tasks` não depende de `study`/`capture`).
- Fronteiras adicionais no ArchUnit: `capture` não depende de `tasks.application/domain/adapter` nem de `study.application/domain/adapter`, não depende de `today`; `tasks` e `today` não dependem de `capture`/`study`; `ModulithTest` inclui `Capture`, `Study` e verifica ausência de ciclos.
- `TratadorGlobalDeErros`: prioridade alta para o corpo Problem Details consistente (ver §2.2).

### Contrato REST (`/api/v1`)

Todas as rotas exigem sessão em cookie; mutações exigem CSRF (`X-XSRF-TOKEN`) e respondem Problem Details em erros (400/401/403/404/409). Contrato OpenAPI 3.1 em [frontend/openapi/orbe-v1.json](../../frontend/openapi/orbe-v1.json), regenerado por `make openapi` com cliente TypeScript em `frontend/src/api/generated/` (não editado à mão).

| Método | Rota | Sucesso | Erros principais |
| --- | --- | --- | --- |
| GET | `/api/v1/capturas/rascunho` | 200 `RascunhoResposta{captura: CapturaResposta\|null}` | 401/403 |
| POST | `/api/v1/capturas` | 201 nova / 200 replay `CapturaResposta` | 400 texto/chave inválidos ou nenhum item reconhecido; 401/403; 409 rascunho aberto ou chave com outro texto |
| PATCH | `/api/v1/capturas/{id}/itens/{itemId}` | 200 `CapturaResposta` com status/erros recalculados | 400 corpo/id/tipo; 401/403; 404; 409 captura não aberta |
| POST | `/api/v1/capturas/{id}/itens/{itemId}/manter-como-novo` | 200 `CapturaResposta` (`forcarNovo=true`) | 401/403; 404; 409 |
| POST | `/api/v1/capturas/{id}/itens/{itemId}/confirmar-interpretacao` | 200 `CapturaResposta` (`ambiguidadeResolvida=true`) | 401/403; 404; 409 |
| DELETE | `/api/v1/capturas/{id}/itens/{itemId}` | 200 `CapturaResposta` sem o item | 401/403; 404; 409 |
| POST | `/api/v1/capturas/{id}/confirmar` | 200 `ConfirmacaoResposta{capturaId, chaveIdempotencia, itensCriados, captura\|null}` | 400 chave; 401/403; 404; 409 sem prontos, captura confirmada ou chave de outra captura |
| DELETE | `/api/v1/capturas/{id}` | 204 sem corpo | 401/403; 404; 409 confirmada |

Schemas principais:

- `CapturaResposta`: `id`, `textoOriginal`, `status` (`aberta|confirmada`), `criadaEm`, `atualizadaEm`, `itens[]`; todos obrigatórios.
- `ItemCapturaResposta`: `id`, `ordem`, `trecho`, `tipo` (`tarefa|estudo`), `titulo`, `estimativaMinutos` (nullable), `referenciaUrl` (nullable), `origemAmbigua`, `ambiguidadeResolvida`, `forcarNovo`, `status` (`pronto|pendente_duplicata|pendente_revisao|invalido`), `motivo` (vazio quando pronto), `erros[]` (`campo`, `mensagem`; campos `titulo`, `estimativaMinutos`, `referenciaUrl`).
- `ConfirmacaoResposta`: `capturaId`, `chaveIdempotencia`, `itensCriados[]` (`tipo`, `titulo`, `referenciaId`), `captura` (nullable; `oneOf [$ref, null]` no OpenAPI 3.1).
- `RascunhoResposta`: `captura` obrigatório e nullable (`oneOf [$ref, null]`).

## 4. Regras de interpretação determinística e validação

### 4.1 Adapter determinístico (sem rede)

`InterpretadorDeterministico` implementa `InterpretadorDeCaptura` e espelha o protótipo aprovado. Os padrões de estudo/ambiguidade (e remoção de duração) usam `Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE`, reconhecendo acentos também em caixa alta (`QUÍMICA`, `ESTATÍSTICA`, `MATÉRIA`, `CAPÍTULO`, `NÃO SEI`):

1. Divide o texto por quebras de linha (`\n`) e ponto e vírgula (`;`), faz `trim` e ignora trechos vazios ou sem nenhuma letra Unicode (`\p{L}`) — números/pontuação pura não geram item.
2. **Duração:** primeira ocorrência de `\b(\d+)\s*(min|minutos?|h|horas?)\b` (case-insensitive). Horas são multiplicadas por 60 (ex.: `2 horas` → 120; `1 h` → 60; `40 min` → 40). A duração (e um ` de` imediatamente seguinte, opcional) é removida do título. Valores acima de 1 440 minutos são preservados (saturados em `Integer.MAX_VALUE` em caso de overflow) para a validação sinalizar como inválido; não há truncamento silencioso.
3. **Tipo:** `estudo` quando o trecho contém (case-insensitive, com acentos reconhecidos) alguma palavra-chave: `estudar`, `estudo`, `ler`, `leitura`, `revisar`, `assistir`, `capítulo`, `matéria`, `estatística`, `arquitetura`, `química`; caso contrário `tarefa`.
4. **Ambiguidade:** `origemAmbigua=true` quando o trecho contém `talvez`, `acho que`, `não sei` (case-insensitive) ou termina em `?` após `trim`.
5. **Título:** remove a duração, colapsa espaços em um, faz `trim` e capitaliza a primeira letra. O `trecho` guarda a parte original (trim) para exibição “Trecho original”.
6. **Referência externa:** não há extração automática de URL neste recorte; o campo nasce nulo e é editável no estudo. (Evolução possível: extrair URL no adapter determinístico ou IA sem mudar contrato.)
7. Se nenhum trecho gerar item, o serviço devolve **400** com detalhe “Não encontramos itens nessa frase. Edite o texto ou descarte.” e **não cria rascunho**.
8. Um adapter com IA/modelo externo pode ser adicionado depois implementando a mesma porta (ex.: `@Primary`/perfil/condicional), sem tocar domínio/API; o padrão continua funcionando sem rede. O texto original/modelo não é enviado a nenhum serviço externo neste recorte.

### 4.2 Validação de campos do item

- **Título:** `trim` obrigatório, comprimento ≤ 200, e pelo menos 3 caracteres alfanuméricos Unicode (`\p{L}`/`\p{N}`). Mensagens: “Informe um título para o item.”, “O título deve ter no máximo 200 caracteres.”, “Informe um título com pelo menos 3 letras ou números.”.
- **Tipo estudo:**
  - `estimativaMinutos` opcional; quando informado deve ser inteiro entre 1 e 1 440 → “Informe um número inteiro de minutos entre 1 e 1440.”.
  - `referenciaUrl` opcional; quando não vazia deve ser URL absoluta `http://` ou `https://` com host/autoridade não vazia → “Informe uma URL http(s) válida ou deixe em branco.”.
- **Tipo tarefa:** campos de estudo são ignorados na validação e não exibidos na UI.
- **Status inválido** lista todos os erros de campo aplicáveis (`erros[]`); a UI marca cada campo com `aria-invalid`/`aria-describedby` e não permite confirmar o item.

### 4.3 Duplicata, autonomia e confirmação

- A avaliação considera os outros itens da captura, os estudos ativos (`ConsultasDeEstudos`) e os títulos de tarefas existentes (`ConsultasDeTasks`), por título normalizado. Duplicata detectada sem `forcarNovo` → `pendente_duplicata` com motivo citando o tipo e o título encontrado.
- `Manter como novo` marca `forcarNovo=true`, liberando a duplicata para `pronto` (se válido e não ambíguo). `Confirmar interpretação` resolve ambiguidade. Nenhum dos dois grava no domínio.
- `Confirmar` cria todos os itens com `status=pronto`, em ordem de `ordem`: `tarefa` via `ComandosDeTasks.criarTarefa(tituloLimpo())`; `estudo` via `ComandosDeEstudos.criarItem(new NovoItemDeEstudo(tituloLimpo(), estimativaMinutos, referenciaUrl, null))`, que cria o item de estudo e a tarefa compartilhada associada. O `referenciaId` gravado é o id do domínio de destino (tarefa ou item de estudo). A transação única (captura/confirmação/itens criados/tarefa/estudo) garante tudo-ou-nada.
- `pendente_estudo` não existe mais: um estudo válido, sem duplicata e sem ambiguidade é `pronto` e confirmável como uma tarefa.

## 5. Frontend e Design System

- **Shell (`AppShell`):** botão primário `+ Capturar` (ícone `IconeMais` + texto + `<kbd>C</kbd>`) logo abaixo do topo da navegação, disponível em qualquer rota autenticada. Quando há rascunho, mostra badge textual `Rascunho` ou `N pendente(s)` no lugar do `kbd` (mantendo `<span class="sr-only">Atalho C</span>`, `aria-keyshortcuts="C"` e `title`). Query compartilhada `opcoesRascunhoCaptura` alimenta badge e diálogo.
- **Atalho global `C`:** listener em `document` ativo no shell autenticado; ignora `Ctrl/Meta/Alt`, repetição, campos de edição (`input`, `textarea`, `select`, `contenteditable`, descendentes) e qualquer `dialog[open]`; não desmonta shell/relógio. `Esc` no diálogo nativo previne o fechamento direto, drena edições e fecha via estado; foco retorna ao elemento de origem (ou ao botão de captura) após o fechamento.
- **Diálogo (`modules/capture/DialogoCaptura.tsx`):** `<dialog>` nativo com `aria-labelledby` (`h2` da etapa), `aria-describedby` (descrição sr-only), `aria-busy` durante carga/interpretação/confirmação/descarte, foco preso nativo e foco inicial no campo de texto (ou primeiro título ao retomar rascunho; título da etapa em carregando/interpretando/confirmado). Etapas: carregando/erro de carga com retry → escrever → interpretando → revisar → confirmado. Texto original sempre visível em bloco `.captura-original` em interpretando/revisar/confirmado.
- **Escrever:** textarea com rótulo visível, dica de separadores e `Ctrl/Cmd+Enter`, validação “Escreva uma frase para capturar.” com `aria-invalid`/`aria-describedby`/`role=alert` e foco; botão primário `Interpretar`/`Tentar novamente`. Sem exemplos de demonstração (eram atalhos do protótipo). Erro de API mantém o texto e a mesma chave de idempotência para retry.
- **Interpretando:** `role=status` “Interpretando texto…”, esqueleto `aria-hidden`, texto original visível, rodapé `Fechar e manter rascunho`; sem envio duplicado (guardas de envio/etapa).
- **Revisar:** lista semântica de itens em cartões: índice “Item X de N”, selo de status por texto + ícone (`IconeCheck`/`IconeAlerta` + classes de cor), campos com rótulos visíveis + `sr-only` do índice para nomes acessíveis únicos, selects, campos de estudo condicionais, trecho original, aviso de pendência com motivo e ações contextuais (`Manter como novo`, `Confirmar interpretação`), `Descartar item`. Rodapé: `Descartar captura` (confirmação inline com `Cancelar`/`Descartar tudo`, foco no cancelar) + dica de confirmação parcial e botão primário com contagem (`Confirmar N item(s) pronto(s)`; desabilitado com explicação quando zero). `Ctrl/Cmd+Enter` confirma. Erros de edição têm alerta e `Tentar novamente`.
- **Confirmado:** linha `role=status` com quantidade criada, lista de itens criados com selo de tipo (ícone+texto), aviso de pendências restantes no rascunho ou rascunho concluído, texto original preservado; ações `Revisar pendentes` (quando há) e `Fechar`. Invalida queries de Tasks/Hoje após confirmar.
- **Estados:** carregando rascunho, erro de carga com retry, vazio de escrita, interpretação em andamento, erro de interpretação com retry, revisão com itens/erros, resultado. Anúncios em `role=status`/`aria-live`; descarte anuncia no shell (`#anuncio-captura`).
- **Estilo/DS 2.0:** tokens `--orbe-*` existentes (sem novos tokens), Inter, Carbon/Graphite/Glacier, divisórias finas, foco visível global, alvos ≥44px, `prefers-reduced-motion` preservado; CSS do diálogo/captura em `frontend/src/design-system/app.css` (`dialog.orbe-dialog`, `.captura-*`, `.item-captura`, `.aviso-pendencia`, `.resultado-captura`, etc.), com mobile ≤760px: diálogo quase full-width (`calc(100vw - 16px)`), rolagem interna, campos/estudo empilhados, ações que quebram linha, sem overflow horizontal.
- **Acessibilidade:** semântica de diálogo modal nativo, `h2` por etapa, lista real, rótulos visíveis, `aria-invalid`/`aria-describedby` ligados aos erros, `aria-describedby` da dica no botão de confirmação, regiões vivas, estado além de cor. Axe default (sem filtro de tags) verificado nos dois viewports.

## 6. Testes e evidências

- **Domínio backend (JUnit 5 + AssertJ + jqwik):** `InterpretadorDeterministicoTest` (divisão por `;`/linha, trechos sem letras, duração min/horas, palavras-chave de estudo, ambiguidade, normalização/capitalização, lista vazia, duração acima do limite, palavras-chave acentuadas em caixa alta `QUÍMICA`/`ESTATÍSTICA`/`MATÉRIA`/`CAPÍTULO` e ambiguidade `NÃO SEI`/`ACHO QUE`/`TALVEZ`), `AvaliadorDeItensTest` (validação de título/estimativa/URL apenas para estudo, precedência de status, duplicata com tarefa/irmão, `forcarNovo`, `ambiguidadeResolvida`, estudo sempre pendente + propriedades jqwik de título válido/inválido/estudo/estimativa fora do intervalo). Total rápido backend: **99 testes** (inclui domínio/arquitetura/Modulith; 0 falhas).
- **Integração (Testcontainers PostgreSQL 17):** migração Flyway até `202612300002` (4 migrações); 401 sem sessão (`/api/v1/capturas/rascunho`, tarefas/foco/hoje); CSRF em mutação de captura; criação/interpretação de 3 itens (estudo pendente, duplicata contra tarefa existente, tarefa pronta); PATCH editando estudo/título inválido e voltando a pronto; confirmação parcial criando só a tarefa pronta e mantendo estudo+duplicata; replay de confirmação e de criação sem duplicar; confirmação total marcando captura `confirmada` e `rascunho=null`; 409 de chave com outro texto/rascunho aberto/sem prontos/captura confirmada; descarte de captura/item sem gravar tarefas; `Manter como novo` e `Confirmar interpretação`; estudo pendente com validação de estimativa/URL; texto sem itens e corpo inválido; frase com acento em maiúscula (`ESTATÍSTICA básica; NÃO SEI se ligar para o banco`) gerando estudo pendente + revisão; **concorrência real** com 4 sessões e `MockMvc` (`POST /api/v1/capturas` simultâneo mesma chave/texto → `[200,200,200,201]` mesmo id/1 rascunho; 4× confirmar mesma chave → 4×200 mesmo `referenciaId`/1 tarefa/1 confirmação; 4× confirmar chaves distintas → `[200,409,409,409]` com Problem Details e 1 tarefa; 4× criar chaves distintas com rascunho aberto → `[201,409,409,409]` com Problem Details); OpenAPI com rotas, Problem Details, `oneOf` anulável e schemas required/nullable. **20 testes** de integração no total (12 prévios + 6 do recorte + 2 das correções), 0 falhas; ArchUnit/Modulith verdes com `Capture`.
- **Frontend (Vitest + Testing Library):** `captura-logica.test.ts` (rótulos/classes de status, contagem prontos/pendentes, badge, textos de botão/dica/erro, chave idempotente) e `captura-componentes.test.tsx` (retomada de rascunho e edição inválida com `aria-invalid`/erro/foco, confirmação parcial/resultado/revisar pendentes, validação de texto vazio/erro de interpretação com texto preservado e reuso da chave no retry, descarte inline/anúncio/cache, `Manter como novo`/`Confirmar interpretação` e contagem). **28 testes** no total (7 arquivos), 0 falhas.
- **E2E (Playwright + axe default):** 3 cenários prévios + 2 novos de captura = 5 testes × 2 viewports (1440×900 e 390×844) = **10 execuções**. Novos: (1) abrir por botão e atalho `C`, foco inicial, `Esc` devolve foco à origem, relógio de foco continua correndo, interpretar por `Ctrl+Enter`, texto original visível, 3 itens com estudo/duplicata/prontos, editar título para inválido (`aria-invalid`, erro, botão desabilitado/explicação) e corrigir, fechar preserva rascunho, reload restaura rascunho e chip de foco, confirmar parcial cria só a tarefa e mantém 2 pendentes com badge, revisar pendentes, verificar tarefa criada em Tasks e duplicata não gravada, descartar com confirmação inline/cancelar/confirmar e anúncio, reload sem rascunho e sem estudo criado; (2) validação de texto vazio acessível, erro de interpretação interceptado mantendo texto/botão `Tentar novamente`, retry cria o rascunho e segue à revisão. Axe default sem violações, sem overflow de página/diálogo, alvos ≥44px e estados por texto+ícone conferidos. **Atualização #9:** o cenário de captura foi atualizado (estudo + tarefa prontos/confirmados, duplicata pendente, tarefa compartilhada visível em Tasks) e a suíte passou a 18 execuções (9 cenários × 1440×900/390×844), com captura de estudo também coberta no cenário de Estudos; ver [plano de Estudos](estudos.md) e evidências finais no README.

### Correções após a revisão independente (Orbe · Prova)

- **Achado 1 (alto) — acentos em maiúsculas no interpretador:** padrões de estudo/ambiguidade (e remoção de duração) passaram a usar `Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE`; testes unitários cobrem `QUÍMICA`, `ESTATÍSTICA`, `MATÉRIA`, `CAPÍTULO`, `NÃO SEI`, `ACHO QUE`, `TALVEZ`; integração cobre `ESTATÍSTICA básica; NÃO SEI se ligar para o banco` → estudo `pronto` + tarefa `pendente_revisao` (após #9; originalmente o estudo ficava `pendente_estudo`), com estudo confirmado e tarefa ambígua mantida no rascunho.
- **Achado 2 (alto) — concorrência/idempotência/500:** criação serializada com `pg_advisory_xact_lock` + `TransactionTemplate` e tratamento de colisão única fora da transação (reconsulta por chave → replay 200 se mesmo texto, 409 se texto diferente/rascunho aberto); confirmação/edições/ações/descarte com lock de linha `SELECT ... FOR UPDATE` na captura, checagem da chave de confirmação sob o lock e tratamento de colisão única de confirmação (replay 200 ou 409 Problem Details, nunca 500). Teste de integração concorrente com 4 sessões reais cobre: criação mesma chave/texto `[200,200,200,201]` com 1 rascunho; 4× confirmação mesma chave `[200,200,200,200]` com 1 tarefa/1 confirmação/mesmo `referenciaId`; 4× confirmação chaves distintas `[200,409,409,409]` com 1 tarefa e 409 em Problem Details; 4× criação chaves distintas com rascunho aberto `[201,409,409,409]` em Problem Details.

### Checks reais (30/12/2026, via `heavy-run --project orbe`)

| Check | Resultado | Tempo |
| --- | --- | --- |
| `make check` (aquecido; backend Gradle up-to-date + frontend completo) | PASS — 99 testes rápidos backend + 28 Vitest em 7 arquivos | 12,12 s |
| `make clean && make gate-pr` | PASS — check + 20 integração Testcontainers + bootJar/build Vite + e2e 10/10 (axe default; 46,7 s) | 106,97 s |
| `make gate-pr` (aquecido; check/integração em cache Gradle + build/e2e reais) | PASS — e2e 10/10 (axe default; 51,5 s) | 70,29 s |
| `make mutation` (PIT `tasks.domain`, threshold 85%) | PASS — 143 mutantes, 131 mortos (**92%**), 174/174 linhas cobertas | 16,08 s |

### Atualização #9 (Estudos) — 30/12/2026 (revisão de correções aplicada em 30/12/2026)

- **Domínio:** `AvaliadorDeItensTest` agora cobre estudo pronto, duplicata contra estudo persistido/tarefa/irmão e precedência sem `pendente_estudo`.
- **Integração:** 26 testes no total (após correções da revisão de #9); captura confirmando estudo cria `study_itens` + tarefa compartilhada com estimativa/URL persistidas; duplicata contra estudo existente vira `pendente_duplicata` sem bloquear tarefa pronta; acentos em caixa alta geram estudo confirmável e tarefa ambígua pendente; confirmação concorrente de estudo+tarefa com mesma chave é idempotente (4×200, 1 estudo, 1 tarefa compartilhada + 1 tarefa, 1 confirmação).
- **Frontend:** `StatusItemCaptura` sem `pendente_estudo`; `contarProntos` considera tarefa e estudo; confirmação invalida também `chaves.estudos`; testes de lógica/componentes atualizados; e2e de captura confirma estudo e verifica tarefa compartilhada em Tasks.
- **Tempos/contagens finais (30/12/2026):** 124 testes rápidos backend, 26 de integração, 47 Vitest em 12 arquivos e 18 execuções e2e (9 cenários × 2 viewports); PIT `tasks.domain` 148 mutantes/136 mortos (92%), 178/178 linhas; tempos em [README](../../README.md#verificação-e-gates).

## 7. Limitações e pontos não cobertos

- **Estudo (atualização #9):** interpretado/editável e confirmável; cria item no módulo `study` + tarefa compartilhada, com duplicata contra estudos persistidos. A remoção posterior do item de estudo na mesa não desfaz a captura nem apaga o histórico de foco em `tasks` (ver limitações em [estudos.md](estudos.md)).
- **Sem `Desfazer` pós-confirmar:** tarefas criadas não são removidas pela captura; sem tela/histórico de capturas passadas (o histórico fica nas tabelas `capture_confirmacoes`/`capture_itens_criados`).
- **Interpretação determinística simples:** heurística de palavras-chave/duração/ambiguidade do protótipo; não entende linguagem natural complexa, datas, prioridades, múltiplos prazos nem extrai URL; um adapter de IA/modelo externo é possível atrás de `InterpretadorDeCaptura`, mas não foi implementado/testado (não há chamadas de rede).
- **Rascunho único e retenção:** um único rascunho aberto por servidor (app pessoal de um usuário); rascunhos e histórico de confirmação não têm expurgo automático.
- **Edição:** rascunho é persistido no backend; texto digitado antes de interpretar e ainda não interpretado só permanece localmente na sessão SPA (fechar/reabrir preserva; recarregar antes de interpretar perde o texto não interpretado). Estimativa não inteira digitada é enviada como `0` para o servidor sinalizar inválida (o valor bruto local não é preservado no reload).
- **E2E/qualidade:** Chromium emulado em 390×844/1440×900, axe automatizado e teclado; sem leitor de tela manual nem Safari/Firefox/dispositivo físico. PIT profundo segue cobrindo apenas `tasks.domain` (threshold 85%), não `capture.domain`; testes de domínio/jqwik/integração/e2e cobrem as regras novas.
- **Fora do escopo:** voz/foto/arquivo/link, offline/outbox, IA real, edição do texto original após interpretar, exclusão/estorno de tarefas/estudos criados pela captura, sincronização de histórico de capturas na UI. A confirmação de estudo foi entregue pelo #9 (ver [estudos.md](estudos.md)).
