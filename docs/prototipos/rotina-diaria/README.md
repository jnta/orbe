# Protótipo — Rotina diária (Hoje, Captura e Estudos)

Protótipo estático navegável da proposta descrita em [`docs/planos/rotina-diaria.md`](../../planos/rotina-diaria.md).
Usa dados fictícios, tokens do Design System 2.0 (`../../design-system/tokens.css`), fonte Inter e marca do DS.
Não faz chamadas de rede nem depende da aplicação.

## Como abrir

Abra [`index.html`](index.html) diretamente no navegador, ou sirva a pasta `docs/` com um servidor estático
(ex.: `python3 -m http.server` a partir da raiz do repositório e acesse `/docs/prototipos/rotina-diaria/`).

## O que demonstrar

- **Barra do protótipo:** alterne o cenário entre `Com dados`, `Sem histórico suficiente`,
  `Indicadores indisponíveis` (foco e tempo reservado `null`/`Sem registro` ao lado de contagens observadas),
  `Vazio / zero`, `Carregando` e `Erro`. O cenário `Erro` também faz a interpretação da captura falhar para
  mostrar recuperação.
- **Hoje (`/`):** descoberta contextual com `Abrir registros` (período, comparação e tabela de origem);
  próximo compromisso; foco em andamento; indicadores (reservado × realizado, zero × Sem registro);
  criar/remover compromisso com validação acessível e `Desfazer`; próxima tarefa e estados vazios.
- **Captura textual (botão `Capturar` ou atalho `C`):** interpretar frase → revisar itens editáveis →
  editar tipo/título/duração/referência → manter ou descartar item pendente (duplicata/ambíguo) →
  confirmar somente itens prontos → revisar pendência preservada no rascunho → descartar com confirmação.
  O foco/relógio em andamento continua correndo. Exemplos de demonstração estão dentro do diálogo.
- **Estudos (`/estudos`):** fila ordenada, estimativa, referência externa em nova aba, sessões (20 + 20 = 40 min)
  em disclosure, próxima revisão, criar/reordenar/remover item, iniciar/pausar/retomar/encerrar sessão com
  revisão opcional (não conclui por padrão), conflito de foco com Tasks, estados carregando/erro/vazio.
  `Somar 20 min (demo)` é apenas um controle do protótipo para acelerar a demonstração do tempo.
- **Teclado:** `Tab`/`Shift+Tab`, `Enter`/`Espaço`, `Esc` fecha diálogos preservando o rascunho da captura;
  `Ctrl/Cmd+Enter` interpreta/confirma na captura; foco preso no diálogo nativo.

## Limitações

- Parser determinístico simplificado; não representa o adapter real nem IA.
- Estado apenas em memória: recarregar a página reinicia os dados fictícios.
- Sem autenticação, backend, persistência ou integração real; `Sair` apenas informa que está fora do recorte.
- Controles marcados com `(demo)` ou na barra do protótipo não fazem parte da interface do produto.
