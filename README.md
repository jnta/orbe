# Orbe

O Orbe é um sistema pessoal de gestão da rotina que reúne finanças, saúde e estudos, com a promessa de tornar o invisível visível: a IA ajuda a registrar acontecimentos e destaca mudanças que podem ser conferidas nos dados de origem.

Projeto pessoal de `jnta`, em português brasileiro, para uso individual em desktop e celular.

## Estado atual

**Reset documental do Orbe 2.0 (v0.1).** A documentação descreve a nova direção de produto, arquitetura e verificação; o código de aplicação ainda não foi implementado.

O repositório ainda contém o scaffold Flutter da ideia antiga (Orbe v1 / Orbit, local-only). Ele está congelado: não representa a arquitetura alvo, não deve receber evolução e será removido no primeiro recorte de implementação. Os documentos antigos foram movidos para [docs/legacy-orbit/](docs/legacy-orbit/README.md).

## Direção em uma página

- **Produto:** sistema pessoal com Hoje, Captura, Tasks/Focus, Finanças, Saúde e Estudos. A IA propõe e explica; o usuário confere na origem.
- **Backend:** Java 25 LTS + Spring Boot 4.2.x, monólito modular por domínio, domínio em Java puro, ports/adapters, PostgreSQL + Flyway, Spring Modulith/ArchUnit nas fronteiras. IA e integrações (ex.: Pluggy Passport) atrás de portas.
- **Frontend:** Vite 8 + React 19 + TypeScript strict + TanStack Router/Query, PWA com offline seletivo; Design System 2.0 em CSS variables; cliente gerado do OpenAPI.
- **Verificação:** estático primeiro, domínio rápido com JUnit 5/AssertJ + jqwik, integração enxuta com Testcontainers/PostgreSQL, mutação (PIT) nos módulos críticos e Playwright + axe apenas nos fluxos críticos.
- **Primeiro recorte:** walking skeleton de Tasks/Focus — criar tarefa, iniciar/pausar/encerrar foco e persistir a sessão.

## Documentação

| Documento | Conteúdo |
| --- | --- |
| [PRD 0.1](docs/prd.md) | Visão, jornada, escopo funcional, regras de cálculo, qualidade e pilotos |
| [ADR 0001 — Stack e arquitetura](docs/adr/0001-stack-arquitetura.md) | Monorepo, módulos, persistência, auth, sync offline seletivo, IA/Pluggy por portas |
| [ADR 0002 — Verificação e gates](docs/adr/0002-verificacao-gates.md) | Ferramentas, camadas de teste, orçamento de tempo e gates |
| [Plano do walking skeleton Tasks/Focus](docs/planos/walking-skeleton-tasks-focus.md) | Escopo, critérios de aceite e passos do primeiro recorte |
| [Design System 2.0](docs/design-system/README.md) | Tokens, marca, Inter + OFL e HTML de referência |
| [Legacy Orbit](docs/legacy-orbit/README.md) | Documentos antigos supersedidos |

## Estrutura alvo do monorepo

```text
orbe/
  backend/        # Java 25 + Spring Boot 4.2.x (monólito modular)
  frontend/       # Vite 8 + React 19 + TypeScript strict (PWA)
  docs/           # PRD, ADRs, planos e Design System 2.0
```

O layout detalhado de pastas, módulos e regras de dependência está no [ADR 0001](docs/adr/0001-stack-arquitetura.md).

## O que ainda está em aberto

- Provedor bancário definitivo (Pluggy Passport é candidato) e validação de acesso pessoal ao Open Finance.
- Hospedagem do servidor pessoal e topologia de implantação.
- Grau exato de offline por módulo e política de conflitos fina.
- Experiência completa de Tasks (Pomodoro configurável, fila do dia) e personalização de painéis.

Decisões novas ou mudanças de direção devem ser registradas em ADR em `docs/adr/`.
