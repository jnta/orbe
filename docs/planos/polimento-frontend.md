# Polimento de frontend — shell/menu, padronização visual e mobile (#15)

- **Status:** diagnóstico Vitrine aprovado; **P0 + P1 + P2 implementados** na branch `fix/polimento-frontend` (Orbe · Obra, §10); aguardando revisão independente + verify da Orbe · Prova e decisão de merge/PR
- **Data:** 30/12/2026
- **Base do diagnóstico:** `origin/main` em `98ec852` (`Merge pull request #14 from jnta/docs/status-captura`); plano mergeado em `main` no PR #16 (`50fd580`)
- **Branch/worktree do diagnóstico:** `docs/polimento-frontend-ux` em `/home/jnta/Documents/Code/worktrees/orbe-polimento-frontend-ux`
- **Branch/worktree da implementação:** `fix/polimento-frontend` em `/home/jnta/Documents/Code/worktrees/orbe-polimento-frontend` (base `origin/main` em `50fd580`)
- **Issue:** [#15 — Polimento de frontend: shell/menu, padronização visual e mobile](https://github.com/jnta/orbe/issues/15)
- **Skill obrigatória aplicada:** `taste-impeccable` (modo Operate; preserva a identidade e o Design System 2.0)
- **Fontes:** [PRD 0.1](../prd.md), [Design System 2.0](../design-system/README.md), [`tokens.css`](../design-system/tokens.css), [`Orbe-Design-System.html`](../design-system/Orbe-Design-System.html) (cap. 10), [Rotina diária](rotina-diaria.md), código atual do frontend em `98ec852`
- **Escopo:** frontend apenas — shell/menu, padronização visual, mobile e acessibilidade perceptível. **Fora do escopo:** regras de produto/domínio, API/schema, #9 Estudos, novas funcionalidades e redesign fora do DS 2.0.

## 1. Resumo para decisão

O frontend atual já tem uma base sólida: **20 execuções do axe default (sem filtro de tags) não encontraram nenhuma violação**, zero overflow horizontal em 21 medições (1440×900 e 390×844, telas e estados), nenhum alvo interativo abaixo de 44×44 px e foco visível (`2 px solid var(--orbe-focus)`) em todos os pontos de parada de teclado testados. O problema relatado por Jonata é real, mas está concentrado em **três frentes de estrutura e sistema**, não em regressão funcional:

| Prioridade | Frente | Diagnóstico curto | Evidência-chave |
| --- | --- | --- | --- |
| **P0** | Shell recolhido (desktop) | Rail de 72 px com conteúdo de 47 px: o nome “Orbe” não é ocultado (classe CSS não casa com o JSX), o botão de expandir fica fora do rail (x 106–150 px) e o rail ganha overflow horizontal (`scrollWidth 150` × `clientWidth 71`). O indicador de foco e o badge de pendências somem por completo. | `desktop-hoje-recolhido.png`; `app.css:359-392, 430-448, 499-501, 1403-1420`; `componentes.tsx:92` |
| **P1** | Shell mobile (390×844) | Cabeçalho ocupa **273 px de 844 (32,3%)** em 5 linhas (marca, Capturar, abas, “Sem foco ativo”, Sair/usuário). O conteúdo só começa em y=273; no Hoje o primeiro cartão só aparece em y=567 e os indicadores ficam abaixo da dobra. O chip vazio e a tecla `C` (inútil em toque) consomem espaço. | `mobile-hoje.png`, `mobile-tasks.png`; `app.css:1183-1251`; `AppShell.tsx:149-221` |
| **P1** | Navegação / troca de rota | `aria-current="page"` e o rail ativo funcionam, mas ao ativar um link por teclado o foco **permanece no link**, o `<h1>` não é focado/ anunciado e `document.title` continua sempre `"Orbe"`. O estado ativo depende de cor/barra, sem diferença de peso (ambos os links estão em 700). Rota desconhecida mostra um `"Not Found"` cru, sem `<h1>` nem shell tratado. | `desktop-app`/`mobile-app` (`aposNav`, `tagAntes="Orbe"`); `AppShell.tsx:41,134-206`; `app.css:400-428` |
| **P1** | Estados e padronização | Erro/carregamento/sucesso variam entre telas: Hoje tem cartão de erro com ícone, Tasks tem `<Alerta>` + botão colados sem ícone; o erro inicial de Hoje deixa um esqueleto de data piscando acima do título; Tasks não anuncia sucesso de ações; `Alertas` ora têm ícone, ora não. Login marca **os dois campos** como inválidos (`aria-invalid="true"`) mesmo quando só um está vazio e não move o foco ao primeiro campo inválido. | `mobile-hoje-erro.png`, `desktop-tasks-erro.png`; `TodayPage.tsx:373-410`; `TasksPage.tsx:159-167,225-233,299-307`; `LoginPage.tsx:32-40,64-65,79-80` |
| **P1** | Tokens e componentes | Cores já usam apenas tokens (bom), mas há deriva de medidas: ícones em 14/18/20 px sem regra, raios 4/8/16 misturados em cartões vs. itens, `.task-item`/`.history-item` com raio 16 enquanto `.agenda-item`/`.item-captura` usam 8, `.indicador` e `.login-card` duplicam `.orbe-card`, `.shell__captura` reimplementa o primário com cores semânticas trocadas por escalas, e Tasks não declara `data-orbe`/`data-density`. | `app.css:214-245, 455-508, 623-676, 915-1016, 1142-1152, 1364-1420`; `TasksPage.tsx:121`; `componentes.tsx:82-106` |
| **P2** | Captura / mobile / detalhes | Diálogo mobile mede 352 px (margem 19 px) porque o `max-width` padrão do UA vence o `width: calc(100vw - 16px)`; rodapé de revisão ocupa 121–161 px; “Descartar item” é cinza (secundário + hack `--texto`), enquanto “Descartar captura” é perigo; `color-scheme` está `normal` (controles nativos e scrollbars sem tema escuro); toast de Desfazer fica no fim do DOM. | `mobile-captura-revisar.png`; `app.css:1463-1471, 1774-1778, 1352-1362`; `DialogoCaptura.tsx:943-952, 1004-1031`; `index.html:5-6` |

**Decisão proposta:** tratar **P0** e **P1** no mesmo PR de frontend (#15), com a especificação da §4; **P2** entra no mesmo PR se caber no orçamento, sem bloquear o gate (ou vira issue de acabamento). Nenhum bug funcional de domínio/API foi encontrado; os achados são de frontend/UX e estão todos neste plano. A **UI de #9 Estudos** deve esperar este polimento (o shell/mobile precisa suportar 3 abas sem retrabalho).

---

## 2. Método e evidências

### 2.1 Como foi inspecionado

- Stack local em `http://127.0.0.1:5173` (Vite, checkout `main` em `98ec852`) e backend em `http://127.0.0.1:8090`.
- Autenticação sem exposição de segredo: o script temporário leu `ORBE_SEED_USERNAME`/`ORBE_SEED_PASSWORD` direto de `/proc/<pid>/environ` do processo `orbe-backend.jar` em memória; nada foi impresso, logado ou gravado.
- Playwright + Chromium do `frontend/node_modules`, executado sob o scheduler:
  `heavy-run --project orbe --class medium --resource qa:orbe --resource port:5173 --label "orbe#15-vitrine-qa" -- node /tmp/opencode/qa-orbe15.cjs`
- Viewports: **1440×900** e **390×844** (`isMobile`, `hasTouch`). Também foi simulado teclado virtual reduzindo a viewport mobile para **390×500** durante a captura (sem tocar em dados reais de rascunho: os estados de captura — escrever, erro, rascunho/pendências, confirmado — foram servidos por respostas mockadas no navegador; a sessão real só foi usada para login/leitura de Hoje/Tasks).
- Verificações: axe-core 4.14.1 default (sem filtro de tags), overflow horizontal (`scrollWidth > clientWidth`), alvos interativos < 44×44 px, overflow interno do diálogo, overflow do rail, ordem de tabulação/foco, skip link, `aria-current`, âncora de foco, título do documento, teclado no diálogo, `prefers-reduced-motion`, `color-scheme`, tamanhos de ícones e contraste dos tokens.
- Capturas foram geradas em `/tmp/opencode/qa-orbe15/` apenas para inspeção e **não são versionadas** (contêm sessão/dados locais). Este documento registra as medições e os caminhos/arquivos que sustentam cada achado.

### 2.2 Resultado global das medições

| Verificação | Resultado |
| --- | --- |
| Axe default (sem filtro de tags) | **20 execuções, 0 violações totais, 0 serious/critical** — login (2), Hoje/Tasks/shell recolhido (5), Captura desktop (4), Captura mobile (3), estados mock Hoje/Tasks (6) |
| Overflow horizontal da página | **0** em 21 medições (login, Hoje, Tasks, Captura, estados mock, 1440×900 e 390×844) |
| Alvos interativos < 44×44 px | **0** em 21 medições (incluindo botões de diálogo, nav, campos, ações de item) |
| Overflow interno do diálogo | **0** em todos os estados de captura (desktop e mobile), inclusive 390×500 |
| Erros de página/console | **0** |
| Foco visível | `outline: 2px solid var(--orbe-focus)` (`rgb(169, 221, 255)`) presente em todos os pontos de tabulação; `:focus-visible` verdadeiro |
| Skip link | 1º Tab foca “Pular para o conteúdo”; Enter leva foco a `main#conteudo` (1440 e 390) |
| `prefers-reduced-motion: reduce` | `--orbe-feedback: 0ms`, `--orbe-panel: 0ms`, transição do botão `0s` |
| Contraste dos pares do DS (WCAG) | Porcelain/Carbon 17,57:1 · Silver/Graphite 7,91:1 · Silver/Canvas 8,79:1 · Glacier/Graphite 11,89:1 · OnAction/Action 13,22:1 · Control/Graphite 4,93:1 · Warning/Graphite 11,28:1 · Error/Graphite 8,47:1. **Atenção:** Silver sobre Titanium/Divider = **3,72:1** (não usar como texto) |
| `aria-current="page"` no link ativo | Presente e correto em Hoje e Tasks (desktop e mobile) |
| Título do documento | Sempre `"Orbe"` (login, Hoje, Tasks, rota desconhecida) |
| `color-scheme` | `normal` (sem tema escuro para controles nativos/scrollbar) |

### 2.3 Medições-chave (recorte)

| Cenário | Medição |
| --- | --- |
| Shell desktop expandido | aside 232 px; conteúdo 207 px; alvos 44 px; 5 blocos |
| Shell desktop recolhido | aside 72 px (client 71 px), conteúdo 47 px; **scrollWidth 150 px**; marca “Orbe” visível em x 52–94; botão expandir em x 106–150 (fora do rail); chip `display: none` |
| Shell mobile 390×844 | aside **273 px de altura** (32,3% da viewport): topo 44, Capturar 44, nav 44, chip “Sem foco ativo” 44, rodapé 44 + gaps 8 + paddings; `main` começa em y=273; Hoje tem 2532 px de altura total |
| Captura mobile 390×844 | diálogo visível 352 px de largura (margem 19 px) — `width: calc(100vw - 16px)` vence pelo `max-width` UA; revisar: diálogo 828 px, corpo 588 px roláveis, rodapé **161 px** |
| Captura desktop 1440×900 | escrever: 680×402, rodapé 69 px; revisar: 680×810, corpo 610 px, rodapé 121 px, 4 itens com scroll interno |
| Captura 390×500 (teclado simulado) | diálogo 352×478, topo 11/bottom 489, cabeçalho e rodapé visíveis, corpo 278 px |
| Login | 0 overflow; todos os alvos ≥44; senha com botão de olho 44; validação vazia: foco permanece no botão “Entrar”, ambos os campos com `aria-invalid="true"` |
| Tasks erro mockado | cartão de erro sem ícone, `<Alerta>` colado ao botão “Tentar novamente”; sem estado compartilhado com Hoje |
| Hoje erro mockado | cartão de erro com ícone e “Tentar novamente” (bom), mas mantém a barra de esqueleto da data (`.esqueleto--data`) acima do `<h1>` |

### 2.4 Limites do diagnóstico

- Não foi testado em aparelho físico nem com teclado virtual real; a altura 390×500 é uma simulação razoável. Também não foi feito teste com leitor de tela (NVDA/VoiceOver), apenas semântica/axe/teclado.
- O banco local estava sem dados de tarefas/compromissos em boa parte dos cenários; estados vazios/erro/captura foram cobertos por mocks de resposta, sem alterar o backend. O foco ativo não foi iniciado (para não mutar a sessão local); a ocultação do chip no rail foi confirmada por regra CSS incondicional (`app.css:499-501`).
- As capturas temporárias foram inspecionadas visualmente (login, Hoje/Tasks, shell recolhido, captura escrever/erro/revisar, estados de erro); o restante tem medição automatizada.
- Não foi rodado `make gate-pr` nesta tarefa (docs/QA somente); a regressão completa é critério de aceite da implementação.

---

## 3. Diagnóstico priorizado

### 3.1 P0 — Shell recolhido quebrado (desktop, 1440×900)

**P0-01 — Rail recolhido transborda e esconde o controle de expandir.**

- **Tela/viewport:** shell desktop em 1440×900, estado recolhido (`orbe.nav.recolhida=1`).
- **Evidência:** após clicar em “Recolher navegação”:
  - aside com `clientWidth=71` e `scrollWidth=150` (conteúdo transborda o rail de 72 px);
  - `.shell__topo` tem largura 47 px, mas seus filhos ocupam x 12–98 (link/marca) e x 106–150 (botão `.shell__recolher`), **fora do rail**;
  - o nome “Orbe” continua visível (`.orbe-brand__name`, 42×24, x 52–94) porque o CSS esconde `.shell__marca-texto` (`app.css:379-392`), classe que **não existe no JSX** — `MarcaOrbe` usa `orbe-brand__name` (`componentes.tsx:92`);
  - no rodapé, o botão “Sair” fica com 47 px de largura contendo ícone + rótulo (conteúdo aperta/estoura); o botão de recolher não aparece na captura `desktop-hoje-recolhido.png`.
  - `aria-expanded` e `aria-label` do toggle estão corretos, mas o controle fica fora da área visível/clicável.
- **Impacto:** o usuário que recolhe a navegação **não consegue reabri-la pelo ponteiro** (o botão some para a direita do rail), vê a marca cortada e o rodapé apertado. É o “menu quebrado” mais grave do feedback.
- **Correção proposta:** spec §4.2 (estrutura do rail recolhido). Em resumo: corrigir o seletor da marca para `orbe-brand__name` (ou usar classe semântica no componente); no rail, empilhar marca (símbolo apenas, 44×44) e toggle (44×44) dentro dos 47–55 px úteis; reduzir padding lateral do rail para `--orbe-space-8` (55 px úteis) se necessário; transformar “Sair” em botão de ícone 44×44 com `aria-label`/`title`; garantir `aside.scrollWidth <= aside.clientWidth` e zero filhos fora do retângulo do aside. Aplicar `title`/tooltip nos ícones do rail.

**P0-02 — Indicador de foco e badge de pendências somem no rail recolhido.**

- **Tela/viewport:** shell desktop recolhido, com sessão de foco ativa e/ou captura pendente.
- **Evidência:** `.shell--recolhida .focus-chip { display: none }` (`app.css:499-501`); `.shell--recolhida .captura-badge` recebe o mesmo recorte de `.sr-only` (`app.css:1403-1416`), então o contador de pendências fica invisível (só no texto acessível). Medição no estado recolhido: `.focus-chip` com `display: none` e 0×0.
- **Impacto:** quem recolhe o menu perde a única visão persistente do relógio em andamento (contraria o plano da Rotina diária §2 e o DS cap. 09) e não vê que há rascunho/pendências na captura. O relógio continua correndo, mas o usuário não vê.
- **Correção proposta:** §4.2 — chip compacto no rail quando há foco ativo (44 px de alvo, ícone de estado play/pause + tempo tabular em `--orbe-caption`, `aria-label` completo com estado/título/tempo e tooltip); quando vazio, ocultar sem ocupar bloco. No botão de captura recolhido, manter um badge visual (contagem/dot) sobre o ícone, sem esconder o texto acessível.

### 3.2 P1 — Mobile, navegação, estados e padronização

**P1-01 — Cabeçalho mobile consome 32% da tela e tem ordem/conteúdo inadequados (390×844).**

- **Tela/viewport:** todas as rotas autenticadas em 390×844 (Hoje, Tasks, Captura).
- **Evidência:** `aside` mede **273 px** de altura (topo 44 + Capturar 44 + nav 44 + “Sem foco ativo” 44 + rodapé 44 + gaps 8 e paddings 8/12); o `main` só começa em y=273. Em Hoje, o primeiro cartão de prioridade começa em y≈567 e os indicadores ficam abaixo da dobra; em Tasks, só o cartão “Nova tarefa” cabe na primeira dobra (`mobile-hoje.png`, `mobile-tasks.png`).
  - O bloco “Sem foco ativo” ocupa uma linha inteira de 44 px mesmo sem foco;
  - a dica de teclado `C` aparece no botão Capturar em tela de toque (ruído);
  - na linha final, “Sair” aparece à esquerda e o usuário à direita (`order` CSS em `app.css:1245-1251`), invertendo a leitura DOM (usuário → Sair);
  - o CSS mobile (`app.css:1183-1251`) apenas empilha os mesmos blocos do desktop.
- **Impacto:** no celular o “menu” vira um paredão antes do conteúdo; a ação principal do dia e os indicadores ficam longe do polegar/da dobra; parece quebrado/desproporcional. É o segundo ponto mais visível do feedback de Jonata.
- **Correção proposta:** §4.2.3 — cabeçalho mobile compacto em 2 linhas (identidade + Capturar + Sair em ícone; abas de navegação), chip de foco **apenas quando ativo**, sem `kbd` em toque, ordem DOM = leitura visual; alvo de altura ≤120 px sem foco / ≤180 px com foco (economiza ≥90–160 px).

**P1-02 — Troca de rota não gerencia foco, título nem anúncio; estado ativo depende de cor.**

- **Tela/viewport:** navegação Hoje ↔ Tasks por teclado/clique em 1440×900 e 390×844; rota desconhecida (`/estudos`).
- **Evidência:**
  - após focar o link “Hoje” e pressionar Enter, o foco permanece no próprio link (`a.shell__link.shell__link--ativo`), `h1Focado: false`;
  - `document.title` é `"Orbe"` antes e depois da navegação (login, Hoje e Tasks);
  - ambos os links têm `font-weight: 700` (`app.css:409`); o ativo só muda cor de texto/ícone, fundo e barra lateral (cor/luminância), sem diferença de forma/peso; `aria-current="page"` existe (bom para AT), mas não há indicação textual visível “página atual”;
  - `/estudos` (rota ainda inexistente) renderiza o `"Not Found"` padrão dentro do shell, sem `<h1>` nem estado visual tratado (verificado em ambos os viewports); `router.tsx` não define `notFoundComponent`.
- **Impacto:** usuários de leitor de tela não são avisados de que a página mudou; abas do navegador ficam todas “Orbe”; usuários de teclado continuam no menu em vez de irem ao conteúdo novo; quem chega por link errado vê uma tela crua sem saída clara.
- **Correção proposta:** §4.2.4 — metadados de rota com títulos (`Hoje · Orbe`, `Tasks · Orbe`, `Entrar · Orbe`), efeito de mudança de rota que move foco para o `<h1>` (ou `main` + anúncio em região viva) somente após navegação SPA, mantendo o skip link e sem roubar foco no carregamento inicial; estado ativo com `aria-current` + peso 700 vs 400 + barra/underline; rota desconhecida com `notFoundComponent` acessível (h1 “Página não encontrada”, texto e link “Ir para Hoje”).

**P1-03 — Estados de carregando/erro/vazio/sucesso inconsistentes entre telas.**

- **Tela/viewport:** Hoje, Tasks, Captura, Login, GuardaDeSessao nos dois viewports (mocks de erro/vazio).
- **Evidência:**
  - **Tasks erro:** cada bloco renderiza um `<div>` cru com `<Alerta>` sem ícone e `<Botao>` logo abaixo, sem espaçamento nem contêiner (`TasksPage.tsx:161-167,227-233,301-307`; captura `desktop-tasks-erro.png` mostra alerta e botão encostados). **Hoje erro:** cartão `.orbe-card.bloco-erro` com ícone `IconeAlerta`, título, dica e ações (`TodayPage.tsx:389-410`) — dois padrões para a mesma situação.
  - **Hoje erro inicial:** quando `dados === undefined`, o cabeçalho ainda mostra `<div className="esqueleto esqueleto--data">` (`TodayPage.tsx:374-378`), deixando uma barra cinza permanente acima de “Hoje” mesmo com a tela já em erro (`mobile-hoje-erro.png`).
  - **Carregando:** Hoje tem esqueleto de página completa; Captura tem esqueleto no diálogo; Tasks tem apenas `<p role="status">Carregando ...`; textos variam (“Carregando foco…”, “Carregando tarefas…”, “Carregando rascunho de captura…”, “Carregando sessão…”), sem padrão de altura reservada.
  - **Sucesso/ações:** Hoje e Captura anunciam em região viva; Tasks não anuncia criação/conclusão/início/fim de foco (só muda o estado visual/botão) e não tem `role="status"` próprio; `Alerta` é usado com ícone em alguns lugares (Captura) e sem ícone em outros (Login, Tasks).
  - **Vazio:** `EstadoVazio` é reutilizado (bom), mas tem `role="status"` no contêiner que inclui botão de ação (`componentes.tsx:55-68`) — leitura ruidosa em AT e semântica de região viva envolvendo controle.
- **Impacto:** a mesma situação (falha/carregamento/sucesso) se parece e se comporta diferente conforme a tela; no erro de Hoje o esqueleto sugere que ainda está carregando; em Tasks o erro parece colado e sem hierarquia; em leitor de tela o feedback de ações de Tasks é silencioso.
- **Correção proposta:** §4.3 (estados compartilhados): componentes `EstadoCarregando`, `BlocoErro`, `EstadoVazio` (sem envolver botão em `role=status`), `Alerta` com ícone central; região viva reaproveitando as existentes em Hoje/Captura e criando região própria em Tasks (Login só tem erros, sem região de sucesso); um único padrão visual/ARIA para todas as telas; corrigir cabeçalho de Hoje para não exibir esqueleto quando `hoje.isError && dados === undefined`; anunciar mutações de Tasks.

**P1-04 — Validação de Login marca os dois campos e não move o foco.**

- **Tela/viewport:** `/login`, 1440×900 e 390×844.
- **Evidência:** com formulário vazio, clicar “Entrar” mostra “Informe usuário e senha.”, porém `document.activeElement` continua no botão `Entrar`; `#login-usuario` e `#login-senha` recebem **ambos** `aria-invalid="true"` (`LoginPage.tsx:32-40,64,79`) e ambos apontam para o mesmo `#erro-login`. Com só um campo vazio, o outro também é marcado inválido (mesma condição `erro !== null`). O erro permanece enquanto o usuário digita até um novo submit.
- **Impacto:** usuário de teclado/leitor de tela não é levado ao campo que precisa corrigir e recebe indicação falsa no campo preenchido; visualmente ambos ficam com borda vermelha.
- **Correção proposta:** §4.3.5 — validação por campo (`usuario`, `senha`), `aria-invalid` só no campo com erro, `aria-describedby` ligado à mensagem do campo ou a um resumo com foco no primeiro inválido; limpar erro de validação ao editar; manter `role="alert"` para o resumo e o botão de olho como está (já acessível, 44 px).

**P1-05 — Deriva de tokens/medidas e componentes duplicados (padronização visual).**

- **Tela/viewport:** transversal (CSS global).
- **Evidência:**
  - **Cores:** bom — não há hex/rgb soltos em `app.css` (apenas tokens e `color-mix` com token); `theme-color` em `index.html:6` é hex fixo `#0E0F11` (aceitável em meta, documentar). Porém `.shell__captura` reimplementa o primário com `--orbe-glacier`/`--orbe-porcelain`/`--orbe-carbon` em vez dos tokens semânticos `--orbe-action`/`--orbe-onAction` (`app.css:1364-1375`), e o “sucesso” usa `--orbe-jade` (acento de finanças) em `.orbe-badge--sucesso`/`.resultado-captura__linha` (`app.css:1327-1329, 1704-1706`), sem token semântico de sucesso.
  - **Ícones:** 14 px em `.orbe-badge svg`/`.focus-chip__estado svg` (`app.css:241-245,486-490`), 18 px em `.nota-prioridade`, `.orbe-alert`, `.aviso-pendencia` (`app.css:719-724, 1345-1350, 1647-1652`), 20 px no componente `Icone` (`componentes.tsx:101-106`), 28/40 px na marca (`componentes.tsx:89-90`) — sem regra de escala.
  - **Raios/cartões:** `.orbe-card` usa 16 px (`app.css:214-223`); `.task-item`/`.history-item` também 16 (`app.css:623-676`), enquanto `.agenda-item`/`.item-captura` usam 8 (`app.css:981-1016,1569-1578`); `.indicador` (`app.css:921-930`) e `.login-card` (`app.css:1142-1152`) duplicam superfície/borda/raio de `.orbe-card`; `.kbd` usa raio 4 px solto (`app.css:1311-1325`).
  - **Dimensões soltas:** `min-width: 320px`, `max-width: 1040px/420px/68ch`, `min-height: 112px`, `width: min(680px, ...)`, ícones de esqueleto 16/32/96/220/280, breakpoints 760, etc. — várias medidas sem token ou constante documentada.
  - **Densidade/rota:** `AppShell` declara `data-orbe="global" data-density="operational"`; Hoje declara `contemplative`; Login declara `contemplative`; **Tasks não declara `data-orbe` nem `data-density`** (`TasksPage.tsx:121`), herdando `operational` sem intenção documentada; o dialog de Captura não declara densidade própria (herda do shell).
  - **Tipografia/eyebrows:** escala principal está correta (title 32/40, body 16/24, label 14/20, caption 12/16, display 52/60 no timer); porém o tracking de caixa-alta varia: `.eyebrow` 0,08em (`app.css:526-534`), `.indicador__rotulo`/`.tabela caption` 0,06em (`app.css:795-804,932-940`), `.item-captura__indice`/`.sinal-card__marca` 0,04em (`app.css:736-746,1588-1595`), `.orbe-brand` 0,04em (`app.css:287-295`).
- **Impacto:** o produto parece “quase igual, mas não igual” entre telas; manutenção fica sujeita a correções pontuais (como o bug da marca) e o DS perde autoridade. Não é quebra de layout, mas é exatamente a falta de padronização percebida.
- **Correção proposta:** §4.3 — taxonomia de tokens/constantes, ícones 16/20, raios 8/16 (sem 4 solto; `.kbd` passa a `--orbe-button` ou constante documentada), `.orbe-card` como única superfície de cartão (modificadores para `.indicador`/`.login-card`), remover overrides de cor em `.shell__captura`, mapear densidades por rota, unificar eyebrow/tracking; sem criar cores novas.

**P1-06 — Botões, variantes e hierarquia de ações irregulares.**

- **Tela/viewport:** transversal (Login, Hoje, Tasks, Captura).
- **Evidência:**
  - `Botao` tem 3 variantes (`primario`, `secundario`, `perigo`), mas “Descartar item” é `secundario` + classe avulsa `orbe-button--texto` (`DialogoCaptura.tsx:943-952`) — fica cinza/sem semântica de descarte, enquanto “Descartar captura” é `perigo` (`DialogoCaptura.tsx:1007-1015,973-975`); “Remover” compromisso é `secundario` (`today/componentes.tsx:228-236`) apesar de ícone de lixeira; “Encerrar foco” é `perigo` (`TasksPage.tsx:201-208`).
  - Links com aparência de botão são escritos à mão (`<Link className="orbe-button orbe-button--secundario">`) em Hoje (`TodayPage.tsx:181,195,227,253,264,276`) e no `CartaoDescoberta` (`today/componentes.tsx:48`), duplicando o componente.
  - `.shell__captura` sobrescreve o primário com classes/cores próprias; `.orbe-button--texto` depende da ordem da cascata (`app.css:1352-1362`, depois de `.orbe-button--secundario`).
  - Sem estado `:active`/pressed definido; `:disabled` usa `opacity: .6` em tudo (`app.css:87-90`), sem regra específica para manter contraste/legibilidade; focos e hovers existem para as 3 variantes.
  - Em mobile, o botão primário de formulário ocupa largura total por causa do flex do formulário (Login, Tasks) e no rodapé do diálogo por regra própria; em ações de cartão fica auto — não há regra explícita.
- **Impacto:** ações destrutivas e neutras têm peso visual trocado; o mesmo botão se comporta diferente conforme a tela; dificulta revisão visual e aumenta risco de regressão.
- **Correção proposta:** §4.3.2 — matriz fechada de variantes (primário, secundário, perigo, texto/ghost, ícone), mapeamento de uso por intenção, componente polimórfico `Botao`/`BotaoLink`, estado disabled legível (sem depender de opacidade), regra de largura (formulários/diálogo mobile full width; ações de cartão auto), remover hacks de classe e overrides de cor.

**P1-07 — Diálogo de Captura no mobile: margem/rodapé e semântica de descarte.**

- **Tela/viewport:** Captura em 390×844 (escrever/erro/revisar), também 390×500.
- **Evidência:**
  - Largura real 352 px (margem 19 px) em vez dos 374 px previstos por `width: calc(100vw - 16px)` (`app.css:1774-1778`): o `max-width` padrão do UA (`calc(100% - 6px - 2em)`) não foi sobrescrito; medição `rect.left=19, right=371`.
  - Rodapé de revisão tem 161 px no mobile (121 px em escrever/erro) com 4 itens e pista de confirmação que quebra em duas linhas; corpo útil fica com 588 px; em 844 ainda cabe. Em 500 px com teclado simulado, o estado **escrever** foi medido com **278 px** de corpo (diálogo 478 − cabeçalho 77 − rodapé 121 − bordas); para **revisar**, a estimativa é **~240 px** (478 − 77 − 161), não medido diretamente — o corpo continua rolável.
  - Foco/teclado: abertura por `C` foca `textarea#captura-texto`; Esc fecha e devolve foco ao botão Capturar; porém no teste de 18 Tabs, 1 passo a cada ciclo (6/30) sai do diálogo para `body` (foco vai à chrome do navegador) antes de voltar ao primeiro controle — não alcança os controles inertes do fundo, mas não é um ciclo fechado estrito no Chromium headless.
  - “Descartar item” cinza (ver P1-06) e `h2:focus { outline: none }` no cabeçalho (`app.css:1502-1504`) — o título recebe foco programático sem indicador visual (aceitável por ser heading, mas documentar).
- **Impacto:** margem lateral maior que o previsto consome largura útil; rodapé alto reduz a área de revisão; contraste semântico de descarte inconsistente; se o critério de “Tab preso no diálogo” for estrito, o passo em `body` precisa de correção.
- **Correção proposta:** §4.3.6 — `max-width: calc(100vw - 16px)` explícito no mobile (largura real 374 px ou 16 px de margem conforme decisão, documentar), rodapé mobile compacto com ações primárias full width e dica em uma linha quando possível, variante de descarte correta, e opcionalmente handler de wrap de Tab (último → primeiro) para garantir ciclo fechado; manter foco inicial/retorno/Esc e `Ctrl/Cmd+Enter`.

### 3.3 P2 — Acabamento e robustez

| ID | Tela/contexto | Evidência | Impacto | Correção proposta |
| --- | --- | --- | --- | --- |
| P2-01 | Controles nativos / tema | `colorScheme: "normal"` em `html`; `index.html:5-6` sem `color-scheme`; inputs calculam `color: rgb(244,245,246)` e fundo carbon (ok), mas `select`, `input[type=time]`, scrollbars e popovers nativos podem renderizar claro conforme SO/navegador | Inconsistência visual em campos de hora/select e barras de rolagem | §4.3.1: `:root { color-scheme: dark; }`; manter `theme-color` como constante documentada (ou gerar no build se houver tokens); testar `input[type=time]` e `select` no Chromium |
| P2-02 | Toast “Desfazer” no Hoje | `TodayPage.tsx:479-489`: toast é o último nó do DOM, aparece após foco ir para o título da agenda (`agendaTituloRef`); some em 8 s; o botão “Desfazer” exige tabular pelo restante da página para ser alcançado | Usuário de teclado pode não alcançar “Desfazer” a tempo | §4.3.4: posicionar o toast/aviso de forma previsível (região de status + ação próxima ao fluxo), anunciar “removido. Desfazer disponível” e garantir alcance por teclado; alternativa: manter foco no item anterior/próximo e tecla de atalho ou mover o toast para antes do conteúdo final |
| P2-03 | Rota desconhecida | `/estudos` → body mostra `"Not Found"` sem `<h1>`, sem título próprio, dentro do shell (`desktop-app`/`mobile-app`) | Link errado/antigo parece tela quebrada | `notFoundComponent` no `router.tsx` com `<h1>Página não encontrada</h1>`, texto, link “Ir para Hoje”, `title` próprio (§4.2.4) |
| P2-04 | Textos/estados | “Sem foco ativo” (shell) vs “Nenhuma sessão ativa ou pausada.”; “Carregando …” com reticências; “Foco indisponível”; título de aba fixo | Microcopy inconsistente e ruído para AT | Unificar vocabulário em §4.3.3/§4.4; “Sem foco em andamento” onde for estado persistente; pontos finais uniformes; não exibir reticências em `aria-live` além do padrão |
| P2-05 | Densidade mobile | Indicadores do Hoje empilham 3 cartões altos (~3×~130 px) antes da agenda; `scrollHeight` do Hoje 2532 px | Muito scroll para chegar à agenda | §4.4: no mobile, indicadores em linhas compactas (rótulo + valor na mesma linha, legenda abaixo) mantendo ordem e tokens; não mudar regra de cálculo |
| P2-06 | Marca/ícone de expandir | `.shell__recolher` usa sempre `IconePainel`; sem indicação direcional de expandir/recolher | Usuário pode hesitar no toggle | §4.2.1: ícone com orientação/estado (ex.: painel + seta/rotação) ou chevron, mantendo `aria-label` e `aria-expanded` |
| P2-07 | `role=status` no vazio | `EstadoVazio` coloca `role="status"` no wrapper que contém botão (`componentes.tsx:55-68`) | Leitura de botão dentro de região viva e anúncio duplicado | §4.3.3: role/status no bloco de texto, ação fora da região viva ou anunciada separadamente |
| P2-08 | `.shell__marca` em rotas internas | `aria-label="Orbe — Hoje"` no link da marca mesmo estando em Tasks (`AppShell.tsx:149`) | Nome acessível sugere destino apenas de Hoje (mas o link leva a `/`, aceitável) | Opcional: `aria-label="Orbe — ir para Hoje"` ou manter “Orbe” + destino no título; alinhar rótulo com o destino |

---

## 4. Direção de correção (especificação implementável)

Princípios: preservar a identidade do DS 2.0 (Carbon/Graphite, Porcelain/Silver, Glacier como ação/foco, Inter 400/700, movimento 120/180 ms, `prefers-reduced-motion`), **não criar regra de produto** e **não criar tokens de cor novos**. Toda decisão de UI abaixo é proposta da Vitrine para a Obra implementar com `taste-impeccable`; onde há escolha em aberto, está marcada.

### 4.1 Sistema de layout, tipografia e tokens

#### 4.1.1 Layout e ritmo

| Elemento | Desktop (≥761 px) | Mobile (≤760 px) | Fonte/token |
| --- | --- | --- | --- |
| Shell | grid `rail 72`/`expanded 232` + `minmax(0, 1fr)` | bloco; cabeçalho no topo; `main` em uma coluna | `--orbe-rail`, `--orbe-expanded` |
| `main` | padding `32 24 64` | padding `24 16 48` | `--orbe-space-32/24/64/16/48` |
| Largura de conteúdo | `max-width: 1040px`, centralizado | 100% | constante documentada `1040px` (não criar token sem necessidade) |
| Ritmo entre seções | `24px` (`--orbe-space-24`); Hoje pode usar `--orbe-gap` (32) apenas nas grades de prioridade/indicadores (`contemplative`) | `16px` (`--orbe-space-16`) | `--orbe-space-*`; `--orbe-gap` só em densidade |
| Cartão (nível 1) | `--orbe-surface`, borda `--orbe-divider`, raio `--orbe-dialog` (16), padding `24`, gap `16` | padding `16`, gap `12` | `.orbe-card` como única base |
| Item dentro do cartão (nível 2) | `--orbe-canvas`, borda `--orbe-divider`, raio `--orbe-button` (8), padding `16`, gap `12` | padding `12` | `.orbe-item` (nova classe utilitária) |
| Seção vazia | dashed `--orbe-border`, raio 16, padding 24 (16 mobile), fundo canvas | idem | `.orbe-empty` |
| Densidade por rota | Shell `operational`; Hoje `contemplative` (no `.page`); Tasks `operational`; Captura diálogo `operational`; Login `contemplative` | idem (atributos explícitos no elemento raiz de cada rota) | `data-orbe="global"` sempre que rota global |

- Adicionar `data-orbe="global"` e `data-density="operational"` ao `.page` de Tasks (`TasksPage.tsx`), e `data-density="operational"` ao `<dialog>` da Captura se o CSS do diálogo precisar de densidade explícita.
- Breakpoint: manter o atual `max-width: 760px` do CSS, com um único breakpoint compartilhado (documentar em comentário no topo da seção mobile; não criar valor “mágico” espalhado). Testar 760 px e 761 px para garantir que não há estado intermediário quebrado.
- Em mobile, o `main` deve começar o mais alto possível (ver §4.2.3); nenhuma tela deve ter rolagem horizontal (`scrollWidth <= clientWidth`).

#### 4.1.2 Tipografia e hierarquia

| Papel | Token | Peso | Uso |
| --- | --- | --- | --- |
| Título de página (`h1`) | `--orbe-title` / `--orbe-title-line` (32/40) | 700 | Hoje, Tasks, Login |
| Display | `--orbe-display` / `--orbe-display-line` (52/60) | 700, tabular | Apenas cronômetro principal em Tasks/Estudos (Hoje usa 32/40 no cartão) |
| Título de seção (`h2`) | `--orbe-body` / `--orbe-body-line` (16/24) | 700 | Cartões, diálogo |
| Corpo / subtítulo | `--orbe-body` / `--orbe-body-line` | 400 | Texto; subtítulo limitado a ~62ch |
| Rótulo / botão / campo | `--orbe-label` / `--orbe-label-line` (14/20) | 700 (rótulo/botão), 400 (valor) | Botões, labels, chips |
| Caption / dica / meta | `--orbe-caption` / `--orbe-caption-line` (12/16) | 400/700 | Dicas, metadados, legenda de indicador |
| Eyebrow / caixa-alta | caption 12/16, 700, `letter-spacing: 0.08em`, `text-transform: uppercase`, cor `--orbe-secondary` | 700 | **Uma única classe `.eyebrow`** para cabeçalhos de página, “Orbe · Sinal”, `item-captura__indice`, `tabela caption` e rótulos de indicador (substituir 0,04/0,06em dispersos) |

- Números (tempos, durações, horas, valores): `font-variant-numeric: tabular-nums` sempre que exibidos em lista/indicador/timer (já existe na maioria; garantir em `agenda-item__hora`, `indicador__valor`, `history-item__valor`, `focus-chip__tempo`).
- Títulos e textos longos: `overflow-wrap: anywhere` em títulos, conteúdo de captura, toasts e células; nada de texto cortado fora de `ellipsis` deliberado com título/tooltip (ex.: chip).
- Não introduzir nova família/peso: Inter 400/700 (OFL já embarcada).

#### 4.1.3 Tokens, cores e medidas de componente

- **Cores semânticas apenas:** `--orbe-canvas`, `--orbe-surface`, `--orbe-divider`, `--orbe-border`, `--orbe-text`, `--orbe-secondary`, `--orbe-action`, `--orbe-focus`, `--orbe-onAction`, `--orbe-attention`, `--orbe-danger`, `--orbe-accent`. Não usar escalas de domínio (`--orbe-jade`, `--orbe-glacier`, `--orbe-porcelain`) diretamente em componentes quando existir papel semântico equivalente. Em particular, `.shell__captura` deve usar o primário padrão (`--orbe-action`/`--orbe-onAction`) sem sobrescrever cores.
- **Sucesso:** o DS 2.0 não tem token semântico de sucesso; o app já usa `--orbe-jade` (acento de finanças) em check de resultado. **Proposta explícita para o DS 2.1 (não bloqueia #15):** adicionar `--orbe-success: var(--orbe-jade)` como alias semântico (nenhuma cor nova), justificado por “estado de sucesso não deve depender do acento de domínio Finanças”. Enquanto não aprovado, usar `--orbe-action` para ícone de sucesso ou manter `--orbe-jade` documentado como exceção temporária; **não** inventar hex novo no app.
- **Medidas de componente:** scale de ícones **16 px** (dentro de badge/chip/alerta compacto) e **20 px** (botões, nav, ícones soltos); marca 28/40 px conforme asset. Para não criar tokens fora do DS sem justificativa, a proposta é atualizar o DS 2.0 em uma rodada própria com `--orbe-icon-sm: 16px`, `--orbe-icon-md: 20px` (justificativa: hoje há 14/18/20 px espalhados, e os ícones não têm papel semântico de layout); até lá, a Obra deve implementar via constante/atributo do componente `Icone` (`tamanho="sm|md"`), sem valores soltos em cada regra.
- **Raios:** `--orbe-button` (8) para controles e itens; `--orbe-dialog` (16) para cartões e diálogos; substituir `border-radius: 4px` do `.kbd` por `--orbe-button` ou constante documentada única. Não criar `--orbe-radius-*`.
- **Sem hex/rgb em CSS de componente.** Exceção documentada: `meta name="theme-color"` no HTML (não aceita var); manter `#0E0F11` com comentário ou gerar no build se o projeto já tiver pipeline para isso. Setar `:root { color-scheme: dark; }` para controles nativos/scrollbars.
- **Espaçamento:** sempre `--orbe-space-*` / `--orbe-gutter`; dimensões de layout (1040, 680, 420, 62ch, 112px textarea) ficam em constantes/comentários de uma seção de tokens locais no CSS (não espalhadas por regras) ou viram tokens oficiais se o DS aprovar. Não adicionar medidas soltas novas.
- **Contraste:** usar somente pares validados da tabela §2.2; lembrar que `--orbe-secondary` sobre `--orbe-divider` é 3,72:1 (não usar para texto). Estados de erro/atenção/sucesso sempre com texto + ícone, não só cor.

### 4.2 Shell, menu e navegação (`AppShell`, `IndicadorDeFoco`, `router`)

#### 4.2.1 Desktop expandido (≥761 px, `shell` sem `--recolhida`)

```text
┌──────────────────────┐
│ [símbolo] Orbe   [◧] │  topo 44px: marca (link /) + toggle 44×44
│ [+ Capturar      C]  │  primário full width (44px) + kbd/badge
│ ◉ Hoje               │  nav: item ativo (aria-current=page, 700, barra)
│ ☰ Tasks              │  nav: inativo 400
│                      │
│ [chip de foco]       │  ativo: estado+título+tempo; vazio: texto curto
│                      │
│ usuário              │  rodapé: usuário (caption) + Sair full width
│ [Sair]               │
└──────────────────────┘
```

- Largura 232 px, padding lateral 12, conteúdo 207 px.
- Item ativo: `aria-current="page"`, peso 700, `--orbe-text`, fundo `--orbe-canvas`, barra esquerda 3 px `--orbe-accent`; inativo peso 400, `--orbe-secondary`; hover como hoje.
- Capturar: variante primária do componente (sem override de cor), `aria-keyshortcuts="C"`, `kbd` decorativo com `aria-hidden="true"`; quando há pendências, badge textual acessível (`N pendentes`) e visual; o botão deve ter nome acessível completo (ex.: `Capturar` + contagem).
- Chip de foco: link para `/tasks`; ativo mostra estado (texto + ícone play/pause), título com ellipsis + `title` completo, tempo tabular; vazio: cápsula curta “Sem foco ativo” (ou texto “Sem foco em andamento” — padronizar copy) com `role="status"` leve. Em foco ativo, o chip é alvo ≥44 px.

#### 4.2.2 Desktop recolhido (rail 72 px)

- `grid-template-columns: var(--orbe-rail) minmax(0, 1fr)`; aside com padding lateral `--orbe-space-8` (55 px úteis) — **corrigir o transbordo**; `overflow-x: hidden` (não `auto`) para nunca criar barra horizontal; `scrollWidth === clientWidth`.
- Topo em **coluna** centralizada:
  - marca: símbolo 28 px dentro de link 44×44, `aria-label="Orbe — ir para Hoje"` (ou “Orbe — Hoje”), texto `.orbe-brand__name` realmente oculto (corrigir seletor/classe; usar `.sr-only` ou `display:none` no visual com nome acessível no link);
  - toggle: botão 44×44 visível e clicável, `aria-expanded="false"`, `aria-label="Expandir navegação"`, ícone com orientação de expandir (ex.: painel com seta ou rotação), `title` “Expandir navegação”.
- Capturar: botão 44×44 só com ícone `+`, `aria-label` “Capturar” (incluir contagem de pendências no nome acessível), badge visual de contagem/dot sobre o ícone (se houver pendências); `title` “Capturar (C)”.
- Nav: links 44×44 centralizados, `aria-label` “Hoje”/“Tasks”, `aria-current="page"` no ativo, barra esquerda/indicador de forma, tooltip em hover/focus (mínimo `title`; ideal tooltip estilizado acessível por foco); peso 700 ativo / 400 inativo.
- Chip de foco: **não usar `display:none`**. Com foco ativo, renderizar chip compacto 44–55 px de largura: ícone play/pause 16 px + tempo tabular em caption (12/16) centralizado, alvo ≥44×44, `aria-label` com estado/título/tempo e link para `/tasks`, tooltip com título completo; sem foco ativo, omitir o bloco (não reservar altura) ou mostrar apenas um ponto/ícone discreto com `aria-label` “Sem foco em andamento” — proposta: omitir no rail e manter o estado vazio no expandido e nas telas.
- Rodapé: usuário oculto visualmente (ou tooltip no avatar? não há avatar; manter apenas `sr-only` ou omitir no rail); botão Sair **ícone 44×44** (`IconeSair`, `aria-label="Sair da conta"`, `title="Sair"`), sem texto estourando.
- Tooltips: todo controle só-ícone no rail tem `aria-label` + `title`; se houver tooltip customizado, aparece em hover **e** `:focus-visible`, com contraste do DS, sem depender de mouse.
- Persistência: manter `orbe.nav.recolhida` em `localStorage` e `useState(lerPreferencia)`; testar recarregar. O foco permanece no toggle depois de recolher/expandir (não desmontar o botão).
- `aria-expanded` e `aria-controls` (apontando para o `<nav>`/aside) no toggle.

#### 4.2.3 Mobile (≤760 px, 390×844)

Objetivo: **cabeçalho compacto**, conteúdo começando cedo, leitura na ordem DOM, alvos ≥44 px.

```text
┌──────────────────────────────────────────┐
│ [símbolo] Orbe [usuário…] [ + Capturar ] [Sair] │  linha 1 (44px): identidade (marca + usuário em caption; usuário oculto visualmente em <360px), Capturar (primário flexível, sem kbd), Sair (ícone 44×44)
│ [◉ Hoje      ] [☰ Tasks   ]              │  linha 2 (44px): abas, 2–3 colunas iguais (futuro Estudos cabe)
│ [Em foco · Tarefa · 00:12:34 →]          │  linha 3 (opcional, só com foco ativo): chip 44–56px
└──────────────────────────────────────────┘
  padding: 8px 16px 8px; gap 8px  → ~112px sem foco / ~176px com foco
```

- **Sem** botão de recolher no mobile (como hoje, `display:none`), e o estado `shell--recolhida` não deve alterar o layout mobile (preferência do desktop permanece no `localStorage`).
- Linha 1 (estratégia explícita para 320–390 px):
  - bloco de identidade à esquerda: link da marca com símbolo + “Orbe” (44 px de altura) e nome do usuário em `caption` (`--orbe-secondary`). **Em ≥360 px** o usuário fica visível na mesma linha com `min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap` e `title={usuario}` (nomes longos truncam sem empurrar Capturar/Sair). **Em <360 px (ex.: 320 px)** o usuário fica apenas em `sr-only`/no nome acessível do botão Sair (“Sair da conta de {usuario}”), porque 320 − 32 (paddings) − 86 (marca) − 112 (Capturar mínimo) − 44 (Sair) − 16 (gaps) deixa só ~30 px — decisão explícita para manter zero overflow em 320 px sem esconder o usuário de AT;
  - botão Capturar primário com rótulo “Capturar” e ícone `+`, `flex: 1 1 auto; min-width: 0` (mínimo 44 px de altura; rótulo visível em ≥320 px — a 320 px sobram ~142 px para o botão com o usuário oculto); se o nome do usuário visível encolher, é o caption que trunca primeiro (ellipsis), não o rótulo do botão;
  - botão Sair apenas ícone (44×44), `aria-label` “Sair da conta” (ou “Sair da conta de {usuario}”) e `title="Sair"`; eliminar a linha “Sair + usuário” separada e a inversão `order`.
  - Em toque (`@media (hover: none)` ou ≤760), **não exibir `kbd C`**; o atalho continua funcionando em teclado físico e no `aria-keyshortcuts`; badge de pendências continua visível no botão.
- Linha 2: `nav` horizontal, cada link `flex: 1`, altura ≥44, ícone 20 + texto 14/20, `aria-current="page"`, peso 700 ativo / 400 inativo, borda inferior 3 px accent no ativo + fundo canvas; no máximo 3 abas na v1 (Hoje/Tasks/Estudos preparado).
- Linha 3: chip de foco só quando há foco ativo, largura total, altura ≥44 (pode ser 56 com título + tempo em linha/duas linhas); quando não há foco, **não renderizar a caixa “Sem foco ativo”** (o estado vazio já aparece em Hoje e no cartão Foco de Tasks; se o produto exigir texto, usar uma linha caption de 16 px, não um alvo de 44 px).
- Sem overflow horizontal (`scrollWidth <= clientWidth` em 320, 360, 390, 760); texto quebra, alvos ≥44; em 320 px o usuário fica `sr-only` (regra acima) e o rótulo “Capturar” permanece visível; `main` começa em y≈112 (sem foco) / ≈176 (com foco).
- O cabeçalho mobile pode ser estático (rola com a página) como hoje; se virar sticky, garantir que não cubra conteúdo/foco de teclado e que a altura seja a mesma medida.

#### 4.2.4 Rotas, foco e título

- **Títulos de documento:** definir metadados por rota (ex.: `Hoje · Orbe`, `Tasks · Orbe`, `Entrar · Orbe`, `Página não encontrada · Orbe`) e aplicar via `useEffect`/helper de rota, inclusive na rota desconhecida; manter `<title>Orbe</title>` no HTML como fallback.
- **Mudança de rota SPA (sem roubar foco no load inicial):**
  - ao detectar `pathname` alterado depois da montagem, focar o `<h1>` da página (`tabIndex={-1}`) ou o `main` com anúncio em região viva (`role="status"`, ex.: “Página Tasks”); preferência: `h1` focado (leitores leem o título) + garantir que o outline de foco do heading seja discreto/visível conforme DS (`:focus-visible` ou `outline` no heading); não mover foco quando o diálogo de captura está aberto (modal) nem em mudanças de query;
  - manter skip link “Pular para o conteúdo” como primeiro tab; após navegar, o foco sai do menu e vai para o conteúdo;
  - `aria-current="page"` permanece nos links de navegação; adicionar marca visual/estrutural de ativo (peso 700 vs 400 + barra/underline) e, se necessário, texto `sr-only` “(página atual)” apenas para reforço de AT (aria-current já cobre).
- **Rota desconhecida:** criar `notFoundComponent` no `router.tsx` com `<h1>Página não encontrada</h1>`, texto curto, link/botão “Ir para Hoje” (dentro do shell quando autenticado, ou tela simples quando não autenticado), título próprio. `/estudos` continuará sendo 404 até #9; o importante é não mostrar “Not Found” cru.
- **Back/forward:** o efeito de foco/anúncio deve rodar também em `popstate`; testar.

### 4.3 Componentes e estados compartilhados

#### 4.3.1 Base visual (tokens)

- Consolidar `app.css` em seções claras (tokens/base, componentes, shell, telas, estados, mobile) e remover regras duplicadas/órfãs (ex.: `.shell__marca-texto`, redefinições de `.orbe-alert` no fim do arquivo, `.shell__captura` com cores próprias).
- `:root { color-scheme: dark; }` (em `app.css` ou `tokens.css` se aprovado no DS) para `select`, `input[type=time]`, popovers e scrollbars; manter `theme-color` documentado.
- Criar classes utilitárias de item/superfície (`.orbe-card` nível 1, `.orbe-item` nível 2) e fazer `.indicador`, `.login-card`, `.task-item`, `.history-item`, `.agenda-item`, `.item-captura` reutilizarem-nas em vez de repetir cor/borda/raio/padding.
- Unificar `.kbd` em raio `--orbe-button`; ícones 16/20 via `Icone` (sem px solto); `.orbe-brand` sem `letter-spacing` improvisado ou alinhado ao logotipo/DS.

#### 4.3.2 Botões e ações

| Variante | Uso | Aparência (tokens) | Observações |
| --- | --- | --- | --- |
| `primario` | Ação principal do contexto: Entrar, Interpretar, Confirmar N itens, Criar tarefa, Adicionar compromisso, Iniciar foco **somente** no cartão Próxima tarefa (Hoje) ou quando for a única ação principal do cartão, Retomar foco | fundo `--orbe-action`, texto `--orbe-onAction`, borda igual; hover porcelain | Máximo 1 por cartão/rodapé; em formulários e rodapé mobile, largura total (`flex:1`/100%); nunca reimplementar cores. **Na lista de tarefas de Tasks, “Iniciar foco” é `secundario`** (há um por item; nunca vários primários no mesmo cartão) |
| `secundario` | Alternativa/neutra: Cancelar, Fechar, Abrir Tasks, Pausar foco, Tentar novamente, Remover com Desfazer, Manter como novo, Confirmar interpretação, **Iniciar foco nos itens da lista de tarefas** | fundo transparente, borda `--orbe-border`, texto `--orbe-text`; hover fundo canvas/borda action | Retorno de foco/teclado preservado; `BotaoLink` para navegação com aparência de botão |
| `perigo` | Ação destrutiva/terminal sem desfazer imediato: Descartar captura, Descartar tudo, Descartar item, Encerrar foco | fundo transparente, borda/texto `--orbe-danger`; hover fundo canvas | “Remover compromisso” tem Desfazer → segue `secundario` com ícone de lixeira; “Descartar item” sem desfazer → `perigo` (ícone+texto), não cinza |
| `texto` (ghost) | Baixa ênfase inline (ex.: ação terciária dentro de item), sempre com rótulo textual e alvo 44 | sem borda/fundo, texto `--orbe-text`/`--orbe-secondary`; pode combinar com tom danger em variante própria | Remover a gambiarra `secundario + className="orbe-button--texto"`; virar variante oficial ou `Botao variante="texto"` |
| ícone | Somente ícone com ação clara: fechar diálogo, recolher/expandir, mostrar/ocultar senha, Sair no rail/mobile | 44×44, borda `--orbe-border`, `aria-label` obrigatório + `title` | Nunca sem nome acessível; tooltip em hover/focus quando no rail |

- Estados: hover (como atual), `:active` (feedback curto de borda/fundo, sem animação longa), `:focus-visible` `2px solid var(--orbe-focus)` offset 2, `disabled` legível e distinto sem `opacity` global (ex.: borda `--orbe-divider`, texto `--orbe-secondary` sobre superfície, fundo canvas; para primário desabilitado usar superfície + texto secondary, mantendo contraste ≥4,5), `cursor: not-allowed` em disabled. Respeitar `prefers-reduced-motion`.
- `Botao` polimórfico ou `BotaoLink`: aceitar `as="a"`/`Link` com as mesmas classes e estados; remover `<Link className="orbe-button ...">` espalhado.
- Loading em botão: manter o rótulo progressivo (`Entrando…`, `Criando…`, `Confirmando…`) e `disabled`; opcional spinner discreto não essencial.

#### 4.3.3 Estados transversais (carregando, vazio, erro, sucesso)

Criar componentes em `frontend/src/design-system/componentes.tsx` (ou `estados.tsx`, exportado pelo design system) e usá-los em todas as telas:

- **`EstadoCarregando`**: bloco com esqueleto de dimensões reservadas (evita salto) + texto visível `role="status"` (“Carregando Hoje…”, “Carregando tarefas…”, “Carregando foco…”, “Carregando rascunho de captura…”), esqueleto `aria-hidden="true"`. Para carregamento inicial de Hoje, manter `EsqueletoHoje` como composição de esqueletos; para cartões de Tasks/diálogo/Guarda usar o mesmo componente base. Quando houver dados anteriores, manter a última leitura e indicar atualização sem apagar conteúdo.
- **`BlocoErro`**: cartão/superfície com ícone `IconeAlerta` 20 px (danger; escala 16/20), título em corpo 700, texto de apoio (`section-hint`/detalhe), ações (botão `secundario` com `IconeAtualizar` “Tentar novamente”); `role="alert"` no título/bloco de mensagem (não no botão). Variantes:
  - erro total (Hoje/Guarda): cartão com borda `--orbe-danger`, ícone, mensagem, dica (conexão/last reading) e retry;
  - erro parcial (cartões de Tasks): mesmo bloco compacto dentro do cartão, com espaçamento `--orbe-space-8` entre alerta e botão; nunca `<div>` cru;
  - erro de validação/campo: `Alerta`/mensagem de campo com ícone, `aria-describedby` por campo (§4.3.5);
  - erro de ação (mutation): faixa/`Alerta` no topo do cartão/tela, com ícone e dismiss/retry quando fizer sentido.
- **`Alerta`**: padronizar ícone `IconeAlerta` em **16 px** (alinhado à escala 16/20 e ao aceite §6.2) injetado pelo próprio componente + texto; usar em Login (validação/servidor), Tasks (erros de ação/consulta), Hoje (erro de ação) e Captura (erros de interpretação/edição) e manter `role="alert"`. Remover o `<IconeAlerta />` manual dentro de `<Alerta>` em `DialogoCaptura.tsx:635-638` para não duplicar o ícone quando o componente centralizar. Não usar alerta vermelho sem texto explicativo.
- **`EstadoVazio`**: manter “Sem registro” + descrição + ação opcional; **remover `role="status"` do wrapper que contém botão** (ou colocar `role="status"` apenas no bloco de texto e deixar a ação fora da região viva). Ações vazias usam componentes de botão/link padrão.
- **`AvisoSucesso`/anúncio**: região viva (`role="status" aria-live="polite"`) usada com mensagens curtas no formato “Ação concluída.”. **Tasks** ganha uma região viva própria (hoje não tem). **Hoje** já tem região de anúncio (`TodayPage.tsx`) e **Captura** já tem `anuncioInterno` no diálogo (`DialogoCaptura.tsx:1098-1100`) + `#anuncio-captura` no shell (`AppShell.tsx:232`): reutilizar as existentes, sem criar região duplicada e com **um anúncio por evento** (eventos enquanto o diálogo está aberto usam `anuncioInterno`; eventos após fechar/descartar usam `#anuncio-captura` do shell). **Login** só tem erros de validação/servidor (em `Alerta`/`role="alert"`) e não precisa de região de sucesso. Para ações com undo usar toast/aviso com ação “Desfazer” acessível por teclado (§4.3.4). Cor/ícone de sucesso com texto explícito.
- **Cabeçalho em erro:** em Hoje, quando `hoje.isError && dados === undefined`, **não renderizar o esqueleto de data** (`TodayPage.tsx:374-378`); exibir apenas `Hoje` + subtítulo (e opcionalmente eyebrow “Hoje” estável) sem barra cinza; quando houver dados anteriores, manter a data da última leitura.
- **Copy unificada:** “Carregando …” com `…`; estados negativos “Sem registro” / “Nenhum(a) …”; revisar “Sem foco ativo” vs “Sem foco em andamento” (proposta: usar **“Sem foco em andamento”** no conteúdo/descrição e “Sem foco ativo” apenas se o chip precisar de rótulo curto; padronizar em uma única string por componente).

#### 4.3.4 Feedback de ação e Desfazer (Hoje/Tasks)

- Tasks: após criar, concluir, iniciar/pausar/retomar/encerrar, anunciar em `role="status"` (ex.: “Tarefa criada.”, “Tarefa concluída.”, “Foco pausado.”); manter foco no controle acionado ou no campo título após criar (hoje o foco permanece no botão submit; explicitar e testar). Erros de ação já usam `Alerta` no topo; padronizar com ícone.
- Hoje: ao remover compromisso, o foco hoje vai para o título da agenda e o toast fica no fim do DOM. Proposta: manter o título da agenda focado (ou próximo item) e mover o toast para uma região próxima ao conteúdo/fim da agenda no DOM, com o botão “Desfazer” alcançável em poucos Tabs; anunciar “Compromisso “X” removido. Desfazer disponível.” na região viva; manter timeout de 8 s com pausa em hover/focus se viável, ou pelo menos garantir que o foco não seja perdido se o toast sumir. Não mudar a regra de remoção imediata + Desfazer.
- Captura: já anuncia resultado/descarte/erro; manter. Não alterar regras de confirmação parcial/idempotência.

#### 4.3.5 Campos e validação (Login, Tasks, Hoje, Captura)

- Estrutura padrão de campo: `<div class="orbe-field">` com `<label>` visível (`--orbe-label` 700), controle 44+ px, dica `field-hint` (caption secondary) com `id`, erro `campo__erro`/`Alerta` com `id` e ícone; `aria-invalid` **somente** quando aquele campo tem erro; `aria-describedby` combina dica + erro do campo; foco no primeiro campo inválido após submit; limpar erro do campo ao editar.
- Login: validar `usuario` e `senha` separadamente (ex.: “Informe o usuário.” / “Informe a senha.”), focar o primeiro vazio; manter erro de servidor (credenciais/429) em `Alerta` no formulário e ligado aos campos via `aria-describedby`; limpar ao novo submit; manter mostrar/ocultar senha com `aria-pressed`/`aria-controls` e alvo 44.
- Campos nativos (`select`, `input[type=time]`, `textarea`): mesmas classes/tokens, `color-scheme: dark`, altura mínima 44, padding 12, fonte 16; `textarea` min-height 112 (constante documentada) e `resize: vertical`.
- Captura: manter o comportamento atual de edição/validação por item (já acessível e testado no e2e); apenas aplicar os estilos/variante de descarte e os componentes de estado.

#### 4.3.6 Diálogo de Captura (`DialogoCaptura`)

- **Geometria:** desktop `width: min(680px, calc(100vw - 32px))`, `max-height: min(90vh, 860px)`; mobile `width: calc(100vw - 16px)`, **`max-width: calc(100vw - 16px)`** (para vencer o max-width padrão do UA; decidir margem 8 px e validar; se a margem desejada for 16 px, usar `calc(100vw - 32px)`), `max-height: calc(100dvh - 16px)`; `display: grid` com linhas `auto minmax(0, 1fr) auto` (cabeçalho/corpo/rodapé) para o rodapé sempre visível e o corpo rolável. Adicionar `interactive-widget=resizes-content` ao meta viewport (opcional, validar no Android) para o teclado virtual encolher a viewport.
- **Cabeçalho:** eyebrow + `h2` (título da etapa), fechar 44×44 com `aria-label="Fechar captura"`; manter foco programático no heading sem outline apenas por ser heading (documentar), focos de campos com outline normal.
- **Rodapé:** desktop em duas áreas (ação destrutiva à esquerda; dica + primário à direita, como hoje, mas com hierarquia clara); mobile compacto:
  - dica de confirmação em `caption` (preferir texto curto de uma linha quando possível, ex.: “2 itens pendentes ficam no rascunho.”);
  - primário (Interpretar/Confirmar) em largura total e 44 px;
  - descartar/cancelar em botão de 44 px, com variante correta (`perigo` para descartar captura/itens sem desfazer; texto/ghost para ações terciárias), sem empilhar 3 botões de mesmo peso;
  - aceitar que o rodapé cresça quando o texto quebrar, mas manter corpo rolável e primário sempre visível em 390×844 e 390×500 (testar revisar e escrever).
- **Foco/teclado:** manter `showModal`, foco inicial no campo de texto (ou primeiro campo da revisão), `Esc` fecha preservando rascunho e devolve foco à origem (já funciona), `Ctrl/Cmd+Enter` avança etapa. Para garantir “Tab preso no diálogo”: opcionalmente adicionar handler em `onKeyDown` que, ao Tab no último focável, leve foco ao primeiro (e Shift+Tab no primeiro → último); verificar que o passo `body` do Chromium headless desaparece. Não remover o comportamento nativo de Escape/backdrop/inert.
- **Itens:** status sempre texto + ícone (já OK); aplicar `orbe-item` e campos padrão; “Descartar item” com variante de perigo/ghost danger; ações pendentes (`Manter como novo`, `Confirmar interpretação`) como secundárias com rótulos `sr-only` atuais; manter ordem de tabulação e foco ao remover/editar.
- **Estados:** usar `EstadoCarregando`/`BlocoErro` compartilhados para carregar rascunho/erro de carregamento/erro de interpretação; manter texto original preservado, erro mantendo texto, resultado confirmado e pendências inalterados em comportamento/SQL.

### 4.4 Padrões por tela (checklist de composição)

**Login (`/login`)**
- Tela simples centralizada, `data-orbe="global" data-density="contemplative"`, superfície `.orbe-card` 420 px; marca grande; eyebrow “Acesso pessoal”; `h1` “Entrar no Orbe”; subtítulo; campos padrão; validação por campo + foco; botão primário full width; erros de validação/servidor em `Alerta` (com ícone central, `role="alert"`); **não há estado de sucesso no Login**, então não criar região viva de sucesso; toggle de senha 44; nenhuma mudança de segurança/auth.

**Hoje (`/`)**
- Ordem desktop: cabeçalho (data/eyebrow, h1, subtítulo) → aviso de prioridade/descoberta → grade prioridade (próximo compromisso + foco em andamento) → indicadores 3 colunas → grade agenda + próxima tarefa; estados de erro/carregando/vazio conforme §4.3.3; toast de desfazer acessível (§4.3.4).
- Ordem mobile: mesma ordem em coluna única, mas: cabeçalho do shell compacto (§4.2.3); indicadores em linhas compactas (rótulo + valor na mesma linha, legenda abaixo; 3 blocos empilhados ocupam ~180–210 px em vez de ~390 px); cartões com padding 16; ações primárias de cartão em largura total quando fizer sentido; `data-density="contemplative"` preservado; nenhum overflow; manter regras de 0 × Sem registro, descoberta com evidência, remoção com desfazer.
- Erro inicial sem esqueleto de data; erro com última leitura mantém dados; botões de retry/alerta padronizados.

**Tasks (`/tasks`)**
- Declarar `data-orbe="global" data-density="operational"` no `.page`; cabeçalho eyebrow “Tasks · foco”/h1/subtítulo (manter copy ou alinhar ao padrão de eyebrow); grade superior “Nova tarefa” + “Foco” (mobile empilha); lista de tarefas; histórico; usar `EstadoCarregando`/`BlocoErro`/`EstadoVazio` compartilhados; **criar região viva própria** para anunciar criação/conclusão/pausa/retomada/encerramento; botões conforme §4.3.2 — no cartão Foco: **Retomar foco `primario`** (única ação principal) e Encerrar foco `perigo`; pausar `secundario`; na **lista de tarefas: Iniciar foco `secundario` por item** (pode haver vários itens no mesmo cartão; nunca `primario` na lista), Concluir `secundario`; manter relógio global e invalidações atuais; foco e alvos 44; teste de lista longa (títulos longos quebram com `overflow-wrap`).
- Em mobile, itens de tarefa e histórico: info/status em bloco, ações em linha que quebra (`flex-wrap`), botões ≥44 com `flex:1 1 180px` (ou 2 colunas) sem overflow.

**Captura (diálogo global em qualquer rota autenticada)**
- Botão `+ Capturar` no shell (primário; no mobile compacto sem `kbd`), atalho `C` mantido; diálogo conforme §4.3.6; estados escrever/interpretando/revisar/confirmado/erro/carregando com componentes compartilhados; **reutilizar as regiões vivas existentes**: `anuncioInterno` dentro do diálogo para eventos enquanto aberto e `#anuncio-captura` no shell para eventos após fechar/descartar, sem duplicar o mesmo anúncio; `Alerta` centraliza o ícone (remover `<IconeAlerta />` manual de `DialogoCaptura.tsx:635-638`); pendências e confirmação parcial inalteradas; foco/retorno/Esc/`Ctrl/Cmd+Enter`; rodapé mobile compacto; nada de alteração de API/schema/regras.

**GuardaDeSessao / tela simples**
- Usar os mesmos tokens/componentes base; `tela-simples` com `EstadoCarregando` e `BlocoErro`; manter marca e retry; título de página consistente se aplicável.

### 4.5 Acessibilidade e visual (regras transversais)

- **Teclado:** todos os controles nativos; ordem de tabulação segue leitura visual (corrigir inversão Sair/usuário no mobile e navegação pós-rota); foco visível `2px solid var(--orbe-focus)` offset 2 em todos os focáveis (incluindo links de nav, rail, dialog, ações de captura, toast); skip link primeiro; `Esc` em diálogos; `Ctrl/Cmd+Enter` na captura; handler de wrap de Tab no diálogo se necessário.
- **Alvos:** mínimo `--orbe-target` 44×44 em botões, ícones, nav, chips, ações de item/toast e campos (altura ≥44); espaçamento entre ações ≥8 px (--orbe-space-8). Alvos já estão OK nas medições atuais — manter e adicionar teste no e2e.
- **Estado além de cor:** todo status com texto + ícone (selos, alertas, sucesso, foco, pendências); link ativo com `aria-current` + forma/peso; foco de teclado com outline visível; erro de campo com mensagem + ícone + `aria-invalid`; nunca depender de cor isolada.
- **Contraste:** usar apenas pares validados; não usar Silver sobre Titanium/Divider para texto; validar disabled e estados hover/focus com axe e/ou cálculo; manter textos em `--orbe-text`/`--orbe-secondary` sobre canvas/surface.
- **Movimento:** 120/180 ms apenas em cor/borda/abertura; `prefers-reduced-motion` zera tokens; não adicionar animações decorativas; transições de shell não devem causar layout shift perceptível (preferir troca discreta ou respeitar reduced motion; medir CLS se animar).
- **Conteúdo extremo:** títulos longos (tarefa, compromisso, item, texto de captura) com `overflow-wrap: anywhere`; usuário longo truncado no mobile com ellipsis/title; listas longas rolam na página (ou dentro do diálogo); nada cortado sem ellipsis deliberado.
- **Zoom/texto:** suportar zoom 200% no desktop (viewport CSS ~720 px cai no layout mobile) sem overflow horizontal; testar 320 px mínimo no mobile; font-size base 16 px nos inputs (evita zoom iOS).

---

## 5. Matriz de correções por arquivo/componente

| Arquivo/componente | Achados | Correção (resumo) | Aceite/observação |
| --- | --- | --- | --- |
| `frontend/src/design-system/app.css` | P0-01, P0-02, P1-01, P1-05, P1-06, P1-07, P2-01, P2-06 | Corrigir seletor da marca no rail; padding/estrutura do rail (empilhar topo, ocultar textos, ícones 44, sem overflow-x); chip compacto e badge no rail; mobile header 2 linhas + chip ativo; remover cores próprias de `.shell__captura`; padronizar raios 8/16, ícones 16/20, `.kbd`; unificar `.orbe-card`/`.orbe-item`; `color-scheme: dark`; dialog `max-width` mobile; rodapé mobile compacto; regras de foco/hover/disabled; consolidar seções e remover regras órfãs/duplicadas | `aside.scrollWidth <= clientWidth`; nenhum filho fora do rail; todos os alvos ≥44; sem hex solto; `app.css` sem `.shell__marca-texto`; `data-density` coerente |
| `frontend/src/design-system/componentes.tsx` (e, se preferir, `estados.tsx` novo) | P0-01, P1-03, P1-05, P1-06, P2-07 | Corrigir classe da marca (`orbe-brand__name`/`.sr-only`); `Icone` com tamanho 16/20; `Botao` polimórfico/`BotaoLink` e variantes `primario/secundario/perigo/texto`; `BotaoIcone`; `Alerta` com ícone consistente (16 px injetado pelo componente; remover ícone manual da Captura); `EstadoVazio` sem role=status no wrapper com ação; novos `EstadoCarregando`, `BlocoErro` (ícone 20 px), `AvisoSucesso`; `Cartao` níveis 1/2 ou utilitário | Componentes usados por todas as telas; sem `<Link className="orbe-button ...">` espalhado; sem ícone duplicado em `Alerta`; axe 0; nomes acessíveis |
| `frontend/src/app/AppShell.tsx` | P0-01, P0-02, P1-01, P1-02, P1-06, P2-08 | Reestruturar shell desktop expandido/recolhido e mobile conforme §4.2; tooltips/labels no rail/mobile; badge de captura visível no ícone; chip ativo/vazio; usuário no bloco de identidade mobile (≥360 px visível com ellipsis/title; <360 px sr-only no nome acessível do Sair); Sair ícone 44 no rail/mobile; rota ativa com `aria-current` + peso; efeito de mudança de rota (foco h1/main + anúncio) sem roubar foco inicial; não desmontar controles ao alternar | Testes de teclado/rota/clique/reload; preferência persistida; header mobile ≤120/≤176 px; 0 overflow em 320/360/390/760; foco permanece no toggle |
| `frontend/src/app/IndicadorDeFoco.tsx` | P0-02, P1-01, P2-04 | Variantes: expandido (atual), rail compacto (ícone estado + tempo, alvo 44, aria-label completo, tooltip), mobile (linha 3 opcional só ativo), vazio sem caixa 44 no mobile/rail; copy unificada | Foco ativo visível no rail/mobile; relógio continua; link leva a `/tasks`; sem overflow |
| `frontend/src/app/router.tsx` | P1-02, P2-03 | Metadados de rota/títulos; `notFoundComponent` acessível; manter rotas atuais `/`, `/tasks`, `/login`; preparar adição futura de `/estudos` sem refatorar shell | Título por rota; `/estudos` mostra estado tratado com h1 e link; back/forward |
| `frontend/src/app/GuardaDeSessao.tsx` | P1-03 | Usar `EstadoCarregando`/`BlocoErro`/tokens; tela simples consistente; título de login/sessão | Estados carregando/erro acessíveis, sem overflow |
| `frontend/src/modules/auth/LoginPage.tsx` | P1-04, P1-06 | Validação por campo com foco no primeiro inválido e `aria-invalid`/`aria-describedby` corretos; limpar erro ao editar; botão via componente; erros via `Alerta` com ícone central; manter toggle de senha; sem região viva de sucesso (Login só tem erros) | Teste de formulário vazio e só um campo vazio; foco no inválido; axe 0 |
| `frontend/src/modules/today/TodayPage.tsx` | P1-03, P1-06, P2-02 | Não exibir esqueleto de data em erro sem dados; usar `BlocoErro`/`EstadoCarregando`; links como `BotaoLink`; toast/Desfazer alcançável por teclado + anúncio; manter regras de descoberta/indicadores/agenda | Estados erro/carregando/vazio; foco/toast; sem regressão de Hoje |
| `frontend/src/modules/today/componentes.tsx` | P1-05, P1-06, P2-05 | `CartaoIndicador` usa `Cartao`/`orbe-item` e layout compacto mobile; botões via componente/`BotaoLink`; campos/erros padrão; botão “Remover” com semântica coerente (secundário com desfazer); tabela de descoberta responsiva (sem overflow) | Mobile indicadores compactos; sem overflow; contraste |
| `frontend/src/modules/tasks/TasksPage.tsx` | P1-03, P1-05, P1-06 | Adicionar `data-orbe="global" data-density="operational"`; substituir estados crus por componentes compartilhados (carregando/erro/vazio); usar `Alerta` com ícone; **criar região viva própria** para criação/conclusão/foco; botões conforme matriz — **Iniciar foco na lista de tarefas = `secundario`**, Retomar foco no cartão Foco = `primario`, Encerrar foco = `perigo`, Pausar/Concluir = `secundario`; manter fluxo/relógio | Tasks erro/vazio/carregando padronizados; anúncios em região viva própria; nunca vários primários na lista; axe 0; e2e Tasks/Focus verde |
| `frontend/src/modules/capture/DialogoCaptura.tsx` | P1-06, P1-07, P2-07 | Aplicar variante de perigo/ghost em “Descartar item”; usar componentes de estado compartilhados; remover `<IconeAlerta />` manual de dentro de `<Alerta>` (ícone passa a ser central); reutilizar `anuncioInterno` + `#anuncio-captura` sem duplicar anúncio; rodapé mobile compacto com hierarquia; `max-width` via CSS; handler de wrap de Tab (se necessário); manter foco/retorno/Esc/Ctrl+Enter e regras de rascunho/confirmação | 390×844 e 390×500 com cabeçalho/rodapé visíveis; foco preso; 0 overflow; sem anúncio/ícone duplicado; e2e Captura verde |
| `frontend/src/design-system/tokens.css` (e `docs/design-system/tokens.css` se aprovado) | P1-05, P2-01 | Sem alteração obrigatória em #15. Proposta DS 2.1 **opcional e justificada**: alias semântico `--orbe-success: var(--orbe-jade)` e escala de ícones `--orbe-icon-sm: 16px` / `--orbe-icon-md: 20px`; `color-scheme` pode ficar em `app.css` | Não criar cores novas; se tokens forem adicionados, atualizar `docs/design-system/tokens.css`/README/HTML na mesma mudança de DS (fora do escopo de implementação se não aprovado) |
| `frontend/index.html` | P1-05, P2-01, P2-02 | `color-scheme: dark` via CSS; opcional `interactive-widget=resizes-content` no viewport; `theme-color` documentado (hex fixo de meta) | Sem mudança de título/SEO além do fallback |
| `frontend/e2e/walking-skeleton.spec.ts` + testes Vitest | Aceite | Adicionar asserts de shell expandido/recolhido/mobile, foco/título pós-rota, alvos ≥44, overflow, axe default já existente, estados de erro/vazio/carregando (mock) e validação de Login; preservar todos os fluxos atuais | `make check` e `make gate-pr` verdes via heavy-run v2 |

---

## 6. Critérios de aceite verificáveis (para Orbe · Obra / Prova)

### 6.1 Shell/menu e navegação

- [ ] Em 1440×900 expandido: rail 232 px; logo + toggle + Capturar + nav + chip + rodapé sem overflow; link ativo com `aria-current="page"`, peso 700 e barra accent; foco visível em todos.
- [ ] Em 1440×900 recolhido: `aside.scrollWidth <= aside.clientWidth`; nenhum descendente visível fora do retângulo do aside; toggle 44×44 visível e clicável/operável por teclado (`aria-expanded="false"`, rótulo “Expandir navegação”); marca apenas símbolo em link 44×44; Sair 44×44 só ícone com nome acessível; Capturar 44×44 com badge de pendências visível quando houver; nav 44×44 com tooltip/label; chip de foco ativo visível (estado + tempo) e clicável; sem foco ativo, sem bloco vazio reservado.
- [ ] Preferência de recolhimento persiste após reload; expandir restaura o layout sem perda de foco (foco permanece no toggle).
- [ ] Em 390×844: sem botão de recolher; cabeçalho mobile em 2 linhas + chip só quando ativo; altura ≤120 px sem foco e ≤180 px com foco; conteúdo (`main`) começa após o cabeçalho; `kbd C` não aparece em toque; identidade/usuário visível em ≥360 px (truncado com ellipsis + `title` se longo) e, em <360 px (ex.: 320 px), usuário apenas `sr-only`/no nome acessível do Sair; Sair 44×44; abas com 44 px de altura, ativo por peso+barra+`aria-current`; ordem DOM = leitura visual; `scrollWidth <= clientWidth` em 320/360/390/760 e rótulo “Capturar” visível em 320 px.
- [ ] Navegação SPA (clique e teclado): ao mudar de rota, `document.title` muda (`Hoje · Orbe`, `Tasks · Orbe`, `Entrar · Orbe`, `Página não encontrada · Orbe`), foco vai para o `<h1>`/conteúdo ou há anúncio em região viva, sem roubar foco no carregamento inicial; skip link continua sendo o 1º Tab; `aria-current` atualiza; Back/Forward funcionam; `/estudos` (rota inexistente) mostra estado tratado com `<h1>` e link “Ir para Hoje”.
- [ ] `C` abre captura fora de campos/diálogo; foco inicial no campo; `Esc` fecha e devolve foco à origem; `Ctrl/Cmd+Enter` avança; fundo inerte; Tab não focar controles do fundo (ciclo fechado no diálogo; se o Chromium headless ainda passar por `body`, validar com handler de wrap).
- [ ] Estado de foco em andamento continua visível/correndo ao trocar de rota, recolher/expandir o menu (rail/mobile) e abrir/fechar captura; nada pausa/encerra por causa da UI.

### 6.2 Padronização visual e componentes

- [ ] Nenhuma cor solta nova em CSS/TSX de componente; usar apenas papéis semânticos (`--orbe-*`); `.shell__captura` sem override de cor; sucesso documentado conforme decisão de token (alias proposto ou `--orbe-action`).
- [ ] Ícones em 16/20 px (marca 28/40); raios 8/16 (sem 4 px solto); `.orbe-card` como base de cartão e `.orbe-item`/utilitário para itens; `.indicador`/`.login-card`/`.task-item`/`.history-item`/`.agenda-item`/`.item-captura` sem duplicar superfície/borda/raio; `.kbd` consistente.
- [ ] `.eyebrow` único (12/16, 700, 0,08em, uppercase, secondary) aplicado a cabeçalhos/kickers/tabelas/rótulos de indicador; números tabulares; títulos longos com `overflow-wrap:anywhere`; sem corte de texto.
- [ ] Botões somente via componente/`BotaoLink`: variantes primária/secundária/perigo/texto/ícone; no máximo 1 primário por cartão/contexto (na lista de tarefas de Tasks, “Iniciar foco” é `secundario`; `primario` fica no cartão Foco/Próxima tarefa); estados hover/active/focus/disabled definidos e legíveis (contraste ≥4,5 no texto); ações destrutivas sem desfazer em perigo (Descartar item/captura/tudo, Encerrar foco); ações com desfazer/neutras em secundário.
- [ ] `data-orbe="global"` e densidades explícitas: Tasks `operational`, Hoje `contemplative`, Login `contemplative`, Captura operacional; ritmo de página 24 desktop/16 mobile; cartão padding 24/16.
- [ ] Estados `EstadoCarregando`, `BlocoErro`, `EstadoVazio`, `Alerta`, `AvisoSucesso` compartilhados e usados em Login, Hoje, Tasks, Captura e Guarda; Hoje em erro inicial sem esqueleto de data; Tasks sem `<div>` cru de erro; `Alerta` com ícone central de **16 px** (removido o `<IconeAlerta />` manual da Captura) e `BlocoErro` com ícone de **20 px**, dentro da escala 16/20; `EstadoVazio` sem botão dentro de `role=status`; copy unificada (“Carregando …”, “Sem foco em andamento” etc.).
- [ ] Login valida campo a campo: `aria-invalid` só no campo errado, `aria-describedby` ligado ao erro/dica, foco no primeiro inválido, erro limpa ao editar; mostrar/ocultar senha preservado com 44 px.
- [ ] Tasks anuncia criação/conclusão/pausa/retomada/encerramento em **região viva própria**; Hoje mantém anúncio e Desfazer acessível; Captura reutiliza `anuncioInterno` no diálogo + `#anuncio-captura` no shell, com um anúncio por evento (sem duplicar); Login não cria região de sucesso (só erros em `Alerta`/`role=alert`).

### 6.3 Mobile, acessibilidade e visual

- [ ] 390×844 e 1440×900: zero overflow horizontal em login, Hoje, Tasks, Captura (escrever/erro/revisar/confirmado) e shell expandido/recolhido/mobile; zero overflow interno no diálogo.
- [ ] Todos os alvos interativos ≥44×44 px (incluindo botões de ícone, nav, chip, itens, toast, fechar diálogo, mostrar senha).
- [ ] Axe default **sem filtro de tags**: 0 violações `serious`/`critical` em todos os cenários e viewports acima (meta: 0 violações totais como hoje).
- [ ] Foco visível (`2px solid var(--orbe-focus)`, offset 2) em todos os controles, inclusive nav/rail/diálogo/toast; ordem de tabulação coerente; Skip link funcional; `Esc` fecha diálogo e devolve foco; sem armadilha de foco quebrada.
- [ ] Estado além da cor: selos/alertas/sucesso/foco/ativo/erro sempre com texto e ícone/forma; contraste dos pares do DS; não usar Silver sobre Titanium para texto; `color-scheme: dark` em controles nativos/scrollbar.
- [ ] `prefers-reduced-motion: reduce` zera `--orbe-feedback`/`--orbe-panel` e transições; nenhuma animação essencial; sem salto de layout perceptível em carregamento (alturas reservadas).
- [ ] Diálogo de Captura: margem/largura mobile conforme spec (sem `max-width` UA inesperado); rodapé compacto com primário full width; cabeçalho/rodapé visíveis e corpo rolável em 390×844 e 390×500 (teclado simulado); itens empilham campos; foco/retorno/Esc/atalhos preservados.
- [ ] Conteúdo extremo: títulos longos quebram, usuário longo trunca com ellipsis/title no mobile, texto de captura longo rola dentro do diálogo sem overflow.

### 6.4 Regressão e gates

- [ ] `make check` e `make gate-pr` verdes via `heavy-run` v2 (sem afrouxar checks), incluindo o e2e atual de Login, Tasks/Focus (relógio/troca de rota/reload), Hoje (criar/remover/desfazer/descoberta/estados) e Captura (atalho, rascunho, erro/retry, edição, pendências, confirmação parcial, descarte) em 1440×900 e 390×844.
- [ ] Novos testes (Vitest/Playwright + axe) cobrem o aceite de §6.1–§6.3; revisão independente + verify da Orbe · Prova **APPROVE**; sem alteração de API/schema/regras de produto.
- [ ] Stack local 8090/5173 atualizado e conferido pela Prova; issue #15/Project/passagem sincronizados.

---

## 7. Evidências anexadas (resumo bruto)

Execução de QA (30/12/2026, `heavy-run` medium, `qa:orbe`, `port:5173`, label `orbe#15-vitrine-qa`): 8 cenários, 0 erros, ~43 s. Resultado bruto: `/tmp/opencode/qa-orbe15/resultados.json` (temporário). Resumo por cenário:

| Cenário | Viewport | Axe (total / serious+critical) | Overflow horizontal | Alvos <44 | Destaques |
| --- | --- | --- | --- | --- | --- |
| Login | 1440×900 | 0 / 0 | 0 | 0 | validação vazia: foco no botão; ambos os campos inválidos |
| Login | 390×844 | 0 / 0 | 0 | 0 | idem; card 342 px, alvos 44 |
| App (Hoje + Tasks) | 1440×900 | 0 / 0 | 0 | 0 | recolhido: aside scroll 150/71; toggle fora do rail; chip display none |
| App (Hoje + Tasks) | 390×844 | 0 / 0 | 0 | 0 | aside 273 px; main y=273; kbd C visível |
| Captura (escrever/Erro/Revisar/Confirmado) | 1440×900 | 0 / 0 | 0 | 0 | revisar: 4 itens, rodapé 121 px; erro mantém texto/foco |
| Captura (escrever/500px/Erro/Revisar) | 390×844 | 0 / 0 | 0 | 0 | diálogo 352 px (19 px margem); revisar rodapé 161 px; 500px ok no escrever |
| Estados mock Hoje/Tasks (erro/vazio) | 1440×900 | 0 / 0 | 0 | 0 | Tasks erro com div crua; Hoje erro com esqueleto de data |
| Estados mock Hoje/Tasks (erro/vazio) | 390×844 | 0 / 0 | 0 | 0 | mesmos padrões; Hoje scroll 2532 px |
| Verificação extra de foco/teclado | 1440×900 | — | — | — | 1 passo em `body` a cada ciclo de Tab no diálogo (6/30); foco retorna ao botão após Esc; `document.title` fixo “Orbe” |

Arquivos de evidência visual inspecionados (temporários em `/tmp/opencode/qa-orbe15/`, **não versionar**): `desktop-hoje.png`, `desktop-hoje-recolhido.png`, `mobile-hoje.png`, `mobile-tasks.png`, `desktop-login.png`, `mobile-login.png`, `desktop-captura-revisar.png`, `mobile-captura-revisar.png`, `mobile-captura-escrever.png`, `mobile-hoje-erro.png`, `mobile-tasks-vazio.png`, `desktop-tasks-erro.png`.

## 8. Decisões, suposições e pontos em aberto

### Confirmado (PRD / DS 2.0 / issue #15)

- Identidade DS 2.0 preservada (Carbon/Graphite, Porcelain/Silver, Glacier, Inter 400/700, 44 px, foco visível, texto+ícone além da cor, reduced motion).
- Correção de frontend sem mudar regra de produto/API/schema; Hoje/Captura/Tasks/Focus devem continuar passando integralmente.
- Shell precisa de rail recolhido/expandido no desktop e cabeçalho compacto no mobile; Captura global permanece no shell; #9 Estudos vem depois.

### Propostas da Vitrine (implementáveis neste PR, sujeitas a ajuste do líder/Obra)

- Cabeçalho mobile em 2 linhas (identidade + Capturar + Sair ícone; nav; chip só ativo) com altura alvo ≤120 px sem foco / ≤180 px com foco.
- No rail recolhido: chip compacto só quando há foco ativo; badge de pendências sobre o ícone de Capturar; Sair só ícone; tooltips via `title`/tooltip acessível.
- Títulos de rota `Hoje · Orbe`, `Tasks · Orbe`, `Entrar · Orbe`, `Página não encontrada · Orbe`; foco no `<h1>` após navegação SPA (exceto carga inicial) + anúncio em região viva.
- Tabela de variantes de botão (§4.3.2) e mapeamento de ações destrutivas; `BotaoLink`/`Botao` polimórfico.
- Indicadores do Hoje em linhas compactas no mobile (mantendo os mesmos valores/legendas e a ordem).
- Diálogo de Captura com largura mobile de 374 px (margem 8 px) via `max-width` explícito — se a preferência for margem 16 px, usar `calc(100vw - 32px)` e ajustar o aceite.
- Rótulos e agrupamentos de erro de Login por campo; anúncios de sucesso em Tasks.

### Pontos em aberto (não bloqueiam #15; decisão do líder/Maestro ou DS)

1. **Tokens DS 2.1:** criar alias semântico `--orbe-success` e escala `--orbe-icon-sm/md` no DS 2.0/`tokens.css` (proposta com justificativa em §4.1.3) ou manter constantes locais do componente `Icone`? Sem aprovação, Obra usa constantes locais e `--orbe-action` para sucesso, sem hex novo.
2. **Margem mobile do diálogo:** 8 px (374 px de largura) vs 16 px (358 px) — escolher na revisão visual com Prova; o importante é eliminar o `max-width` UA surpreendente.
3. **Foco no heading vs `main` + anúncio:** proposta é focar `<h1>` (mais direto para leitor de tela); se a Prova preferir manter foco no link ativo com anúncio em live region, validar critério com o padrão WAI-ARIA do time. Em qualquer caso, título deve mudar e o anúncio/foco deve existir.
4. **Toast de Desfazer do Hoje:** manter posição fixa com alcance por teclado melhorado ou mover para o fluxo da agenda? A proposta é manter visual de toast, mas garantir foco/anúncio e alcance rápido (DOM próximo à agenda ou atalho); validar com Prova.
5. **`interactive-widget=resizes-content` no viewport:** suporte varia por navegador Android/iOS; testar em aparelho real na homologação; o `100dvh` já cobre parte do caso.
6. **`/estudos` antes de #9:** decidir se a rota inexistente deve mostrar 404 tratado (proposto) ou redirecionar para Hoje; 404 tratado é menos surpreendente e não antecipa #9.
7. **Modelagem/estudos:** nada em #15 altera a decisão pendente de #9 (item próprio `study` × tarefa compartilhada); o shell deve apenas suportar a 3ª aba quando #9 chegar.

---

## 9. Ordem sugerida de implementação (Orbe · Obra)

1. **P0 — shell recolhido:** corrigir marca/rail/chip/badge/Sair/tooltips + testes de overflow/foco (menor risco, maior impacto do feedback).
2. **P1 — shell mobile + rotas:** novo cabeçalho mobile, chip ativo, rota/títulos/foco e 404 tratado; validar com Playwright em 390×844/1440×900 e teclado.
3. **P1 — componentes/estados/tokens:** `Botao`/`BotaoLink`/variantes, cartões/itens, ícones/raios, `EstadoCarregando`/`BlocoErro`/`EstadoVazio`, ajuste de Hoje/Tasks/Captura/Login; remover CSS duplicado/órfão e `color-scheme`.
4. **P1/P2 — captura e acabamento:** margem/rodapé mobile, descarte de item, wrap de Tab, toast de Desfazer, ajuda/copy, validar 390×500.
5. **Verificação:** `make check` + `make gate-pr` via `heavy-run`; testes novos; revisão independente + verify da Orbe · Prova com `taste-impeccable` e axe default; depois sim atualizar a stack local (8090/5173), issue/Project/passagem e liberar a UI de #9.


## 10. Implementação e evidências (Orbe · Obra — 30/12/2026)

- **Escopo:** UI-only; nenhuma alteração de backend, API, schema, regra de produto/domínio ou dependência nova.
- **Worktree/branch:** `/home/jnta/Documents/Code/worktrees/orbe-polimento-frontend`, `fix/polimento-frontend`, criada de `origin/main` em `50fd580`.
- **Commits de código/testes:**
  - `dab3c64` (`fix(frontend): corrige shell, navegação, estados, componentes e mobile do polimento`)
  - `01adadc` (`test(frontend): cobre shell, navegação, estados, login e captura no polimento`)
  - este documento/README entram em commit de docs seguinte, sem reescrever os commits anteriores.

### 10.1 O que foi implementado (P0/P1/P2)

| Frente | Implementação |
| --- | --- |
| **P0 — shell recolhido** | `.orbe-brand__name` (classe real do JSX) ocultado no rail; aside com padding lateral `--orbe-space-8` (55 px úteis), `overflow-x: hidden`; topo em coluna com marca 44×44 e toggle 44×44 (ícone gira 180° e `aria-expanded`/`aria-label`/`aria-controls`); Capturar 44×44 com badge numérico visual (2 pendentes/Rascunho) e nome acessível completo; nav 44×44 com peso 700 vs 400, barra e `aria-current`; chip de foco ativo compacto (ícone + tempo tabular, alvo ≥44, título/tooltip e texto acessível preservado), vazio omitido no rail; Sair 44×44 só ícone com nome acessível; foco preservado no toggle e preferência persistida em `orbe.nav.recolhida`. E2E valida `scrollWidth <= clientWidth`, toggle/capturar dentro do rail, chip/tempo e badge visíveis, reload e axe. |
| **P1 — mobile** | Estrutura dedicada `.shell__mobile` (aside desktop oculta ≤760px, sem desmontar estado): linha 1 identidade (marca + usuário em caption com ellipsis/title), Capturar com rótulo visível (sem `kbd` em toque/≤760), Sair 44×44; linha 2 abas 44 px com `aria-current`/peso/barra; chip ativo opcional em linha 3 (vazio não renderiza caixa). Em <360px (320px) o usuário fica apenas `sr-only`/no `aria-label` do Sair, mantendo “Capturar” e zero overflow. Alturas medidas no e2e: ≤120 px sem foco e ≤180 px com foco; ordem DOM = leitura visual; 320px sem overflow. |
| **P1 — navegação/rotas** | Títulos por página via `useTituloPagina`/`tituloDocumento` (`Hoje · Orbe`, `Tasks · Orbe`, `Entrar · Orbe`, `Página não encontrada · Orbe`); em mudança de rota SPA (clique, teclado, back/forward) foco no `<h1>` (tabIndex -1) + anúncio em `RegiaoViva`, sem roubar foco no carregamento inicial; skip link primeiro Tab (e2e); link ativo com `aria-current`, peso 700 vs 400, barra/underline; `notFoundComponent` com `<h1>Página não encontrada</h1>`, texto e `BotaoLink` “Ir para Hoje” (inclui `/estudos` até #9). |
| **P1 — estados compartilhados** | Novos `EstadoCarregando` (status + esqueleto `aria-hidden`), `BlocoErro` (mensagem em `role=alert` com ícone 20 px + retry fora da região viva), `RegiaoViva` (status/live/atomic) e `Alerta` centralizando `IconeAlerta` 16 px (removido ícone manual da Captura). `EstadoVazio` mantém “Sem registro” em região de status apenas no bloco de texto, com ação fora. Hoje não exibe mais esqueleto de data no erro inicial; Tasks troca `<div>` cru por `BlocoErro`/`EstadoCarregando` e ganha região viva própria com anúncio de criação/conclusão/início/pausa/retomada/encerramento (foco volta ao título da tarefa após criar); Captura/Guarda/Login usam os mesmos componentes (Login só com erros, sem região de sucesso). |
| **P1 — validação Login** | Validação campo a campo (`Informe o usuário.` / `Informe a senha.`), resumo em `Alerta`/`role=alert`, `aria-invalid` somente no campo com erro, `aria-describedby="erro-login"` no campo inválido (ambos em erro de servidor), foco no primeiro inválido, limpeza do erro de campo ao digitar; mostrar/ocultar senha preservado (44 px, `aria-pressed`, `aria-controls`) via `BotaoIcone`. |
| **P1 — tokens/componentes** | Sem hex/rgb novo e sem tokens DS 2.1: ícones 16/20 via `Icone tamanho="sm|md"` (marca 28/40); raios 8/16 (`--orbe-button`/`--orbe-dialog`), `.kbd` com raio de botão; `.orbe-card` nível 1 e nova `.orbe-item` nível 2 reutilizados por indicadores/login/tarefas/histórico/agenda/itens de captura; `.shell__captura` sem override de cor (usa `Botao` primário); sucesso com `--orbe-action` (sem usar acento de Finanças); eyebrow único (12/16, 700, 0.08em, uppercase); `color-scheme: dark`; `data-orbe="global"`/densidades explícitas (Tasks `operational`, Hoje/Login `contemplative`, Captura `operational`). |
| **P1 — botões/ações** | `Botao` polimórfico com `ref` e variantes `primario/secundario/perigo/texto`, `BotaoLink` para links com aparência de botão e `BotaoIcone` com rótulo obrigatório; estados hover/active/focus/disabled sem `opacity` global; links de Hoje convertidos para `BotaoLink`; “Descartar item” agora `perigo`; “Descartar captura/tudo” e “Encerrar foco” `perigo`; “Remover compromisso” (com Desfazer) segue `secundario`; `Iniciar foco` na lista de tarefas é `secundario` (primário só no cartão Foco/Próxima tarefa). `aria-label` do iniciar/concluir inclui o texto visível (corrige axe `label-content-name-mismatch`). |
| **P1/P2 — Captura mobile e acabamento** | Diálogo com `max-width` explícito e grade de linhas (cabeçalho/corpo rolável/rodapé); mobile com margem 8 px (374 px em 390), `max-height: calc(100dvh - 16px)`, rodapé compacto com primário full width e hint/descartar organizados (medido ≤132 px no e2e), descarte de item `perigo`, ícone de alerta único; handler de wrap de Tab mantém ciclo fechado no diálogo. `interactive-widget=resizes-content` no viewport; `theme-color` documentado; toast de Desfazer movido para o DOM logo após o título da agenda (próximo Tab) mantendo visual fixo, foco vai para o título da agenda e, se o toast sumir enquanto o foco estiver nele, o foco retorna ao título; `/estudos` 404 tratado; copy “Sem foco em andamento”; indicadores do Hoje em linhas compactas no mobile; `role=status` do vazio fora da ação; marca com `aria-label`/`title` coerentes. |

### 10.2 Testes e evidências

- **Vitest (10 arquivos, 36 testes):** novos `tests/shell.test.tsx` (recolher/expandir, `aria-expanded`, `aria-controls`, persistência e atalho `C` fora/dentro de campo), `tests/login-validacao.test.tsx` (vazio e só um campo inválido, foco, `aria-invalid`/`aria-describedby`, limpeza ao editar), `tests/navegacao.test.ts` (títulos `Página · Orbe`) e `tests/componentes.test.tsx` ampliado (Alerta com ícone 16, EstadoCarregando, BlocoErro com ícone 20 e retry, EstadoVazio sem ação dentro do status). Testes existentes de Login/Tasks/Hoje/Captura preservados e verdes.
- **E2E Playwright + axe default (14 execuções = 7 cenários × 1440×900 e 390×844):** os 5 cenários anteriores (Tasks/Focus, Hoje sem/com evidência, Captura) seguem verdes; Captura ganhou verificações de geometria do diálogo (680 desktop / 374 mobile), wrap de Tab, rodapé compacto/primário full width no mobile, rail recolhido com foco ativo + badge + axe/overflow, header mobile ≤120/≤180 px e `kbd` oculto. Novos cenários: (1) validação de Login, títulos/foco/ativo/back, `/estudos` 404 com link, shell recolhido persistente/rail sem overflow/thresholds de peso, shell mobile compacto/ordem/alvos/320px/axe/overflow; (2) erro inicial de Hoje sem esqueleto de data, estados de erro/carregando de Tasks com `BlocoErro`/retry, criação de tarefa com anúncio em região viva e foco no campo. Axe default sem filtro de tags **0 violações** em todos os pontos verificados (incluindo rail com foco/pendência, shell mobile/320px e Tasks com sucesso).
- **Checks reais (30/12/2026, `heavy-run` v2, `--resource worktree:/home/jnta/Documents/Code/worktrees/orbe-polimento-frontend`):**

| Check | Resultado | Tempo |
| --- | --- | --- |
| `make check` (heavy; backend Gradle up-to-date + frontend completo) | PASS — 99 testes rápidos backend + 36 Vitest em 10 arquivos | 16,45 s |
| `make clean && make gate-pr` (heavy) | PASS — check + 20 integração Testcontainers + bootJar/build Vite + e2e 14/14 (~66 s; axe default) | 141,35 s |
| `make gate-pr` (heavy, aquecido) | PASS — check + build + e2e 14/14 (~66 s; axe default) | 91,03 s |
| `make mutation` (heavy; PIT `tasks.domain`, threshold 85%) | PASS — 143 mutantes, 131 mortos (**92%**), 174/174 linhas | 18,96 s |

### 10.3 Decisões fechadas na implementação (§8) e limitações

- **Tokens DS 2.1:** não foram adicionados `--orbe-success`/`--orbe-icon-*`; a escala 16/20 vive em `Icone` (`sm`/`md`) e sucesso usa `--orbe-action`, sem cores novas. Atualização do DS fica para rodada própria.
- **Margem do diálogo mobile:** adotados 8 px (`width/max-width: calc(100vw - 16px)` = 374 px em 390), verificado no e2e; 320 px também sem overflow.
- **Foco na navegação:** `<h1>` recebe foco + anúncio em região viva após navegação SPA (clique/teclado/back-forward), sem foco no load inicial; skip link continua primeiro Tab (e2e).
- **Toast de Desfazer:** mantido visual fixo, mas movido para o DOM dentro da agenda logo após o título (próximo Tab), com foco no título da agenda e proteção caso o toast suma com foco nele. Pausa do timeout em hover/focus não foi implementada (8 s mantidos); registrado como acabamento opcional.
- **`interactive-widget=resizes-content`:** adicionado ao meta viewport; não validado em aparelho físico/teclado virtual real.
- **`/estudos`:** 404 tratado com `h1` e link “Ir para Hoje”; não antecipa #9 nem altera a decisão de modelagem de Estudos.
- **Limitações de verificação:** e2e em Chromium emulado 1440×900/390×844 (e 320 px no cenário de shell), sem Safari/Firefox, aparelho físico, teclado virtual real ou leitor de tela manual; axe automatizado cobre o critério de acessibilidade mas não substitui leitura assistiva humana. Atualização da stack local 8090/5173 e novo ciclo de revisão/verify da Orbe · Prova ficam para depois do push.
