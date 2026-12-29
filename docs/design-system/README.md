# Orbe · Design System 2.0

Referência visual e de tokens do Orbe 2.0. O guia completo está em [Orbe-Design-System.html](Orbe-Design-System.html), que pode ser aberto diretamente no navegador (recarregar restaura os exemplos locais). Este diretório é a cópia versionada do kit aprovado para a v0.1.

## Conteúdo

| Arquivo | Uso |
| --- | --- |
| `tokens.css` | Implementação dos tokens em CSS variables; importar uma vez na aplicação |
| `tokens.json` | Fonte estruturada de cores, aliases, modos, escalas (px e ms) e densidades |
| `Orbe-Design-System.html` | Guia visual, regras de domínio e demonstrações locais |
| `brand/` | SVGs da marca: assinatura, símbolo, compacto e sinal |
| `fonts/` | Inter 400 e 700 (TTF) com licença [OFL.txt](fonts/OFL.txt) |

## Como integrar

- Importe `tokens.css` uma vez no app e consuma apenas as variáveis `--orbe-*`.
- Aplique `data-orbe="finance"`, `"health"`, `"learn"` ou `"global"` no contêiner do módulo; `var(--orbe-accent)` assume o destaque local e `var(--orbe-water)` é reservado para água.
- Preserve `--orbe-focus` no foco de teclado e garanta alvo mínimo de 44px (`--orbe-target`).
- Aplique `data-density="analytical"`, `"operational"`, `"immersive"` ou `"contemplative"` por região; `--orbe-gap` e `--orbe-value` definem espaçamento e tamanho de destaque.
- Componentes sem contexto devem definir fallback para os tokens de papel (`canvas`, `surface`, `text`, `secondary`, `action`, `focus`, `onAction`, `border`, `attention`, `danger`).

## Identidade e marca

- Em `brand/`, `claro` é a arte para fundos escuros e `escuro` para fundos claros.
- `orbe-*.svg` é a assinatura completa; `simbolo-*.svg` é o emblema A2; `compacto-*.svg` serve a testes de redução; `sinal.svg` marca uma descoberta.
- O lettering T1a está em curvas. Inter 400/700 é a fonte de interface, sob OFL (incluir o `OFL.txt` em qualquer distribuição).
- Direção visual: fundos escuros neutros (carbon/graphite), texto porcelain/silver, ação em glacier e acentos por domínio.

## Escopo e status

O kit é uma referência de design, sem integrações reais. Dimensões e densidades são propostas para validação com o produto; o capítulo 10 do HTML diferencia decisões, hipóteses e escolhas em aberto. A stack e a arquitetura estão definidas no [ADR 0001](../adr/0001-stack-arquitetura.md) (incluindo a fonte Inter 400/700); a experiência específica de Tasks, o grau de personalização dos painéis e as políticas finas de sincronização offline seguem em discussão no produto.

Todo trabalho de UI/UX/frontend — design (Orbe · Vitrine), implementação (Orbe · Obra) e review/QA visual (Orbe · Prova) — deve carregar e usar a skill **`taste-impeccable`** antes de propor, implementar ou validar tela, além de seguir este Design System 2.0 (tokens `--orbe-*`) e a acessibilidade.
