# Contract Management API

API REST para gerenciamento de clientes, contratos, parcelas, pagamentos e renegociações.

Implementação baseada em `docs/spec.md` (Java 25, Spring Boot, PostgreSQL).

## Stack

- Java 25
- Spring Boot 4.2 (Web MVC, Data JPA, Security, Validation, Actuator)
- PostgreSQL 16
- Flyway
- JUnit 5, Mockito, Testcontainers
- Docker / Docker Compose

## Como executar

### Pré-requisitos
- Docker e Docker Compose
- (Opcional para build local) JDK 25 e Maven 3.9+

### Subir com Docker Compose

```bash
docker compose up --build
```

A API ficará em `http://localhost:8080`.

### Variáveis de ambiente

| Variável | Padrão | Descrição |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/contracts` | JDBC URL |
| `DB_USERNAME` | `contracts` | Usuário do banco |
| `DB_PASSWORD` | `contracts` | Senha do banco |
| `JWT_SECRET` | (dev default) | Segredo JWT (mín. 32 bytes) |
| `JWT_EXPIRATION_SECONDS` | `3600` | Expiração do token |
| `SERVER_PORT` | `8080` | Porta HTTP |
| `APP_SCHEDULING_ENABLED` | `false` | Habilita scheduler de overdue |

## Autenticação (demo)

`POST /api/v1/auth/login`

```json
{"username":"admin","password":"admin123"}
```

Usuários demo: `admin/admin123` (ADMIN), `operator/operator123` (OPERATOR), `consultant/consultant123` (CONSULTANT).

Use o token no header: `Authorization: Bearer <token>`.

## Endpoints principais

Base URL: `/api/v1`

- Customers: `POST/GET/PATCH /customers`, `GET /customers/{id}/contracts`, `PATCH /customers/{id}/status`
- Contracts: `POST/GET /contracts`, `GET /contracts/{id}/installments|balance|history`, `POST /contracts/{id}/cancel`, `POST /contracts/{id}/renegotiations`
- Installments: `GET /installments`, `GET /installments/{id}`, `GET /installments/overdue`, `GET /installments/due?date=YYYY-MM-DD`, `GET /installments/{id}/payments`
- Payments: `POST /payments` (header `Idempotency-Key` obrigatório), `GET /payments`, `GET /payments/{id}`, `POST /payments/{id}/reverse`
- Renegotiations: `GET /renegotiations`, `GET /renegotiations/{id}`

## Swagger

- `http://localhost:8080/swagger-ui.html`

## Testes

```bash
export JAVA_HOME=/path/to/jdk-25
mvn test
```

Os testes de integração usam Testcontainers e exigem Docker.

## Idempotência

- `POST /api/v1/payments` exige `Idempotency-Key`.
- Mesma chave + mesmo payload retorna a resposta original.
- Mesma chave + payload diferente retorna `409`.
- A chave é persistida na tabela `idempotency_keys` (retenção/limpeza deve ser definida pela operação; ver `docs/performance.md` para notas).

## Performance

- Guia de massa sintética e consultas `EXPLAIN ANALYZE`: `docs/performance.md`.

## Observações de implementação

- Pagamentos/estornos/renegociações são transacionais e usam lock pessimista em registros críticos.
- Regras de saldo são calculadas por pagamentos `CONFIRMED` (estornos preservados).
- `RENEGOTIATED` e `CANCELLED` são estados terminais: não são recalculados a partir do saldo. O estorno pelo fluxo comum é recusado (`PAYMENT_NOT_REVERSIBLE`) quando a parcela ou o contrato está nesses estados; um estorno histórico exige fluxo dedicado que também ajuste a renegociação e o novo contrato. O registro de pagamento valida o status da parcela **e** do contrato pai.
- Parcelas vencidas podem ser calculadas em leitura e também marcadas pelo serviço/scheduler de overdue (desabilitado por padrão).
