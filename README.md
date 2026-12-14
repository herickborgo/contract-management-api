# Contract Management API

API REST para gerenciamento de clientes, contratos, parcelas, pagamentos e renegociações.

> Implementação baseada em `spec.md` (Java 25, Spring Boot, PostgreSQL).

## Stack

- Java 25
- Spring Boot 3 (Web, Data JPA, Security, Validation, Actuator)
- PostgreSQL 16
- Flyway
- JUnit 5, Mockito, Testcontainers
- Docker / Docker Compose

## Execução local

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

### Autenticação (demo)

`POST /api/v1/auth/login`

```json
{"username":"admin","password":"admin123"}
```

Usuários demo: `admin/admin123` (ADMIN), `operator/operator123` (OPERATOR), `consultant/consultant123` (CONSULTANT).

### Swagger

- `http://localhost:8080/swagger-ui.html`

### Testes

```bash
mvn test
```

Os testes de integração usam Testcontainers e exigem Docker.

## Status

MVP em implementação incremental (clientes, contratos, parcelas, pagamentos, renegociação, auditoria, segurança JWT, idempotência).
