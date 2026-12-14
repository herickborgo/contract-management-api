# Contract Management API

API REST para gerenciamento de clientes, contratos, parcelas, pagamentos e renegociações.

> Implementação MVP baseada em `spec.md`. O ambiente local usado para este bootstrap tinha Java 8/Maven; por isso o projeto foi inicializado com Spring Boot 2.7.x (Java 8) para garantir execução local. A migração para a versão alvo da spec (Java 25/Spring Boot 3.x) deve ser feita como evolução.

## Stack

- Java 8+ (código compatível; alvo da spec: Java 25)
- Spring Boot 2.7, Spring Web/Data JPA/Security/Validation/Actuator
- PostgreSQL 16
- Flyway
- JUnit 5, Mockito, Testcontainers
- Docker / Docker Compose

## Execução local

### Pré-requisitos
- Docker e Docker Compose
- (Opcional para build local) JDK 8+ e Maven 3.9+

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

Bootstrap inicial + schema + base de segurança/erros. Os módulos de domínio serão implementados em commits incrementais.
