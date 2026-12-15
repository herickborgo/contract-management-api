# Performance notes

Este documento registra como coletar evidências de performance do projeto. **Não contém números fictícios**: execute os comandos abaixo no ambiente alvo e preencha os resultados reais.

## 1. Massa de dados sintética

Suba o banco local:

```bash
docker compose up -d db
```

Exemplo de geração de massa (ajuste volumes conforme necessário). O script abaixo cria 1.000 clientes, 5.000 contratos e 60.000 parcelas com alguns pagamentos.

```sql
-- executar no psql conectado ao banco `contracts`
BEGIN;

INSERT INTO customers (id, name, document, email, phone, status)
SELECT gen_random_uuid(), 'Customer ' || g, lpad(g::text, 11, '0'), 'customer'||g||'@example.com', '44999999999', 'ACTIVE'
FROM generate_series(1, 1000) g;

WITH c AS (
  SELECT id as customer_id, row_number() over() rn
  FROM customers
)
INSERT INTO contracts (id, customer_id, contract_number, principal_amount, interest_rate, installment_count, status)
SELECT gen_random_uuid(), customer_id, 'CT-PERF-'||rn||'-'||g, 1200.00, 0, 12,
       CASE WHEN g % 10 = 0 THEN 'PAID' ELSE 'ACTIVE' END
FROM c CROSS JOIN generate_series(1,5) g;

INSERT INTO installments (id, contract_id, installment_number, amount, due_date, status)
SELECT gen_random_uuid(), c.id, gs.n, 100.00,
       (current_date - interval '6 months')::date + (gs.n * interval '1 month'),
       CASE WHEN c.status = 'PAID' THEN 'PAID' WHEN (current_date - interval '6 months')::date + (gs.n * interval '1 month') < current_date THEN 'OVERDUE' ELSE 'PENDING' END
FROM contracts c CROSS JOIN generate_series(1,12) gs(n);

-- pagamentos confirmados para contratos quitados
INSERT INTO payments (id, installment_id, amount, payment_date, external_reference, status)
SELECT gen_random_uuid(), i.id, i.amount, now() - interval '30 days', 'PERF-'||i.id, 'CONFIRMED'
FROM installments i
JOIN contracts c ON c.id = i.contract_id
WHERE c.status = 'PAID';

COMMIT;
```

## 2. Consultas para EXPLAIN ANALYZE

Execute com `EXPLAIN (ANALYZE, BUFFERS, VERBOSE)`.

### Contratos por cliente
```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM contracts WHERE customer_id = '<uuid>' ORDER BY created_at DESC LIMIT 20;
```

### Parcelas vencidas
```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT i.* FROM installments i
WHERE i.status IN ('PENDING','PARTIALLY_PAID','OVERDUE') AND i.due_date < current_date
ORDER BY i.due_date LIMIT 100;
```

### Saldo devedor por contrato
```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT c.id, c.principal_amount,
       c.principal_amount - COALESCE(SUM(p.amount) FILTER (WHERE p.status='CONFIRMED'),0) AS outstanding
FROM contracts c
JOIN installments i ON i.contract_id = c.id
LEFT JOIN payments p ON p.installment_id = i.id
WHERE c.id = '<uuid>'
GROUP BY c.id, c.principal_amount;
```

### Histórico de pagamentos
```sql
EXPLAIN (ANALYZE, BUFFERS)
SELECT p.* FROM payments p
JOIN installments i ON i.id = p.installment_id
WHERE i.contract_id = '<uuid>'
ORDER BY p.created_at DESC;
```

### Atualização de parcelas vencidas
```sql
EXPLAIN (ANALYZE, BUFFERS)
UPDATE installments
SET status = 'OVERDUE', updated_at = now()
WHERE status IN ('PENDING','PARTIALLY_PAID') AND due_date < current_date;
```

## 3. Resultados (preencher após execução)

| Cenário | Tempo total | Linhas | Observações |
|---|---:|---:|---|
| Contratos por cliente |  |  |  |
| Parcelas vencidas |  |  |  |
| Saldo devedor |  |  |  |
| Histórico de pagamentos |  |  |  |
| Atualização de parcelas |  |  |  |

## 4. Observações

- A presença dos índices definidos na migration deve ser confirmada com `\d contracts`, `\d installments`, `\d payments`.
- Para cargas maiores, aumentar `generate_series` e repetir as medições.
- Registrar versão do PostgreSQL (`SELECT version();`) junto com os resultados.
