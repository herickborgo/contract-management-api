# Contract Management API

**Versão:** 1.0  
**Tipo:** API REST  
**Arquitetura:** Monólito modular  
**Linguagem:** Java 25  
**Framework:** Spring Boot  
**Banco de dados:** PostgreSQL 16+

---

# 1. Objetivo do projeto

Desenvolver uma API REST para gerenciamento de operações financeiras envolvendo clientes, contratos, parcelas, pagamentos e renegociações.

O sistema deverá permitir que uma empresa gerencie contratos financeiros desde sua criação até sua quitação ou renegociação.

O projeto tem como objetivos técnicos demonstrar:

- Desenvolvimento de APIs REST com Java e Spring Boot.
- Modelagem e persistência de dados relacionais.
- Aplicação de regras de negócio complexas.
- Gerenciamento de transações.
- Controle de concorrência.
- Idempotência em operações críticas.
- Otimização de consultas PostgreSQL.
- Testes unitários e de integração.
- Segurança e controle de acesso.
- Observabilidade e documentação técnica.

# 2. Escopo funcional

O sistema será dividido nos seguintes módulos:

1. Customers: gerenciamento de clientes.
2. Contracts: gerenciamento de contratos.
3. Installments: gerenciamento de parcelas.
4. Payments: registro e estorno de pagamentos.
5. Renegotiations: renegociação de contratos.
6. Audit: auditoria das operações.
7. Security: autenticação e autorização.

## 2.1. Fora do escopo da primeira versão

- Integração com bancos e instituições financeiras.
- Integração com gateways de pagamento.
- Emissão de boletos.
- Cálculo de juros compostos.
- Integração com sistemas externos.
- Interface gráfica.
- Processamento distribuído com microsserviços.
- Multi-tenant.

Esses recursos poderão ser adicionados posteriormente.

# 3. Regras gerais

- Todos os identificadores das entidades principais serão UUID.
- Valores monetários serão representados por NUMERIC(19,2).
- Datas de vencimento serão armazenadas como DATE.
- Datas de eventos e auditoria serão armazenadas como TIMESTAMPTZ.
- O banco PostgreSQL será a fonte oficial dos dados.
- Operações financeiras deverão ser transacionais.
- Exclusões físicas de registros financeiros não serão permitidas.
- Toda operação relevante deverá possuir registro de auditoria.
- A API deverá possuir paginação e ordenação nas consultas de listagem.
- Os endpoints deverão utilizar versionamento `/api/v1`.

# 4. Modelo de dados

## 4.1. CUSTOMER

Representa os clientes da empresa.

Campos:

| Campo | Tipo | Descrição |
|---|---|---|
| id | UUID | Identificador |
| name | VARCHAR(150) | Nome |
| document | VARCHAR(11) | CPF |
| email | VARCHAR(150) | E-mail |
| phone | VARCHAR(20) | Telefone |
| status | VARCHAR(20) | Situação |
| created_at | TIMESTAMPTZ | Criação |
| updated_at | TIMESTAMPTZ | Atualização |

Regras:
- CPF obrigatório e único.
- CPF deve possuir 11 dígitos.
- E-mail deve possuir formato válido.
- Cliente inativo não poderá contratar novos contratos.
- Clientes com contratos associados não poderão ser excluídos fisicamente.

Status:
- ACTIVE
- INACTIVE

## 4.2. CONTRACT

Representa um contrato financeiro.

| Campo | Tipo | Descrição |
|---|---|---|
| id | UUID | Identificador |
| customer_id | UUID | Cliente |
| parent_contract_id | UUID nullable | Contrato original, quando originado por renegociação |
| contract_number | VARCHAR(30) | Número do contrato |
| principal_amount | NUMERIC(19,2) | Valor principal |
| interest_rate | NUMERIC(9,6) | Taxa de juros |
| installment_count | INTEGER | Quantidade de parcelas |
| status | VARCHAR(30) | Situação |
| created_at | TIMESTAMPTZ | Criação |
| updated_at | TIMESTAMPTZ | Atualização |

Status:
- ACTIVE
- OVERDUE
- PAID
- RENEGOTIATED
- CANCELLED

Regras:
- Todo contrato pertence a um cliente.
- Um contrato pode originar outro contrato por renegociação.
- O contrato original deverá manter seu histórico.
- O número do contrato deve ser único.
- O valor principal deve ser maior que zero.
- A quantidade de parcelas deve ser maior que zero.
- Contratos quitados não poderão receber novos pagamentos.
- Contratos renegociados não poderão receber novos pagamentos.

## 4.3. INSTALLMENT

Representa as parcelas de um contrato.

| Campo | Tipo | Descrição |
|---|---|---|
| id | UUID | Identificador |
| contract_id | UUID | Contrato |
| installment_number | INTEGER | Número da parcela |
| amount | NUMERIC(19,2) | Valor original |
| due_date | DATE | Vencimento |
| status | VARCHAR(30) | Situação |
| created_at | TIMESTAMPTZ | Criação |
| updated_at | TIMESTAMPTZ | Atualização |

Status:
- PENDING
- PARTIALLY_PAID
- PAID
- OVERDUE
- RENEGOTIATED
- CANCELLED

Regras:
- Uma parcela pertence a um único contrato.
- A combinação contract_id + installment_number deve ser única.
- O valor deverá ser maior que zero.
- Parcelas pagas não poderão receber novos pagamentos.
- Parcelas renegociadas não poderão receber novos pagamentos.
- Uma parcela vencida é aquela cuja data de vencimento é anterior à data atual e que ainda possui saldo em aberto.
- O status OVERDUE poderá ser atualizado por rotina ou calculado nas consultas.

## 4.4. PAYMENT

Representa os pagamentos realizados.

| Campo | Tipo | Descrição |
|---|---|---|
| id | UUID | Identificador |
| installment_id | UUID | Parcela |
| amount | NUMERIC(19,2) | Valor pago |
| payment_date | TIMESTAMPTZ | Data do pagamento |
| external_reference | VARCHAR(100) | Referência externa |
| status | VARCHAR(20) | Situação |
| created_at | TIMESTAMPTZ | Criação |

Status:
- CONFIRMED
- REVERSED

Regras:
- Todo pagamento pertence a uma parcela.
- O valor deve ser maior que zero.
- O total de pagamentos confirmados não poderá superar o valor da parcela.
- Pagamentos estornados não serão considerados no saldo pago.
- O estorno deverá preservar o registro original.
- Não será permitido excluir pagamentos fisicamente.

O modelo permitirá múltiplos pagamentos para uma mesma parcela, desde que a soma não ultrapasse o valor devido.

## 4.5. RENEGOTIATION

Representa a renegociação de um contrato.

| Campo | Tipo | Descrição |
|---|---|---|
| id | UUID | Identificador |
| original_contract_id | UUID | Contrato original |
| new_contract_id | UUID | Novo contrato |
| original_balance | NUMERIC(19,2) | Saldo anterior |
| new_contract_amount | NUMERIC(19,2) | Valor renegociado |
| status | VARCHAR(20) | Situação |
| created_at | TIMESTAMPTZ | Criação |

Status:
- CREATED
- CANCELLED

Regras:
- Uma renegociação deve possuir um contrato original e um novo contrato.
- Os dois contratos devem pertencer ao mesmo cliente.
- O contrato original deverá ser marcado como RENEGOTIATED.
- As parcelas em aberto do contrato original deverão ser marcadas como RENEGOTIATED.
- As parcelas já pagas deverão permanecer preservadas.
- O novo contrato deverá possuir as novas parcelas.
- A operação deverá ser executada em uma única transação.

## 4.6. AUDIT_LOG

Registra operações relevantes realizadas no sistema.

| Campo | Tipo | Descrição |
|---|---|---|
| id | UUID | Identificador |
| entity_type | VARCHAR(50) | Tipo da entidade |
| entity_id | UUID | Identificador da entidade |
| action | VARCHAR(50) | Operação |
| performed_by | UUID nullable | Usuário |
| details | JSONB | Informações adicionais |
| created_at | TIMESTAMPTZ | Data da operação |

Exemplos de ações:
- CUSTOMER_CREATED
- CONTRACT_CREATED
- PAYMENT_CONFIRMED
- PAYMENT_REVERSED
- CONTRACT_RENEGOTIATED

Os registros de auditoria não poderão ser alterados ou excluídos pela aplicação.

## 4.7. IDEMPOTENCY_KEY

Controla solicitações repetidas em operações críticas.

| Campo | Tipo | Descrição |
|---|---|---|
| id | UUID | Identificador |
| idempotency_key | VARCHAR(100) | Chave enviada pelo cliente |
| operation | VARCHAR(50) | Tipo de operação |
| request_hash | VARCHAR(64) | Hash do conteúdo da requisição |
| response_status | INTEGER | Status HTTP original |
| response_body | JSONB | Resposta original |
| created_at | TIMESTAMPTZ | Criação |

Regras:
- A chave deve ser única por operação ou por escopo definido.
- A mesma chave com o mesmo conteúdo deverá retornar o resultado original.
- A mesma chave com conteúdo diferente deverá retornar HTTP 409.
- A reserva e a conclusão da chave devem ser controladas transacionalmente.
- A retenção das chaves deverá ser documentada.

# 5. Relacionamentos

- CUSTOMER 1:N CONTRACT
- CONTRACT 1:N INSTALLMENT
- INSTALLMENT 1:N PAYMENT
- CONTRACT 1:N CONTRACT, através de parent_contract_id
- CONTRACT 1:0..1 RENEGOTIATION como contrato original
- CONTRACT 1:0..1 RENEGOTIATION como novo contrato
- Entidades de negócio 1:N AUDIT_LOG, através da referência polimórfica entity_type + entity_id.

# 6. Regras de negócio detalhadas

## 6.1. Criação de contrato

Entrada:
- Cliente.
- Valor principal.
- Quantidade de parcelas.
- Primeiro vencimento.
- Taxa de juros.

Processamento:
1. Validar existência do cliente.
2. Validar se o cliente está ativo.
3. Validar os dados do contrato.
4. Gerar número único do contrato.
5. Criar o contrato.
6. Gerar as parcelas.
7. Registrar auditoria.
8. Confirmar a transação.

Para a primeira versão, o cálculo será sem juros: o valor principal será dividido pelo número de parcelas. Eventuais centavos residuais deverão ser distribuídos de maneira determinística, garantindo que a soma das parcelas seja exatamente igual ao valor principal.

## 6.2. Registro de pagamento

Entrada:
- Identificador da parcela.
- Valor.
- Data do pagamento.
- Referência externa.
- Chave de idempotência no header HTTP.

Processamento:
1. Validar a chave de idempotência.
2. Buscar a parcela com bloqueio transacional.
3. Validar a situação da parcela.
4. Calcular o saldo em aberto considerando pagamentos confirmados.
5. Validar o valor solicitado.
6. Registrar o pagamento.
7. Atualizar a situação da parcela.
8. Atualizar a situação do contrato, quando necessário.
9. Registrar auditoria.
10. Persistir o resultado da idempotência.
11. Confirmar a transação.

O pagamento deverá ser atômico.

## 6.3. Estorno de pagamento

Entrada:
- Identificador do pagamento.
- Motivo do estorno.

Processamento:
1. Localizar o pagamento.
2. Bloquear o registro para evitar estornos concorrentes.
3. Validar se o pagamento está CONFIRMED.
4. Alterar o status para REVERSED.
5. Recalcular o saldo da parcela.
6. Atualizar a situação da parcela.
7. Atualizar a situação do contrato.
8. Registrar auditoria.

O estorno não deverá apagar ou modificar o valor original do pagamento.

## 6.4. Renegociação

Entrada:
- Contrato original.
- Quantidade de parcelas.
- Primeiro vencimento.
- Taxa de juros, quando aplicável.

Processamento:
1. Buscar o contrato original com bloqueio.
2. Validar se o contrato pode ser renegociado.
3. Calcular o saldo devedor considerando pagamentos confirmados.
4. Criar a renegociação.
5. Criar o novo contrato vinculado ao original.
6. Gerar as novas parcelas.
7. Marcar parcelas antigas em aberto como RENEGOTIATED.
8. Marcar o contrato original como RENEGOTIATED.
9. Registrar auditoria.
10. Confirmar a transação.

A soma das parcelas antigas já pagas deverá continuar registrada no contrato original. O novo contrato deverá representar somente o saldo renegociado e eventuais encargos previstos pela regra de negócio.

## 6.5. Atualização de status

O sistema deverá manter consistência entre os status de contratos e parcelas.

Regras:
- Todas as parcelas quitadas: contrato PAID.
- Pelo menos uma parcela em atraso e com saldo: contrato OVERDUE.
- Contrato com parcelas em aberto e nenhuma vencida: contrato ACTIVE.
- Contrato substituído por renegociação: RENEGOTIATED.

O status deverá ser recalculado após pagamentos, estornos e renegociações.

# 7. API REST

Base URL:

`/api/v1`

## 7.1. Customers

| Método | Endpoint | Descrição |
|---|---|---|
| POST | /customers | Criar cliente |
| GET | /customers/{id} | Consultar cliente |
| GET | /customers | Listar clientes |
| GET | /customers/{id}/contracts | Contratos do cliente |
| PATCH | /customers/{id} | Atualizar cliente |
| PATCH | /customers/{id}/status | Ativar/inativar cliente |

## 7.2. Contracts

| Método | Endpoint | Descrição |
|---|---|---|
| POST | /contracts | Criar contrato |
| GET | /contracts/{id} | Consultar contrato |
| GET | /contracts | Listar contratos |
| GET | /contracts/{id}/installments | Parcelas do contrato |
| GET | /contracts/{id}/balance | Consultar saldo |
| GET | /contracts/{id}/history | Histórico do contrato |
| POST | /contracts/{id}/cancel | Cancelar contrato |
| POST | /contracts/{id}/renegotiations | Renegociar contrato |

Filtros:
- customerId
- status
- contractNumber
- createdFrom
- createdTo

## 7.3. Installments

| Método | Endpoint | Descrição |
|---|---|---|
| GET | /installments/{id} | Consultar parcela |
| GET | /installments | Listar parcelas |
| GET | /installments/overdue | Consultar vencidas |
| GET | /installments/due | Consultar por vencimento |
| GET | /installments/{id}/payments | Consultar pagamentos |

Filtros:
- contractId
- customerId
- status
- dueDateFrom
- dueDateTo

## 7.4. Payments

| Método | Endpoint | Descrição |
|---|---|---|
| POST | /payments | Registrar pagamento |
| GET | /payments/{id} | Consultar pagamento |
| GET | /payments | Listar pagamentos |
| POST | /payments/{id}/reverse | Estornar pagamento |

O endpoint POST /payments deverá exigir o header `Idempotency-Key`.

## 7.5. Renegotiations

| Método | Endpoint | Descrição |
|---|---|---|
| GET | /renegotiations/{id} | Consultar renegociação |
| GET | /renegotiations | Listar renegociações |

# 8. Exemplos de requisições

## 8.1. Criar cliente

POST `/api/v1/customers`

```json
{
  "name": "João da Silva",
  "document": "12345678900",
  "email": "joao@email.com",
  "phone": "44999999999"
}
```

## 8.2. Criar contrato

POST `/api/v1/contracts`

```json
{
  "customerId": "c8b0a2f0-0000-0000-0000-000000000001",
  "principalAmount": 12000.00,
  "installmentCount": 12,
  "firstDueDate": "2027-01-10",
  "interestRate": 0.0
}
```

## 8.3. Registrar pagamento

POST `/api/v1/payments`

Header:

`Idempotency-Key: payment-987654`

Body:

```json
{
  "installmentId": "a31b5f90-0000-0000-0000-000000000001",
  "amount": 1000.00,
  "paymentDate": "2027-01-10T12:00:00Z",
  "externalReference": "PAY-987654"
}
```

## 8.4. Renegociar contrato

POST `/api/v1/contracts/{contractId}/renegotiations`

```json
{
  "installmentCount": 10,
  "firstDueDate": "2027-02-10",
  "interestRate": 0.0
}
```

# 9. Respostas HTTP e tratamento de erros

Utilizar um formato padronizado de erro.

Exemplo:

```json
{
  "timestamp": "2027-01-10T12:00:00Z",
  "status": 409,
  "code": "INSTALLMENT_ALREADY_PAID",
  "message": "The installment has already been paid.",
  "path": "/api/v1/payments"
}
```

Códigos principais:

| HTTP | Situação |
|---|---|
| 400 | Dados inválidos |
| 401 | Não autenticado |
| 403 | Sem permissão |
| 404 | Registro não encontrado |
| 409 | Conflito de negócio |
| 422 | Operação não permitida pelas regras |
| 500 | Erro interno |

Utilizar `@RestControllerAdvice` para centralizar o tratamento de exceções.

# 10. Arquitetura e organização do código

Estrutura sugerida:

```text
com.portfolio.contracts
│
├── customer
│   ├── controller
│   ├── application
│   ├── domain
│   └── infrastructure
│
├── contract
│   ├── controller
│   ├── application
│   ├── domain
│   └── infrastructure
│
├── installment
│   ├── controller
│   ├── application
│   ├── domain
│   └── infrastructure
│
├── payment
│   ├── controller
│   ├── application
│   ├── domain
│   └── infrastructure
│
├── renegotiation
│   ├── controller
│   ├── application
│   ├── domain
│   └── infrastructure
│
├── audit
│
└── shared
    ├── config
    ├── exception
    └── security
```

Responsabilidades:

- controller: exposição dos endpoints HTTP.
- application: orquestração dos casos de uso.
- domain: entidades e regras de negócio.
- infrastructure: persistência e integrações.

As regras de negócio não deverão ficar nos controllers ou diretamente nas entidades JPA sem uma organização clara.

# 11. Tecnologias e dependências

- Java 25.
- Spring Boot.
- Spring Web.
- Spring Data JPA.
- Spring Security.
- Spring Validation.
- PostgreSQL Driver.
- Flyway.
- Spring Boot Actuator.
- Micrometer.
- JUnit 5.
- Mockito.
- Testcontainers.
- Springdoc OpenAPI.
- Docker e Docker Compose.
- GitHub Actions.

Utilizar versões estáveis e compatíveis entre si, registradas no Maven ou Gradle.

# 12. Segurança

A API deverá utilizar autenticação baseada em JWT.

Perfis iniciais:

- ADMIN: acesso administrativo.
- OPERATOR: operações de contratos e pagamentos.
- CONSULTANT: acesso de consulta.

Regras:
- Endpoints protegidos por padrão.
- Validar permissões por operação.
- Não registrar senhas ou tokens em logs.
- Armazenar senhas com algoritmo de hash apropriado.
- Proteger dados pessoais.
- Não expor CPF completo desnecessariamente nas respostas.

# 13. Concorrência e transações

Operações que alteram saldo ou situação financeira deverão possuir controle de concorrência.

Cenários obrigatórios:

1. Duas requisições tentando pagar a mesma parcela.
2. Duas requisições tentando renegociar o mesmo contrato.
3. Pagamento e estorno concorrentes.
4. Repetição da mesma requisição de pagamento.

Estratégias:
- Transações com `@Transactional`.
- Bloqueio pessimista com `SELECT FOR UPDATE` nas operações críticas.
- Restrições UNIQUE e CHECK no PostgreSQL.
- Idempotência com chave única.
- Versionamento otimista com `@Version` onde apropriado.

A implementação deverá evitar condições de corrida e pagamentos acima do saldo permitido.

# 14. Performance e banco de dados

Índices iniciais:

- CUSTOMER(document) UNIQUE.
- CONTRACT(contract_number) UNIQUE.
- CONTRACT(customer_id).
- CONTRACT(status).
- INSTALLMENT(contract_id, installment_number) UNIQUE.
- INSTALLMENT(due_date, status).
- PAYMENT(installment_id, status).
- PAYMENT(external_reference), com unicidade conforme a regra definida para referências externas.

Consultas de listagem deverão utilizar paginação.

O projeto deverá incluir um conjunto de consultas para análise com EXPLAIN ANALYZE.

Também deverá existir um cenário de carga com massa de dados sintética, permitindo avaliar:
- Consultas de contratos por cliente.
- Parcelas vencidas.
- Saldo devedor.
- Histórico de pagamentos.
- Atualização de parcelas.

Os resultados de performance deverão ser medidos e documentados, sem apresentar números fictícios.

# 15. Testes

## Unitários

- Validação de criação de contrato.
- Geração correta das parcelas.
- Cálculo do saldo devedor.
- Validação de pagamento.
- Validação de estorno.
- Validação de renegociação.
- Atualização de status.

## Integração

- Persistência de clientes e contratos.
- Integridade referencial.
- Rollback em caso de falha.
- Idempotência.
- Controle de concorrência.
- Consultas paginadas.
- Restrições do banco.

Utilizar Testcontainers para executar testes contra PostgreSQL real.

## Cenários de concorrência

Executar duas operações simultâneas tentando pagar a mesma parcela e garantir que o saldo nunca fique negativo.

# 16. Observabilidade

Disponibilizar:
- Health check.
- Métricas de aplicação.
- Métricas de conexão com banco.
- Logs estruturados.
- Identificador de correlação por requisição.
- Tempo de execução das operações críticas.

Utilizar Spring Boot Actuator e Micrometer.

Não expor endpoints administrativos sem autenticação.

# 17. Execução local

O projeto deverá disponibilizar um Docker Compose com:

- Aplicação Spring Boot.
- PostgreSQL.

O banco deverá ser inicializado com migrations Flyway.

O README deverá conter:
- Pré-requisitos.
- Configuração das variáveis de ambiente.
- Comando para iniciar o ambiente.
- Como executar os testes.
- Como acessar o Swagger.
- Como gerar dados de teste.

# 18. Critérios de aceite do MVP

O MVP será considerado funcional quando:

1. For possível cadastrar clientes.
2. For possível criar contratos.
3. As parcelas forem geradas corretamente.
4. For possível consultar parcelas e seus status.
5. For possível registrar pagamentos.
6. Não for possível pagar acima do saldo devido.
7. For possível estornar pagamentos.
8. For possível renegociar contratos.
9. O histórico financeiro for preservado.
10. As operações críticas forem transacionais.
11. A idempotência estiver implementada.
12. Os testes automatizados estiverem executando.
13. A aplicação puder ser iniciada utilizando Docker Compose.
14. A documentação da API estiver disponível.

# 19. Evoluções futuras

- Juros compostos e multas por atraso.
- Pagamentos parciais com alocação configurável.
- Integração com gateway de pagamento.
- Mensageria com RabbitMQ.
- Eventos de domínio e outbox pattern.
- Relatórios financeiros.
- Multi-tenant.
- Integração com MongoDB para dados de auditoria ou documentos, caso exista uma necessidade concreta.
- Processamento em lote com Spring Batch.

---

**Resultado esperado:** uma aplicação backend que demonstre domínio de Java, Spring Boot, PostgreSQL, transações, concorrência, modelagem de dados, segurança, testes e performance.
