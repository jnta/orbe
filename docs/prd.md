# Orbe — PRD básico
Versão 0.1 · 29 de dezembro de 2026 · Escopo proposto para o MVP
Referência de produto e interface — Orbe Design System 2.0

## 1. Visão
O Orbe é um sistema pessoal de gestão da rotina que reúne finanças, saúde e estudos. Sua promessa é tornar o invisível visível. A IA ajuda a registrar acontecimentos e destaca mudanças que o usuário pode conferir nos dados de origem.

O público inicial é uma pessoa que concilia trabalho, projetos, estudos e cuidados pessoais. Hoje ela precisa consultar vários aplicativos, repetir registros e reconstruir o contexto para decidir o que fazer.

A primeira versão deve ajudá-la a responder três perguntas.
- O que merece minha atenção hoje?
- Quanto ainda tenho disponível depois dos compromissos financeiros?
- Quanto do que planejei para a minha rotina consegui realizar?

## 2. Jornada principal
Ao abrir Hoje, o usuário consulta a agenda, vê uma mudança relevante e escolhe uma tarefa. Inicia uma sessão de foco, abre o material na plataforma externa e volta ao Orbe para registrar o tempo. Durante o dia, registra água ou uma despesa em poucos toques. Na revisão semanal, compara o que planejou com o que realizou e abre os registros por trás de cada descoberta.

## 3. Escopo funcional proposto

| Área | Entrega inicial | Critério de aceite |
| --- | --- | --- |
| Hoje | Agenda, próxima tarefa, indicadores e uma descoberta contextual quando houver evidência. | A descoberta abre os registros e o período da comparação. Sem histórico suficiente, a tela prioriza o próximo compromisso. |
| Captura | Entrada global por texto e formulários rápidos. A IA separa uma frase em registros editáveis. | Uma captura com despesa, treino e tarefa gera três itens. Uma possível duplicata financeira fica pendente sem bloquear os demais. |
| Tasks e Focus | Tarefas compartilhadas, fila do dia, Pomodoro, pausa e histórico de sessões. | Trocar de módulo mantém o relógio ativo. Pausas são descontadas. Encerrar uma sessão preserva a tarefa até o usuário concluí-la. |
| Finanças | Contas, lançamentos manuais, importação de extrato, categorias, faturas, vencimentos, saldo projetado e autonomia da reserva. | Reimportar o mesmo extrato não duplica registros. Transferências próprias ficam fora do resultado. A compra e o pagamento da fatura não contam duas vezes como despesa. |
| Saúde | Linha do tempo diária com água, peso, sono, caminhada e treino. | O usuário registra e desfaz um copo de água. Uma noite que cruza a meia-noite aparece uma vez, no dia em que ele acordou. |
| Estudos | Mesa de estudos com fila, duração estimada, material externo, sessões realizadas e próxima revisão. | Abrir uma referência mantém o foco em andamento. Duas sessões de 20 minutos contam como 40 minutos estudados, sem presumir domínio do assunto. |

### Regras de cálculo
- Saldo após vencimentos é o saldo disponível menos as obrigações abertas até a data escolhida, antes de novas entradas.
- Autonomia é a reserva líquida disponível dividida pelo custo essencial mensal. Sem custo positivo informado, solicitar a base. Uma simulação nunca altera os lançamentos.
- Tempo de foco soma os intervalos efetivamente trabalhados. Tempo reservado na agenda e tempo realizado permanecem separados.
- Dados ausentes aparecem como “Sem registro”. Zero é um valor observado.

## 4. Experiência e responsabilidade da IA
Cada área adota a estrutura adequada à tarefa. Hoje oferece uma leitura breve. Finanças usa um painel analítico com rolagem. Saúde organiza eventos, medições e sessões ao longo do dia. Estudos concentra a atenção na tarefa atual. A navegação lateral, os controles e os estados seguem o Design System 2.0.

A autonomia é configurável por domínio. Registros internos inequívocos, reversíveis e de baixo risco podem ser automáticos. Conflitos exigem revisão. Ações externas exigem autorização explícita. O usuário pode conferir a origem e corrigir interpretações. Cálculos usam regras reproduzíveis. A IA descreve associações sem afirmar causalidade.

## 5. Requisitos de qualidade
- Priorizar uso individual em desktop e celular, em português brasileiro.
- Permitir acesso autenticado, exportação e recuperação por backup. Validar a restauração com dados de teste.
- Mostrar origem e última atualização das integrações. Permitir revogar o acesso e controlar o envio de dados a modelos externos.
- Preservar registro manual e consulta ao histórico quando a IA estiver indisponível.
- Oferecer navegação por teclado, foco visível e identificação de estados por texto ou ícone além da cor.

## 6. Como validar o MVP
Proposta de piloto pessoal de quatro semanas. Acompanhar os indicadores localmente.

| Indicador | Meta inicial para validação |
| --- | --- |
| Uso recorrente | Usar o Orbe em pelo menos quatro dias por semana durante três das quatro semanas. |
| Atrito de captura | Registrar água em até dois toques a partir de Saúde e iniciar foco em até dois toques com a tarefa selecionada. |
| Utilidade das descobertas | Identificar ao menos uma descoberta útil por semana e registrar qual decisão ela ajudou a tomar. |
| Integridade | Nenhuma duplicação no teste de reimportação e nenhuma perda de sessão ao trocar de módulo. |

## 7. Ordem de entrega sugerida
1. Rotina diária — Hoje, captura textual, Tasks, Focus e mesa de estudos. Validar primeiro o ciclo de planejar, executar e revisar.
2. Finanças — começar com extrato e conciliação. Validar o acesso pessoal ao Open Finance em paralelo, com Pluggy Passport como candidato.
3. Saúde e revisão semanal — registros rápidos, tendências e descobertas com evidências suficientes.

## 8. Limites e decisões pendentes
Ficam para versões posteriores a captura por voz e imagem, a integração com dispositivos, o planejamento patrimonial avançado e a personalização de painéis. Conteúdo, aulas e tutoria permanecem externos por decisão de produto. Diagnósticos médicos e movimentação bancária estão fora do escopo.

A stack e a arquitetura estão definidas no [ADR 0001](adr/0001-stack-arquitetura.md): servidor pessoal sob controle do usuário, backend Java 25 + Spring Boot 4.2.x em monólito modular com PostgreSQL/Flyway e frontend Vite 8 + React 19 + TypeScript strict em PWA com offline seletivo. Seguem em aberto a hospedagem/implantação, o provedor bancário, a política de backup criptografado, o grau exato de offline por módulo e a experiência completa de Tasks.
