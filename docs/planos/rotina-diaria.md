# Plano UX/UI — Rotina diária (Hoje real, Captura textual e Estudos)

- **Status:** plano/protótipo aprovados e mergeados (`35dc887`); Hoje real (#7) em [hoje-real.md](hoje-real.md) e Captura textual global (#8) em [captura-textual.md](captura-textual.md) entregues e em `main` (em homologação); Estudos (#9) implementado na branch `feat/estudos` seguindo a modelagem aprovada em 30/12/2026 e o polimento de frontend #15 — ver [estudos.md](estudos.md)
- **Data:** 29/12/2026
- **Base:** `origin/main` em `b271a1c` (branch `docs/rotina-diaria-ux`)
- **Issues cobertas:** [#7 Hoje real](https://github.com/jnta/orbe/issues/7), [#8 Captura textual global](https://github.com/jnta/orbe/issues/8), [#9 Estudos/mesa de estudos](https://github.com/jnta/orbe/issues/9)
- **Fontes de produto:** [PRD 0.1](../prd.md), [ADR 0001](../adr/0001-stack-arquitetura.md), [ADR 0002](../adr/0002-verificacao-gates.md), [Plano do walking skeleton](../planos/walking-skeleton-tasks-focus.md), [Design System 2.0](../design-system/README.md) (`tokens.css`, `Orbe-Design-System.html`, cap. 10)
- **Skill obrigatória aplicada:** `taste-impeccable` (modo Operate + experiência; direção do DS 2.0 preservada), com leitura de `impeccable`, `design-taste-frontend` e `emil-design-eng` nos pontos de craft/interação
- **Protótipo navegável:** [`docs/prototipos/rotina-diaria/index.html`](../prototipos/rotina-diaria/index.html) (dados fictícios, sem dependências da aplicação)

## 1. Objetivo e princípios

A Rotina diária responde à primeira pergunta do PRD — **“o que merece minha atenção hoje?”** — e fecha o ciclo planejar → executar → registrar → revisar sem tirar o usuário do contexto.

Princípios que guiam as três frentes:

1. **Hoje é uma leitura breve, não um painel.** Hierarquia fixa: data/leitura → prioridade do dia (descoberta com evidência ou próximo compromisso) → foco/próxima tarefa → indicadores → agenda. Nada compete com a ação principal.
2. **Evidência antes de destaque.** Descoberta contextual só aparece com histórico suficiente, período explícito, comparação e acesso aos registros de origem. Sem evidência, o próximo compromisso ocupa o lugar de destaque.
3. **Ausente ≠ zero.** Valor ``0`` observado aparece como `0`/`0 min` com legenda; dado ausente ou não informado aparece como **“Sem registro”**. O contrato precisa distinguir os dois (ver §7).
4. **Captura não grava sem confirmação.** O texto original é preservado e conferível; a frase vira itens editáveis; item pendente/duplicado não bloqueia os prontos; o foco em andamento continua correndo.
5. **Estudos concentra, não presume domínio.** A mesa mostra fila, estimativa, referência externa, sessões realizadas e próxima revisão. Somar 20 + 20 minutos = 40 minutos estudados; nunca exibir “dominado” a partir de horas.
6. **Instrumento, não enfeite.** Fundos carbon/graphite, texto porcelain/silver, ação Glacier, acento Lavender em Estudos, tipografia Inter 400/700, números tabulares, divisórias finas, movimento curto (120/180 ms) e sem efeito decorativo que concorra com o dado.
7. **Acessível por construção.** Teclado, foco visível, alvos ≥ 44 px, estado por texto + ícone além de cor, contraste mínimo do DS, redução de movimento respeitada.

## 2. Navegação e shell

O shell existente (`AppShell`) evolui sem quebrar o caminho atual:

```text
┌──────────────┬──────────────────────────────────────────┐
│ Orbe         │  Hoje / Estudos / Tasks                  │
│ [+ Capturar C]│  (conteúdo da rota)                     │
│ Hoje         │                                          │
│ Estudos      │                                          │
│ Tasks        │                                          │
│              │                                          │
│ [chip de foco]│                                         │
│ usuário/Sair │                                          │
└──────────────┴──────────────────────────────────────────┘
```

- **Rotas:** `/` (Hoje), `/estudos` (proposta de rota, issue #9), `/tasks` (já existente).
- **Navegação lateral:** rail de 72 px recolhido / 232 px expandido, mantendo a preferência atual (`orbe.nav.recolhida`). Abaixo de 760 px vira barra superior horizontal com os mesmos alvos ≥ 44 px e uma coluna de conteúdo na ordem briefing → prioridade → indicadores.
- **Captura global:** botão primário `+ Capturar` no topo da navegação, com dica visível do atalho `C`. Fica disponível em qualquer rota autenticada e não desmonta o shell nem o relógio.
- **Chip de foco persistente:** reaproveita o `IndicadorDeFoco` atual; mostra estado (texto + ícone), título, tempo tabular e leva à origem do foco (Tasks ou Estudos). Em Estudos/estudo, o chip usa o mesmo relógio global.
- **Foco em andamento:** trocar de rota, abrir a captura ou abrir referência externa não pausa nem encerra o relógio.

## 3. Hoje real (#7)

### 3.1 Objetivo

Ao abrir Hoje, o usuário entende o dia em poucos segundos: qual é a prioridade (próximo compromisso ou descoberta), qual tarefa merece atenção, quanto tempo já focou, quanto tem reservado na agenda, quantas tarefas concluiu e o que ainda tem na agenda.

### 3.2 Ordem de leitura e prioridade

**Desktop (1440×900, largura útil até 1040 px):**

1. **Cabeçalho:** data longa em português (`terça-feira, 29 de dezembro de 2026`), título `Hoje`, subtítulo breve.
2. **Faixa de prioridade:**
   - **Com evidência suficiente:** cartão `Orbe · Sinal` (descoberta contextual) em largura total no topo, com afirmação sem causalidade, período + comparação explícitos e botão `Abrir registros`. Abaixo, grade de 2 colunas: `Próximo compromisso` + `Foco em andamento` (ou `Próxima tarefa`).
   - **Sem histórico suficiente:** a descoberta **não** ocupa espaço; `Próximo compromisso` vira o cartão principal em destaque e a grade traz `Foco em andamento` e `Próxima tarefa`. Uma linha discreta explica por que não há descoberta (“Ainda não há histórico comparável suficiente para uma descoberta.”) sem soar como erro.
   - **Sem nada para hoje:** o cartão principal mostra `Sem registro` + “Nenhum compromisso para hoje.” + ação `Adicionar compromisso`.
3. **Indicadores:** três posições estáveis em grade de 3 colunas, sempre na mesma ordem:
   - `Tempo de foco hoje` (realizado);
   - `Tempo reservado na agenda` (compromissos com início e fim);
   - `Tarefas concluídas hoje`.
4. **Conteúdo do dia:** grade de 2 colunas com `Agenda de hoje` (lista + formulário de adicionar) e `Próxima tarefa`.

**Mobile (390×844):** coluna única na ordem briefing → prioridade → indicadores → agenda → próxima tarefa. Nada de rolagem horizontal; valores quebram linha e botões ocupam a largura quando necessário.

### 3.3 Componentes e comportamento

**Descoberta contextual (`Orbe · Sinal`)**

- Usa o ícone `sinal.svg` (arco) + rótulo textual `Orbe · Sinal`; nunca só cor.
- Anatomia: título com o fato observado; texto curto sem afirmar causa; linha de período e comparação (`22–28 dez vs. 15–21 dez`); ação `Abrir registros` (`aria-expanded`).
- Ao abrir, revela no próprio cartão (ou painel inline) a tabela/lista de registros de origem do período, com data e valor, total do período e da comparação, e a nota “Os dados mostram associação; não indicam causa.”
- **Critério de evidência mínima proposto (validar na implementação):** exibir descoberta somente quando houver, para o mesmo indicador e recorte, pelo menos **4 dias com registro em cada uma das duas semanas comparadas** (semana atual e anterior) e uma diferença arredondada diferente de zero. Sem isso, `descoberta = null` e a tela prioriza o próximo compromisso. A regra exata fica registrada no plano técnico/back-end.
- Estados: carregando (espaço reservado), sem evidência (ausente), erro (mantém última leitura com data/hora, se houver).

**Próximo compromisso**

- Compromisso com `início` mais próximo da hora atual (incluindo o que está em andamento, com rótulo `Em andamento`; caso contrário `Próximo`). Fim opcional: sem fim, mostra apenas o início e não inventa duração.
- Mostra horário em destaque tabular, título, rótulo de estado por texto + ícone; se houver fim, intervalo `14:00–15:30`.
- Sem compromissos futuros: `Sem registro` + “Nenhum compromisso restante hoje.” + ação `Adicionar compromisso` (leva o foco ao título do formulário).

**Foco em andamento**

- Cartão dedicado mostra estado (`Em foco`/`Pausada`, texto + ícone), título da tarefa/item, cronômetro tabular e ação `Abrir Tasks`/`Abrir Estudos`.
- Sem foco ativo: estado `Sem registro` (“Nenhuma sessão ativa ou pausada”) com ação discreta para escolher tarefa em Tasks; o chip lateral indica `Sem foco em andamento`. Quando há foco, `Próxima tarefa` não permite iniciar outra sessão sem antes encerrar/continuar a atual (regra do DS 2.0, cap. 09).

**Próxima tarefa**

- Mostra a tarefa aberta priorizada e ação `Abrir em Tasks`; se não houver sessão de foco ativa, oferece `Iniciar foco` (mantém o relógio global). Se houver foco em outra tarefa, explica e deixa apenas `Abrir Tasks`.
- Regra de priorização proposta para o plano técnico: primeiro tarefa aberta na ordem de criação (as tarefas atuais não têm prazo/prioridade); documentar no backend e substituir quando o recorte de Tasks evoluir. **Ponto aberto** para o Maestro/plano técnico.
- Sem tarefa aberta: `Sem registro` + “Nenhuma tarefa aberta.” + ação `Capturar tarefa` (abre a captura) ou `Abrir Tasks`.

**Indicadores**

- Cada indicador exibe valor, unidade, período (`Hoje`) e uma referência/legenda curta. Valor usa numerais tabulares; unidade e rótulo por texto.
- `0 min`/`0` é valor observado e recebe legenda (“Nenhuma sessão hoje”, “Nenhum compromisso com duração”, “Nenhuma tarefa concluída hoje”).
- `Sem registro` aparece quando o dado não existe/não foi informado, com razão curta; nunca é trocado por zero.
- `Tempo reservado` soma apenas compromissos do dia com início **e** fim; se houver compromisso sem fim, mostra a observação “N compromisso(s) sem duração não entram no total”. Reservado e realizado têm rótulos separados e nunca são somados.

**Agenda de hoje**

- Lista ordenada por início, com horário, título e ações. Compromissos passados continuam visíveis no dia (sem inventar status de conclusão).
- **Adicionar compromisso:** formulário inline com `Título` (obrigatório, até 120 caracteres), `Início` (obrigatório, `HH:MM`) e `Fim` (opcional, `HH:MM`, se informado deve ser posterior ao início). Validação acessível: `aria-invalid`, `aria-describedby`, alerta com texto e foco no primeiro campo inválido.
- **Remover compromisso:** ação explícita por item (`Remover`, com rótulo acessível incluindo o título); remoção imediata com anúncio em região viva e ação `Desfazer` no aviso temporário (operação reversível e de baixo risco). Alternativa em aberto: confirmação antes de remover, caso o produto prefira.
- Estados: carregando, erro com tentar novamente, vazio `Sem registro`.

### 3.4 Estados transversais de Hoje

| Estado | Comportamento visual | Acessibilidade |
| --- | --- | --- |
| Carregando | Blocos esqueleto com altura reservada para cabeçalho, prioridade, indicadores e agenda; sem salto de layout | Texto `role="status"` “Carregando Hoje…”; blocos com `aria-hidden` |
| Erro total | Alerta no topo “Não foi possível atualizar Hoje.” + `Tentar novamente`; mantém a última leitura exibida com `Última leitura às HH:MM` | `role="alert"`, botão de retry focável, foco preservado |
| Erro parcial | Cartões que falharam mantêm altura e mostram erro próprio com retry; os demais continuam utilizáveis | Mensagem por cartão + ícone |
| Sem histórico para descoberta | Remove a faixa de descoberta; próximo compromisso em destaque | Texto explica o critério, sem tom de erro |
| Dia zerado | Indicadores `0` observados; agenda e próxima tarefa com `Sem registro`; prioridade `Sem registro` | Texto + ícone, sem depender de cor |
| Sem nada hoje | Estado vazio `Sem registro` com ação `Adicionar compromisso` | `role="status"` no vazio |

### 3.5 Matriz zero × ausente (proposta de semântica de apresentação)

| Dado | Contrato/valor | Exibição |
| --- | --- | --- |
| Tempo de foco hoje | `0` (nenhuma sessão no período) | `0 min` + “Nenhuma sessão registrada hoje” |
| Tarefas concluídas hoje | `0` | `0` + “Nenhuma tarefa concluída hoje” |
| Tempo reservado | `0` (agenda conhecida, sem compromissos com duração) | `0 min` + “Nenhum compromisso com duração hoje” |
| Tempo reservado | `null`/ausente (agenda indisponível ou dado não informado) | `Sem registro` + motivo curto |
| Próximo compromisso | inexistente | `Sem registro` + “Nenhum compromisso restante hoje” |
| Próxima tarefa | inexistente | `Sem registro` + “Nenhuma tarefa aberta” |
| Descoberta | ausente/evidência insuficiente | Cartão ausente; prioridade vai para o próximo compromisso |
| Lista de agenda | vazia | `Sem registro` |
| Fim de compromisso | não informado | “Fim não informado”; não entra no tempo reservado |

> Esses estados exigem que a API/contrato devolva `0` e `null` de forma distinguível (ou flags equivalentes). Isso é um requisito de apresentação para o plano técnico, não uma regra nova de cálculo.

## 4. Captura textual global (#8)

### 4.1 Objetivo

Registrar rapidamente uma frase em português, revisar a interpretação em itens editáveis e confirmar explicitamente o que será gravado. Nada vai para os domínios antes da confirmação; o texto original permanece preservado e conferível; itens ambíguos/duplicados ficam pendentes sem bloquear os demais.

### 4.2 Entrada e abertura

- Botão primário `+ Capturar` no shell (disponível em qualquer rota autenticada) e atalho global **`C`** (proposta: sem modificadores, apenas quando o foco não está em campo de texto/textarea/select/contenteditable e sem diálogo aberto). A dica do atalho fica visível no botão (`C` em `<kbd>`).
- Abre em `<dialog>` modal (camada superior, foco preso, fundo inerte):
  - ao abrir, foco vai para o campo de texto;
  - `Esc` fecha, preserva o rascunho e devolve o foco ao botão/origem;
  - o relógio de foco em andamento continua correndo;
  - no máximo uma captura aberta por vez.
- Escopo desta onda: **texto**. Voz, foto, arquivo e link ficam para versões posteriores (PRD §8), ainda que o botão possa evoluir para o “+” híbrido do DS.

### 4.3 Fluxo

```text
Abrir captura → Escrever frase → Interpretar
   → [carregando] → revisão de itens editáveis
       → editar título/tipo/campos
       → item pendente (duplicata/ambíguo/inválido) fica sinalizado
       → confirmar itens prontos (parcial permitido)
            → resultado anunciado; pendentes continuam no rascunho
       → descartar captura (com confirmação inline)
   → fechar: rascunho preservado; badge no botão mostra pendência/rascunho
```

**Etapas e estados:**

1. **Escrever:** textarea com rótulo visível, dica de exemplo e contador opcional; botão primário `Interpretar` (também `Ctrl/Cmd+Enter`). Texto vazio gera validação acessível (“Escreva uma frase para capturar.”). Exemplos de demonstração no protótipo são apenas atalhos de teste.
2. **Interpretando:** estado de carregamento no próprio diálogo (`role="status"`, “Interpretando texto…”) com ação de fechar preservando o texto; sem duplicar envio.
3. **Revisar:**
   - **Texto original** exibido em bloco somente leitura, sempre visível/conferível (e preservado mesmo após edições).
   - Lista de **itens editáveis**, cada um com: tipo (`Tarefa`/`Estudo`), título (obrigatório, até 200 caracteres), campos de Estudo quando aplicável (duração estimada em minutos, referência externa URL), trecho original que originou o item, status e ações.
   - **Status por texto + ícone:**
     - `Pronto para confirmar` (ícone check): item inequívoco e válido; entra no botão de confirmação.
     - `Pendente · possível duplicata` (ícone alerta): comparação com tarefas/estudos existentes; explica qual registro semelhante existe; ações `Manter como novo` ou `Descartar item`.
     - `Pendente · revisar interpretação` (ícone alerta): frase ambígua; ação `Confirmar interpretação` ou editar campos, além de `Descartar item`.
     - `Inválido` (ícone alerta): título vazio/longo, duração inválida ou URL inválida; campo marcado com `aria-invalid` e mensagem; não entra na confirmação até corrigir.
   - **Itens pendentes não bloqueiam os prontos:** botão primário mostra a contagem confirmável (`Confirmar 2 itens prontos`), com dica “Itens pendentes continuam no rascunho”. Se não houver nenhum pronto, o botão fica desabilitado com explicação.
   - **Descartar captura:** pede confirmação inline (“Descartar captura e itens? Nada será gravado.”) com `Descartar tudo`/`Cancelar`; limpa rascunho, fecha e anuncia.
4. **Confirmado:** fecha a revisão, anuncia resultado (“2 itens criados: 1 tarefa e 1 estudo.”) e lista o que foi criado; se restarem pendentes, informa quantos ficaram no rascunho e oferece `Revisar pendentes` ou `Fechar`. O rascunho sem pendências é limpo ao fechar; com pendências, permanece e o botão do shell mostra badge (`1 pendente`).
5. **Rascunho salvo:** fechar no meio do fluxo preserva texto e itens; ao reabrir, mostra “Rascunho recuperado” e volta à etapa adequada. Persistência entre recarregamentos depende do backend/idempotência do rascunho (proposta registrada em §7).

### 4.4 Regras de interpretação e autonomia (dentro do PRD/ADR)

- Nenhuma gravação de domínio antes da confirmação explícita.
- Item duplicado/ambíguo é isolado para revisão; os demais podem ser confirmados.
- Confirmação do usuário só cria itens inequívocos, reversíveis e de baixo risco; duplicata não é gravada silenciosamente.
- O texto original fica vinculado à captura/rascunho e visível na revisão.
- O núcleo funciona sem IA: o protótipo ilustra a etapa de interpretação e seus estados; o adapter determinístico/porta `InterpretadorDeCaptura` é responsabilidade do plano técnico/backend.

### 4.5 Acessibilidade da captura

- `<dialog>` nativo com `aria-labelledby`/`aria-describedby`; foco inicial no campo de texto; foco preso dentro do diálogo; retorno de foco à origem ao fechar.
- `Esc` preserva rascunho; `Ctrl/Cmd+Enter` avança a etapa principal (interpretar/confirmar).
- Itens em lista semântica; cada campo com `<label>` visível; erros ligados por `aria-describedby` e anunciados em região viva; status nunca só por cor (ícone + texto).
- Alvos ≥ 44×44 px, inclusive botões de ícone (`Remover item`, fechar, ações de mover).
- Texto longo quebra linha (`overflow-wrap: anywhere`); no mobile o diálogo ocupa a largura disponível com rolagem interna e rodapé fixo.

## 5. Estudos / mesa de estudos (#9)

### 5.1 Objetivo

Concentrar a atenção na tarefa de estudo atual, mantendo a fila visível e registrando tempo real de dedicação sem presumir domínio. Conteúdo, aulas e tutoria permanecem externos; o Orbe referencia e registra a rotina.

### 5.2 Layout e hierarquia

Rota `/estudos`, na navegação como `Estudos`, com `data-orbe="learn"` (acento Lavender) e densidade `immersive` na área de estudo.

**Desktop (1440×900):**

1. **Cabeçalho:** eyebrow `Estudos · mesa de estudos`, título `Estudos`, subtítulo “Uma sessão de cada vez. O material fica na fonte externa.”
2. **Cartão de sessão (atenção principal):**
   - com sessão de estudo ativa: título do item, estado (`Em foco`/`Pausada` + ícone), cronômetro tabular, `Pausar`/`Retomar`, `Encerrar sessão`, link `Abrir referência` (se houver) e botão de demonstração do protótipo para avançar 20 min;
   - sem sessão: `Próxima sessão` com o primeiro item ativo da fila (título, estimativa, referência e ação `Iniciar sessão`); ou `Sem registro` se a fila estiver vazia;
   - se houver foco de tarefa em andamento: informa que o foco atual é de Tasks e que iniciar estudo pede encerrar/continuar o foco atual (diálogo acessível), sem perder o relógio.
3. **Grade principal:** coluna da `Fila de estudos` (itens ordenados) + coluna lateral com `Adicionar item` e `Resumo de estudo`.
   - **Fila:** cada item mostra posição, título, estado (`Na fila`, `Em foco`, `Concluído`), estimativa (`45 min` ou `Sem registro`), referência externa (link `Abrir referência` com aviso “abre em nova aba · mantém a sessão” ou `Sem registro`), tempo estudado com número de sessões, próxima revisão (data ou `Sem registro`), ações `Iniciar sessão`/`Ir para sessão`, mover para cima/baixo, remover e disclosure `Ver sessões`.
   - **Resumo:** total de tempo estudado (soma apenas sessões realizadas), total de sessões e nota “Tempo estudado mede dedicação, não domínio.”
   - **Adicionar item:** formulário com `Título` (obrigatório, ≤ 200), `Duração estimada (min)` (opcional, inteiro positivo), `Referência externa (URL)` (opcional, `http(s)`), `Próxima revisão` (opcional, data). Validação acessível.
4. **Sessões realizadas:** disclosure por item lista as sessões com data e duração (ex.: `27/12 · 20 min`, `28/12 · 20 min`); total `40 min em 2 sessões`. Duas sessões de 20 min aparecem como 40 min estudados, sem selo de domínio.

**Mobile (390×844):** coluna única: cabeçalho → sessão → fila (itens empilhados, ações em linha que quebra) → resumo → formulário (ou formulário recolhível após a fila). Botões de mover/remover mantêm 44 px; nada de overflow horizontal.

### 5.3 Fluxos e regras de interface

- **Iniciar sessão:** a partir do item na fila ou do cartão `Próxima sessão`. Se não há foco ativo, inicia imediatamente e o chip do shell passa a mostrar o estudo. Se há foco de Task ativo, abre diálogo `Já existe um foco em andamento` com `Continuar foco atual` e `Encerrar e iniciar estudo` (encerrar o foco anterior não conclui a tarefa). Se já há sessão de estudo de outro item, não permite duas sessões: orienta a encerrar a atual e oferece `Ir para a sessão`.
- **Abrir referência externa:** link `target="_blank" rel="noopener noreferrer"` com ícone de link externo e texto acessível informando nova aba. **Não pausa, não encerra e não perde o foco/relógio** ao sair e voltar; o relógio é reconstruído pelo tempo decorrido, não por contador em memória.
- **Encerrar sessão de estudo:** abre diálogo de revisão e **congela a leitura do tempo** no instante do clique (cancelar restaura o relógio).
  - Mostra título e tempo trabalhado (pausas já descontadas pelo domínio).
  - Perguntas **opcionais**: `A tarefa terminou?` (`Não informar` padrão / `Sim, marcar item como concluído` / `Não, continua na fila`), `Dificuldade` (`Não informar` / `Tranquila` / `Alguma dificuldade` / `Difícil`), `Próxima revisão` (data opcional; sugestão de +7 dias apenas como dica, nunca preenchida silenciosamente; em branco não altera).
  - `Encerrar a sessão não conclui o item automaticamente`: concluir só ocorre se o usuário escolher explicitamente “Sim”.
  - Ao salvar: registra a sessão (duração líquida), soma ao total do item, atualiza a próxima revisão se informada, limpa o foco e anuncia “Sessão de X min registrada em ‘…’.”.
  - Duração zero/abaixo de 1 min: alerta no diálogo para avançar o tempo/continuar estudando; no protótipo, botão `Somar 20 min (demo)` permite testar o fluxo sem esperar.
- **Reordenar fila:** botões `Mover para cima`/`Mover para baixo` com rótulo acessível incluindo o título do item; desabilitados nos extremos; anúncio da nova posição em região viva; foco permanece no botão correspondente.
- **Remover item:** se houver sessões registradas, confirmação inline (“Remover item e histórico de N sessões?”); se não houver, remoção com `Desfazer` no aviso. Itens concluídos continuam visíveis com selo `Concluído` e ação `Reabrir` (proposta), fora da fila ativa ou no fim dela.
- **Próxima revisão:** exibida como data em pt-BR; se o item não tiver data, `Sem registro`. Regra simples proposta: data definida manualmente na criação ou ao encerrar uma sessão; não há cálculo automático de domínio/intervalo adaptativo nesta onda. Revisão vencida pode ser sinalizada com texto + ícone (`Revisão atrasada`), sem bloquear a fila. **Ponto aberto** para validação da regra.
- **Zero × ausente em Estudos:** item sem sessões mostra `0 min estudados · nenhuma sessão` (zero observado); item sem estimativa, referência ou próxima revisão mostra `Sem registro` em cada campo. Total do resumo sem nenhuma sessão mostra `0 min` observado; fila sem itens mostra `Sem registro` + ação `Adicionar primeiro item`.

### 5.4 Estados de Estudos

| Estado | Exibição |
| --- | --- |
| Carregando | Esqueleto com altura reservada no cartão de sessão, fila e resumo + `role="status"` “Carregando Estudos…” |
| Erro | Alerta “Não foi possível atualizar Estudos.” + `Tentar novamente` + indicação de última leitura quando houver; não apaga a fila em cache |
| Fila vazia | `Sem registro` + “Sua fila de estudos está vazia.” + `Adicionar primeiro item` (foco no título do formulário) |
| Item sem sessões | `0 min estudados · nenhuma sessão` (zero observado) |
| Campos opcionais ausentes | `Sem registro` para estimativa, referência e próxima revisão |
| Sem foco em andamento | Cartão `Próxima sessão` com primeiro item ou vazio |
| Foco de Task ativo | Indica o foco atual e oferece diálogo ao iniciar estudo |

## 6. Acessibilidade (todas as frentes)

- **Teclado:** todas as ações são botões/links/controles nativos; ordem de tabulação segue a leitura visual; skip link “Pular para o conteúdo” mantido no shell; `Esc` fecha diálogos; `Ctrl/Cmd+Enter` avança etapas da captura; `Tab` preso em diálogo modal.
- **Foco visível:** `:focus-visible` com contorno `2px solid var(--orbe-focus)` e offset 2px em todos os elementos interativos, inclusive nav, itens da fila, ações de captura e links externos.
- **Alvos:** mínimo `var(--orbe-target)` (44×44 px) em botões, ícones, nav, filtros, mover/remover, fechar diálogo, ações de toast.
- **Estado além da cor:** todo selo/estado tem texto + ícone (ex.: `Em foco` com ícone play, `Pausada` com pausa, `Pendente` com triângulo de alerta, `Pronto` com check, `Concluído` com check, `Sem registro` textual). Mensagens de erro têm texto compreensível e ícone; nunca só borda vermelha.
- **Semântica:** um `h1` por tela; `section`/`article` com títulos; listas reais (`ul/li`); formulários com `<label>` visível, `aria-invalid` e `aria-describedby`; regiões vivas (`role="status"`/`alert`) para carregamento, validação, confirmação, remoção com desfazer e mudança de foco/posição.
- **Diálogos:** `<dialog>` nativo com `aria-labelledby`; foco inicial no campo de captura; retorno de foco à origem ao fechar; fundo inerte.
- **Contraste:** apenas tokens do DS 2.0 (pares documentados no guia: Porcelain/Carbon 17.57:1, Silver/Graphite 7.91:1, Glacier/Graphite 11.89:1, Control/Graphite 4.93:1, Warning/Graphite 11.28:1, Error/Graphite 8.47:1). Não usar cor como único indicador nem texto sobre cor de baixo contraste.
- **Movimento:** transições de 120/180 ms apenas em cor/borda/abertura; `prefers-reduced-motion: reduce` zera `--orbe-feedback`/`--orbe-panel` e remove animações; nenhum carrossel/pulso essencial.
- **Zoom e texto:** suporta zoom 200% e aumento de fonte sem overflow horizontal; `overflow-wrap: anywhere` em títulos longos; nenhum conteúdo dependente de hover.
- **Conteúdo extremo:** títulos longos, fila com muitos itens, texto de captura longo e compromissos sem fim tratados com quebra de linha e listas roláveis pela página.

## 7. Uso explícito do Design System 2.0 e tokens

Sem criar tokens novos; consumir apenas `--orbe-*` de [tokens.css](../design-system/tokens.css):

| Uso | Tokens / regras |
| --- | --- |
| Superfícies | `--orbe-canvas` (fundo), `--orbe-surface` (cartões), `--orbe-divider` (bordas), `--orbe-border`/`--orbe-control` (contornos interativos) |
| Texto | `--orbe-text` (principal), `--orbe-secondary` (apoio), `--orbe-action`/`--orbe-focus` (ação e foco), `--orbe-onAction` (texto sobre Glacier) |
| Semântica | `--orbe-attention` (pendência/aviso), `--orbe-danger` (erro/destrutivo), `--orbe-insight`/`--orbe-glacier` (descoberta) |
| Domínios | `data-orbe="global"` em Hoje/Captura/Tasks (Glacier); `data-orbe="learn"` em Estudos (Lavender); `--orbe-accent` para destaque local |
| Densidade | `data-density="operational"` no shell; `contemplative` na leitura de Hoje; `immersive` na mesa de Estudos (conforme README do DS) |
| Tipografia | Inter 400/700 (OFL), `--orbe-title` 32/40, `--orbe-body` 16/24, `--orbe-label` 14/20, `--orbe-caption` 12/16; numerais tabulares em tempos/valores |
| Espaçamento | `--orbe-space-4/8/12/16/24/32/48/64`; `--orbe-gutter`; raio `--orbe-button` 8 px e `--orbe-dialog` 16 px |
| Layout | `--orbe-rail` 72, `--orbe-expanded` 232, `--orbe-target` 44 |
| Movimento | `--orbe-feedback` 120 ms, `--orbe-panel` 180 ms, reduzidos por `prefers-reduced-motion` |
| Marca | `brand/simbolo-claro.svg` no shell e `brand/sinal.svg` (arco) na descoberta; nunca recolorir a marca |

Contrato de apresentação sugerido ao plano técnico/backend (sem fixar schema aqui): `null`/ausência distinguível de `0`; `descoberta` com período, comparação, texto e registros de origem; `evidenciaSuficiente`/motivo quando ausente; agenda com `fim` opcional; captura com `textoOriginal`, itens e chave de idempotência; estudo com estimativa/referência/próxima revisão opcionais e sessões realizadas.

## 8. Responsividade — 390×844 e 1440×900

| Região | 1440×900 | 390×844 |
| --- | --- | --- |
| Shell | Sidebar 232 px (ou rail 72 px) fixa; conteúdo centralizado até 1040 px; chip de foco na lateral | Cabeçalho horizontal compacto; navegação em linha; captura acessível no topo; chip de foco logo abaixo; conteúdo em uma coluna; padding 16 px |
| Hoje | Faixa de prioridade em 2 colunas; indicadores em 3 colunas; agenda + próxima tarefa em 2 colunas | Ordem vertical briefing → prioridade → foco → indicadores (empilhados) → agenda → próxima tarefa; botões largos quando couber |
| Captura | Diálogo centralizado ~680 px, rodapé fixo, itens em cartões com campos em grade | Diálogo quase full-width (margem 8–16 px), altura máxima da viewport, rolagem interna, campos empilhados |
| Estudos | Sessão em destaque; grade fila + lateral (resumo/adicionar); ações do item em linha | Coluna única: sessão → fila → resumo → formulário; ações dos itens quebram em linha sem overflow; disclosure de sessões ocupa largura |
| Alvos | ≥ 44 px | ≥ 44 px; espaçamento entre ações ≥ 8 px |

Critério de verificação: em ambas as larguras, `document.documentElement.scrollWidth <= innerWidth`, nenhum texto cortado, nenhum controle inacessível por overflow, foco visível em todos os controles e ordem de tabulação coerente.

## 9. Decisões, suposições e pontos em aberto

### Confirmado (PRD, ADRs, DS 2.0 e issues)

- Hoje tem agenda/compromissos, próximo compromisso, próxima tarefa, indicadores (foco do dia, tempo reservado, tarefas concluídas) e descoberta contextual só com evidência; descoberta abre registros e período; sem histórico, prioriza próximo compromisso.
- Reservado ≠ realizado; “Sem registro” ≠ zero; zero observado aparece como 0.
- Captura é entrada global autenticada, recebe texto em português, gera itens editáveis, preserva o texto original, nada é gravado sem confirmação, item duplicado/ambíguo fica pendente sem bloquear os demais, núcleo funciona sem IA.
- Estudos: fila, duração estimada, material externo, sessões realizadas e próxima revisão; abrir referência externa mantém o foco; duas sessões de 20 min = 40 min estudados; não presumir domínio; conteúdo/aulas/tutoria são externos.
- DS 2.0: tokens `--orbe-*`, Inter 400/700, Carbon/Graphite/Glacier, Lavender em Estudos, acessibilidade (teclado, foco visível, alvos ≥ 44 px, estado por texto/ícone além da cor), `prefers-reduced-motion`.
- Fora desta onda: captura por voz/imagem, offline amplo/outbox, Pomodoro configurável, Finanças/Saúde completos, personalização de painéis.

### Propostas de UX (sujeitas a revisão)

- Atalho global de captura `C` (fora de campos de texto) + botão `+ Capturar`; `Ctrl/Cmd+Enter` avança etapa.
- Rascunho de captura preservado ao fechar (inclusive itens pendentes), com badge no botão; descarte com confirmação inline.
- Remoção de compromisso imediata com `Desfazer`; remoção de item de estudo com sessões pede confirmação inline.
- Critério mínimo de evidência da descoberta: ≥ 4 dias com registro em cada uma das duas semanas comparadas e diferença diferente de zero.
- Próxima tarefa = tarefa aberta mais antiga (ordem de criação) enquanto não houver prazo/prioridade; validar com o plano técnico/backend.
- Próxima revisão definida manualmente (criação ou fim de sessão), com dica de +7 dias; sem algoritmo adaptativo nesta onda.
- Rota `/estudos` e rótulo `Estudos` na navegação; tabela de sessões em disclosure por item; resumo com nota “não indica domínio”.
- Perguntas opcionais no fim da sessão de estudo (concluiu? dificuldade? próxima revisão?), com `Não informar` como padrão e conclusão só por escolha explícita.
- Estados de erro preservam última leitura com data/hora quando disponível; carregamento com altura reservada.

### Decisões do líder (registradas em 30/12/2026)

- **#7 Hoje real (fechadas para o plano técnico):**
  - Evidência mínima da descoberta = **≥ 4 dias com registro em cada uma das duas semanas comparadas e diferença ≠ 0**.
  - Próxima tarefa = **tarefa aberta mais antiga** (ordem de criação).
  - Remoção de compromisso = **imediata com `Desfazer`**.
  - Contrato de indicadores: **`0` observado vs `null`/ausente distinguíveis**.
  - Tempo reservado soma **somente compromissos com início e fim**, com aviso dos compromissos sem duração.
- **#8 Captura e #9 Estudos (assunções do plano técnico, exceto o ponto de modelagem de Estudos):** podem ser fechadas pelo líder no plano técnico — atalho `C` e `Ctrl/Cmd+Enter`; rascunho/pendências com idempotência e retenção definidas no plano de #8; `Desfazer` após confirmar captura não é assumido nesta onda se os domínios não tiverem exclusão/estorno; próxima revisão manual na criação/fim de sessão com dica de +7 dias; perguntas opcionais no fim da sessão e conclusão só por escolha explícita; remoção de item sem sessões imediata com `Desfazer` e com sessões por confirmação inline.
- **Único ponto escalado ao Maestro/Jonata antes do #9 (não bloqueia #7):** modelagem de Estudos — **item próprio do módulo `study` versus tarefa compartilhada de Tasks**. A issue #9 descreve item próprio; o DS 2.0 cap. 08/09 menciona tarefas compartilhadas filtradas por Estudos. Afeta tabelas/API (`/api/v1/estudos` vs tarefas compartilhadas), o item “Estudo” criado pela Captura (#8) e, principalmente, quem é dono da regra de foco/intervalos (`tasks` deve seguir dono do tempo, sem duplicação); provável ADR.

### Pontos em aberto — status após as decisões do líder

1. **Critério de evidência mínima:** **decidido** — ≥ 4 dias com registro em cada uma das duas semanas comparadas e diferença ≠ 0; registrar na regra de descoberta/backend.
2. **Regra de “próxima tarefa”:** **decidido** — tarefa aberta mais antiga; documentar no plano técnico de #7.
3. **Modelagem de Estudos (`study` próprio vs tarefa compartilhada):** **decidido em 30/12/2026** — `study` é dono do item/sessões/revisão e referencia a tarefa compartilhada de `tasks` por `tarefaId` pela API pública, reutilizando foco/intervalos; implementação e contrato em [estudos.md](estudos.md).
4. **Próxima revisão:** **assunção do plano técnico de #9, implementada** — data manual na criação/fim de sessão com dica de +7 dias; sem algoritmo adaptativo nem presunção de domínio; campo em branco não altera a revisão.
5. **Persistência de rascunho de captura:** **assunção do plano técnico de #8** — backend vs cliente e retenção definidas com idempotência explícita; não bloqueia #7.
6. **Remoção de compromisso:** **decidido** — imediata com `Desfazer` (ação reversível de baixo risco).
7. **Tempo reservado com compromisso sem fim:** **decidido** — excluir do total com aviso; contrato distingue `null`/ausente de `0`.
8. **Contrato de `0` × `Sem registro`:** **decidido** — a API deve devolver valores distinguíveis (`0` observado, `null`/ausente para dado inexistente); a UI já demonstra os dois estados no protótipo.
9. **“Desfazer” após confirmar captura:** **assunção do plano técnico de #8** — não assumir nesta onda se os domínios não tiverem exclusão/estorno; registrar a decisão no plano.

## 10. Critérios de aceite visuais/UX verificáveis

### #7 Hoje real

- [ ] Ao abrir `/`, em 1440×900 e 390×844, são visíveis data, compromissos do dia, próximo compromisso, próxima tarefa, indicadores e foco em andamento (ou estado explícito `Sem registro` / chip `Sem foco em andamento`).
- [ ] Tempo reservado na agenda e tempo realizado aparecem em indicadores separados e rotulados; nenhum cálculo os soma.
- [ ] Sem evidência suficiente de descoberta, o cartão `Orbe · Sinal` não aparece e `Próximo compromisso` é a prioridade visual; a linha explica a ausência.
- [ ] Com evidência suficiente, a descoberta aparece com período e comparação explícitos, sem afirmar causalidade; `Abrir registros` (teclado e clique) expande os registros de origem com `aria-expanded` e a nota de associação.
- [ ] `0 min`/`0` aparece com legenda quando observado; `Sem registro` aparece quando ausente/vazio; os dois nunca se confundem na mesma situação.
- [ ] Criar compromisso valida título/início/fim com erros acessíveis (`aria-invalid`, mensagem, foco no primeiro inválido) e persiste na lista; remover permite desfazer ou confirma, com anúncio em região viva.
- [ ] Estados carregando (altura reservada, sem salto), erro (alerta + última leitura + tentar novamente) e vazio (`Sem registro` + ação) são alcançáveis e legíveis.
- [ ] Em 390×844 e 1440×900 não há overflow horizontal; alvos ≥ 44 px; foco visível em todos os controles; axe sem violações sérias/críticas (meta do gate).

### #8 Captura textual global

- [ ] `+ Capturar` e o atalho `C` abrem a captura em qualquer rota autenticada, sem pausar/encerrar foco em andamento (chip e cronômetro continuam).
- [ ] Ao abrir, o foco vai para o campo de texto; `Tab` fica preso no diálogo; `Esc` fecha preservando rascunho e devolve o foco ao botão de origem.
- [ ] Enviar frase válida mostra estado de interpretação, depois itens editáveis; texto original permanece visível/conferível em todas as etapas de revisão.
- [ ] É possível editar tipo, título e campos de Estudo (duração/referência); validações acessíveis impedem confirmar item inválido.
- [ ] Uma frase com tarefa + estudo + duplicata gera três itens; a duplicata fica `Pendente · possível duplicata` com ações explícitas e não bloqueia a confirmação dos outros dois.
- [ ] Confirmar cria apenas os itens prontos, anuncia o resultado e mantém pendentes no rascunho com badge no botão; descartar pede confirmação e limpa o rascunho sem gravar nada.
- [ ] Erro de interpretação mantém o texto, mostra mensagem acessível e permite tentar novamente; estado vazio/carregando cobertos.
- [ ] Em 390×844 e 1440×900 o diálogo não causa overflow, mantém ações ≥ 44 px e campos empilhados no mobile.

### #9 Estudos / mesa de estudos

- [ ] `/estudos` acessível na navegação com acento Lavender (`data-orbe="learn"`) e alvo ≥ 44 px; layout em coluna única em 390×844 e grade sessão + fila/lateral em 1440×900, sem overflow.
- [ ] É possível criar item com título, estimativa e referência externa (com validação acessível), reordenar com botões acessíveis (anúncio da posição e foco preservado) e remover com confirmação/desfazer.
- [ ] A fila mostra estimativa, referência externa, tempo estudado com número de sessões e próxima revisão; campos ausentes exibem `Sem registro` e `0 min · nenhuma sessão` é distinguível de ausência de dado.
- [ ] Duas sessões de 20 min no mesmo item somam 40 min estudados (prova no protótipo com 20 + 20 e no histórico/disclosure de sessões), sem qualquer rótulo de domínio do assunto.
- [ ] Abrir a referência externa em nova aba (ou simular) não pausa/encerra o foco; o chip e o cronômetro continuam ao voltar; trocar de rota mantém o relógio.
- [ ] Encerrar sessão congela o tempo, oferece perguntas opcionais, não conclui o item por padrão e atualiza a próxima revisão somente quando informada; cancelar restaura o relógio.
- [ ] Fila vazia mostra `Sem registro` + `Adicionar primeiro item`; carregando e erro seguem o padrão do DS com retry e última leitura.
- [ ] Teclado, foco visível, alvos ≥ 44 px, estado por texto/ícone e axe sem violações sérias/críticas.

## 11. Protótipo navegável e como conferir

- Arquivo principal: [`docs/prototipos/rotina-diaria/index.html`](../prototipos/rotina-diaria/index.html) — abrir diretamente no navegador (ou servir `docs/` com um servidor estático).
- Arquivos: `index.html`, `estilos.css`, `app.js`, `README.md`; tokens importados de `docs/design-system/tokens.css` e fontes/marca de `docs/design-system/`.
- Dados 100% fictícios, sem chamadas de rede, sem dependências da aplicação. A barra `Protótipo` permite alternar cenários (`Com dados`, `Sem histórico suficiente`, `Indicadores indisponíveis`, `Vazio / zero`, `Carregando`, `Erro`) em Hoje e Estudos; `Indicadores indisponíveis` demonstra foco e tempo reservado `null`/`Sem registro` ao lado de tarefas concluídas observadas; no cenário `Erro` a interpretação da captura falha para demonstrar recuperação.
- Fluxos demonstráveis:
  1. **Hoje:** abrir registros da descoberta; adicionar/remover compromisso (validação e desfazer); próxima tarefa; cenários sem histórico e dia zerado.
  2. **Captura:** botão/atalho `C`; interpretar exemplo com estudo + tarefa + duplicata; editar item; manter como novo/descartar pendente; confirmar prontos; revisar pendência no rascunho; descartar com confirmação; erro de interpretação.
  3. **Estudos:** iniciar/pausar/retomar/encerrar sessão (com `Somar 20 min (demo)`), abrir referência externa, ver sessões (20 + 20 = 40 min), criar/reordenar/remover item, definir próxima revisão, concluir explicitamente ou não, alternar cenários.
- Limitações assumidas do protótipo: parser determinístico simplificado; dados em memória (recarregar reinicia); sem backend/auth/IPC; `Somar 20 min (demo)` é apenas controle de demonstração, não regra de produto.

## 12. Próximos passos para implementação (Orbe · Obra)

1. **#7 Hoje real pode iniciar** com as assunções registradas pelo líder (§9): evidência ≥ 4 dias em cada uma das duas semanas comparadas e diferença ≠ 0; próxima tarefa = aberta mais antiga; remoção de compromisso imediata com `Desfazer`; contrato `0` observado × `null`/`Sem registro` distinguível; tempo reservado soma só compromissos com início e fim, com aviso dos sem duração. Não depende de escalação.
2. **#8 Captura e #9 Estudos (exceto o ponto de modelagem de Estudos)** seguem como assunções do plano técnico pelo líder: porta `InterpretadorDeCaptura`, rascunho/idempotência e retenção no plano de #8; `Desfazer` pós-confirmar condicionado à existência de exclusão/estorno; próxima revisão manual (+ dica +7 dias) e perguntas opcionais no plano de #9.
3. **Antes do plano técnico de #9:** escalar ao Maestro/Jonata apenas a modelagem de Estudos — item próprio do módulo `study` vs tarefa compartilhada de Tasks (API/schema e dono da regra de foco; provável ADR), sem bloquear #7 nem o plano de #8.
4. Implementar **#7 Hoje real** (rota `/`, estados e acessibilidade) mantendo o shell e o chip de foco atuais; em seguida **#8 Captura** e **#9 Estudos** depois da decisão de modelagem, reutilizando os mesmos componentes/estados definidos aqui.
5. Cobrir os critérios da §10 com Vitest/Playwright + axe (390×844 e 1440×900) e revisão visual independente da Orbe · Prova.
