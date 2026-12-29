# ADR 0001 — Stack e arquitetura do Orbe 2.0

- **Status:** aceito (direção confirmada por Jonata em 29/12/2026)
- **Data:** 29/12/2026
- **Substitui:** a direção Flutter local-only/offline-first do Orbe v1 (ver `docs/legacy-orbit/`)

## Contexto

O Orbe 2.0 é um sistema pessoal de gestão da rotina (Hoje/Agenda, Captura, Tasks/Focus, Finanças, Saúde, Estudos) para uso individual em desktop e celular, em português brasileiro. O produto precisa de acesso autenticado, exportação/restauração, integrações externas (IA e, em Finanças, Open Finance), dados confiáveis para cálculos e capacidade de evoluir por domínios sem virar um monólito acoplado. O servidor pessoal é a base; o cliente web é uma PWA com offline seletivo.

Este ADR fixa a stack, o layout do monorepo e as fronteiras arquiteturais. Escolhas de verificação e gates estão no [ADR 0002](0002-verificacao-gates.md).

## Decisão

### 1. Monorepo backend/frontend

```text
orbe/
  backend/                     # aplicação Java 25 + Spring Boot 4.2.x
    settings.gradle.kts
    build.gradle.kts
    gradle/libs.versions.toml  # versões centralizadas
    src/main/java/dev/jnta/orbe/
      OrbeApplication.java
      shared/                  # kernel técnico mínimo, sem regra de domínio
      identity/                # Identidade/Portabilidade (auth, sessão, export/restore)
      today/                   # Hoje/Agenda
      capture/                 # Captura (texto e formulários rápidos)
      tasks/                   # Tasks/Focus
      finance/                 # Finanças
      health/                  # Saúde
      study/                   # Estudos
      assistant/               # IA/Assistente (portas + adapters)
    src/main/resources/
      application.yml
      db/migration/            # Flyway versionado
    src/test/java/...
  frontend/                    # Vite 8 + React 19 + TypeScript strict
    src/
      app/                     # shell, rotas, providers
      modules/                 # today, capture, tasks, finance, health, study
      design-system/           # componentes e tokens do DS 2.0
      api/                     # cliente gerado do OpenAPI
    e2e/                       # Playwright + axe (fluxos críticos)
    tests/                     # Vitest (unitários/componentes)
  docs/                        # PRD, ADRs, planos, Design System 2.0, legacy
```

Cada módulo de backend é um pacote de primeiro nível sob `dev.jnta.orbe` e é verificado como módulo Spring Modulith. O frontend organiza código por domínio; regras de cálculo de domínio ficam no backend e não são duplicadas no cliente (o cliente formata e exibe o que a API devolve).

### 2. Backend: Java 25 LTS + Spring Boot 4.2.x, monólito modular

- **Um processo implantável.** A aplicação é um único Spring Boot com um só PostgreSQL. Não há microserviços, broker nem chamadas de rede internas no MVP.
- **Domínio em Java puro.** Entidades, agregados, value objects e serviços de domínio usam records/classes selados e sem anotações de Spring, JPA, Jackson ou HTTP. Datas, dinheiro e durações têm tipos explícitos (ex.: `Duration`, `Instant`, `LocalDate`, valor monetário exato em unidade mínima ou decimal, nunca `double`).
- **Ports/adapters (hexagonal) por módulo:**
  - `domain/` — modelo e regras puras; não depende de application nem de infraestrutura.
  - `application/` — casos de uso, transações e **portas** de entrada/saída (interfaces Java).
  - `adapter/in/` — controllers REST, listeners, schedulers; mapeiam contrato ⇄ casos de uso.
  - `adapter/out/` — persistência, clientes de integração, fila local/outbox; implementam as portas.
- **Fronteiras:** Spring Modulith valida que um módulo só acessa de outro o pacote público de aplicação (API de casos de uso/eventos) e que não há ciclos. ArchUnit complementa com regras de camada (domínio não importa Spring/JPA/adapters; controllers não usam repositórios diretamente). Eventos entre módulos usam `ApplicationEventPublisher` do Modulith/outbox local, nunca chamada direta a repositório alheio.
- **Módulos iniciais:** Hoje/Agenda (`today`), Captura (`capture`), Tasks/Focus (`tasks`), Finanças (`finance`), Saúde (`health`), Estudos (`study`), IA/Assistente (`assistant`) e Identidade/Portabilidade (`identity`). `shared` contém apenas kernel técnico (tempo, IDs, erros, outbox), sem regra de negócio.
- **Build:** Gradle Kotlin DSL com version catalog; toolchain Java 25. Formatação e checks estáticos conforme ADR 0002.

### 3. Persistência: PostgreSQL + Flyway

- PostgreSQL é o único banco do MVP. Cada módulo é dono de suas tabelas (prefixo do módulo ou schema dedicado); outro módulo nunca faz join nem lê tabelas alheias, apenas usa a API de aplicação/eventos.
- Migrações em `backend/src/main/resources/db/migration`, versionadas por timestamp/sequência e por módulo (`V202612290001__tasks_create_tasks.sql`). Migrações são imutáveis depois de aplicadas; correção é nova migração.
- Regras de integridade (FKs, unicidade, checks, versão otimista) ficam no banco, não só na validação de formulário. Adaptadores podem usar Spring JDBC/JPA, mas o domínio não conhece a persistência.
- Testes de migração e adaptadores sobem PostgreSQL real via Testcontainers; não se usa H2 como substituto.

### 4. Identidade e acesso

- Acesso autenticado obrigatório em todas as rotas de dados; registro público inexistente (uso pessoal, conta única provisionada/convite).
- `identity` é dono de usuário, credencial e sessão. A aplicação usa Spring Security com sessão de servidor em cookie `HttpOnly`, `Secure` e `SameSite` adequado (frontend e API na mesma origem em produção), CSRF ativo em mutações, hash de senha forte (Argon2id) e limite de tentativas. Segredos e chaves vêm de variável de ambiente/arquivo ignorado.
- Rotas de saúde e de login são públicas; o resto exige sessão. Passkey/OIDC e perfis multiusuário ficam para evolução, sem mudar o contrato de sessão da aplicação.
- **Portabilidade:** exportação completa e restauração por backup são casos de uso de `identity`, validados com dados de teste; exportação não inclui segredos de integrações.

### 5. Frontend: Vite 8 + React 19 + TypeScript strict + TanStack

- Vite 8 com React 19 e TypeScript `strict` (incluindo `noUncheckedIndexedAccess` e `exactOptionalPropertyTypes`). TanStack Router para rotas e TanStack Query para estado de servidor/cache; estado local de UI fica em componente/contexto pequeno.
- TanStack Start só entra se algum requisito real de SSR/server functions aparecer; o padrão é SPA/PWA.
- Design System 2.0 em CSS variables (`--orbe-*`), com `data-orbe`/`data-density` por contêiner; componentes acessíveis (teclado, foco visível, alvos ≥ 44px, estado por texto/ícone além da cor). Inter 400/700 empacotada com OFL.
- **Contrato de API:** OpenAPI gerado a partir do backend é a fonte; o cliente em `frontend/src/api/` é gerado desse contrato e não é editado à mão. Quebra de contrato exige decisão explícita e atualização do cliente na mesma mudança.
- Um shell comum mantém rotas montadas/estado de sessão ativa (ex.: foco em andamento) ao trocar de módulo; a navegação não pode perder o relógio.

### 6. Sincronização offline seletiva

- Offline é **seletivo por módulo e por ação**, não um segundo servidor local. No MVP ficam offline: leitura de dados recentes do dia (Hoje/Tasks) e escrita de registros rápidos enfileirados; Finanças e Saúde entram conforme evidência de uso.
- Implementação no cliente: Service Worker (cache de shell/assets) + persistência local em IndexedDB atrás de uma porta/adapter; fila de **outbox** de mutações com ID gerado no cliente (UUIDv7), chave de idempotência, timestamp e versão.
- Sincronização: endpoints de delta com cursor (`updated_at` + IDs) e envio idempotente do outbox; operações repetidas não duplicam registros. O servidor é a fonte de verdade; conflitos de edição usam versão otimista e, quando não há regra segura, o item fica marcado para revisão em vez de sobrescrever silenciosamente.
- Sessão de foco: o tempo ativo é armazenado com intervalos trabalhados + pausas descontadas; iniciar/pausar/encerrar é idempotente e sobrevive a reload e troca de módulo. Sincronização offline de foco é opcional no primeiro recorte, mas o modelo de dados já nasce compatível.
- Dados locais podem ser limpos pelo usuário; logout limpa cache sensível. Nada de telemetria ou analytics por padrão.

### 7. IA e integrações externas atrás de portas

- Regra fixa: regras de cálculo e escrita de domínio **nunca** dependem de IA ou provedor externo. Com IA/integração indisponível, o registro manual e o histórico continuam funcionando.
- IA (`assistant`): o domínio expõe portas de saída como `InterpretadorDeCaptura` e `GeradorDeInsight`. Adapters (ex.: provedor de modelo via HTTP) ficam em `adapter/out/` e são selecionados por configuração/feature flag. A IA devolve **propostas estruturadas** (ex.: captura → itens editáveis; insight → período, dados de origem e descrição sem afirmar causalidade); quem valida regras e grava é o caso de uso do domínio, com autonomia configurável por domínio (automático só para baixo risco, reversível e inequívoco; conflito vai para revisão; ação externa exige autorização explícita). O usuário pode conferir origem, corrigir interpretação e desligar envio de dados a modelos externos.
- Open Finance/Finanças: porta `ProvedorDeContaBancaria` (conexão, contas, extratos, revogação). Pluggy Passport é o candidato inicial, atrás de adapter próprio; a escolha definitiva é decisão pendente e não contamina o domínio. Importação de extrato é idempotente (reimportar não duplica), transferências entre contas próprias ficam fora do resultado e compra + pagamento de fatura não contam duas vezes.
- Integrações registram origem, última atualização, consentimento e revogação; credenciais só em variáveis de ambiente/segredo do servidor, nunca no banco em claro nem no repositório.
- Portas de integração são testadas com adapters falsos/in-memory; adapters reais têm teste de contrato enxuto e não bloqueiam a suíte de domínio.

## Consequências

- O primeiro recorte pode nascer com um único módulo (`tasks`) + `identity` mínimo, sem esperar todos os domínios, mas já com fronteiras, Flyway, contrato OpenAPI e tokens do DS.
- O monólito modular exige disciplina de eventos/API entre módulos; Spring Modulith e ArchUnit tornam a violação um erro de build.
- Sincronização offline seletivo adiciona complexidade de idempotência e conflitos; por isso é entregue por módulo, começando pequeno.
- Trocar provedor de IA ou banco é trocar adapter/configuração, não domínio.
- O código Flutter antigo não é compatível com esta arquitetura e será removido no walking skeleton.

## Decisões em aberto

- Hospedagem do servidor pessoal e implantação (container única + PostgreSQL gerenciado/local).
- Provedor bancário definitivo e aprovação de acesso ao Open Finance.
- Política de backup criptografado e recuperação (o login inicial é por senha local provisionada, conforme a seção 4).
- Escopo exato de cada módulo coberto por offline e regra fina de conflitos.
- Detalhamento completo de Tasks (Pomodoro configurável, fila do dia) e personalização de painéis.
