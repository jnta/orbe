# Orientação para agentes — Orbe

Estas instruções valem para todo o repositório. Leia antes de começar:

1. [README.md](README.md) — estado, estrutura alvo e links.
2. [docs/prd.md](docs/prd.md) — produto, regras de cálculo e critérios de aceite.
3. O ADR relevante em [docs/adr/](docs/adr/) e, para tarefas de Tasks/Focus, o [plano do walking skeleton](docs/planos/walking-skeleton-tasks-focus.md).
4. [docs/design-system/README.md](docs/design-system/README.md) antes de qualquer interface.

## Contexto do projeto

- O Orbe é um projeto pessoal de `jnta`. Não é parte da Koreto-Company e não deve ser transferido nem vinculado a ela.
- Idioma do produto, da documentação e das decisões: **português brasileiro**.
- A direção do Orbe 2.0 está nos ADRs `0001` (stack/arquitetura) e `0002` (verificação/gates). O código Flutter antigo (Orbe v1 / Orbit) está congelado e será removido; não o modernize sem pedido explícito.
- Preserve os diretórios locais de agentes (`.agents/`, `.claude/`, `.cursor/`, `.windsurf/`) e o histórico do git.

## Regras de trabalho

- Siga o ADR 0001: backend Java 25 + Spring Boot 4.2.x em monólito modular por domínio, domínio em Java puro, ports/adapters, PostgreSQL + Flyway, fronteiras verificadas por Spring Modulith/ArchUnit. Frontend Vite 8 + React 19 + TypeScript strict + TanStack Router/Query.
- IA, provedores bancários e demais integrações externas ficam sempre atrás de portas no domínio/aplicação; o núcleo funciona sem eles.
- **UI/UX/frontend:** todo trabalho de interface — design (Orbe · Vitrine), implementação (Orbe · Obra) e review/QA visual (Orbe · Prova) — deve carregar e usar a skill `taste-impeccable` antes de propor, implementar ou validar tela, além de seguir o Design System 2.0 (`docs/design-system/`) e a acessibilidade. Use os tokens e componentes do Design System 2.0 em CSS variables; toda tela deve ser acessível: navegação por teclado, foco visível, alvos ≥44px e estado identificado por texto ou ícone além da cor.
- Verificação faz parte da entrega (ADR 0002): estático primeiro, testes de domínio rápidos e determinísticos, jqwik nas regras de cálculo, integração enxuta com Testcontainers, PIT nos módulos críticos e Playwright + axe só nos fluxos críticos. Não escreva testes inúteis nem afrouxe checks.
- Registre decisões e suposições: distinguir decisão confirmada, proposta e escolha em aberto. Decisão arquitetural nova vira ADR.
- Nunca coloque credenciais, chaves ou dados pessoais reais em arquivo ou conversa. Use variáveis de ambiente e arquivos ignorados.
- "Pronto" significa conferido: diga o que foi testado e o que não deu para testar.

## Comandos

Walking skeleton Tasks/Focus implementado; comandos reais documentados no [README.md](README.md):

- `make check` — estático + domínio backend (Error Prone/NullAway, Spotless, ArchUnit/Modulith, JUnit/jqwik) e estático + Vitest frontend.
- `make integration` — Testcontainers PostgreSQL (migrações, adapters, casos de uso, auth/CSRF, OpenAPI).
- `make build` — `bootJar` + build de produção Vite.
- `make e2e` — Playwright + axe (1440×900 e 390×844) com backend real e PostgreSQL descartável via Docker.
- `make gate-pr` — `check` + `integration` + `e2e`.
- `make mutation` — PIT em `tasks.domain` (gate profundo, threshold 85%).
- `make openapi` — exporta `frontend/openapi/orbe-v1.json` e regenera `frontend/src/api/generated/` (não editar à mão).

Para mudanças só de documentação, verifique links relativos, nomes de arquivos e consistência com PRD/ADRs; não rode builds pesados.
