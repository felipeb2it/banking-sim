# inter-study

Simulação de microserviços bancários com dois meios de pagamento: **Pix** e **Cartão de crédito**.
Stack: **Spring Boot 4.2**, **Java 25** e **Maven 3.10.2** (via Maven Wrapper). Cada serviço usa
seu próprio banco **H2** em memória, versionado com **Flyway**.

> Projeto de estudo: segurança (autenticação, criptografia) e performance estão fora do escopo por enquanto.

## Arquitetura

```
                   ┌──────────────────┐
  Pix   :8082 ───► │                  │
                   │ account-service  │  saldo e extrato
  Cartão :8083 ──► │      :8081       │  (débito/crédito idempotentes)
                   └──────────────────┘
```

| Serviço           | Porta | Responsabilidade                                                    |
|-------------------|-------|---------------------------------------------------------------------|
| `account-service` | 8081  | Contas correntes, saldo e extrato. É a fonte da verdade do dinheiro. |
| `pix-service`     | 8082  | Chaves Pix (DICT), transferências e cobranças (Pix como pagamento).  |
| `card-service`    | 8083  | Emissão de cartões, autorização de compras, parcelamento e faturas.  |

Cada serviço tem seu próprio banco de dados (*database per service*) e conversa com os outros
apenas por HTTP, usando um cliente declarativo (`@HttpExchange`).

### Decisões de projeto

- **Idempotência.** Débitos e créditos no `account-service` recebem um `referenceId`. Repetir a
  chamada devolve o lançamento original, sem movimentar o saldo de novo. Por isso os outros serviços
  podem refazer chamadas com segurança.
- **Saga no Pix.** A transferência é registrada como `PENDING`; depois o pagador é debitado e o
  recebedor é creditado. Se o crédito falhar, o pagador é estornado (compensação). Não existe
  transação de banco abrangendo chamadas HTTP.
- **Idempotency-Key.** Repetir um `POST` de transferência ou de pagamento com o mesmo header
  `Idempotency-Key` não gera uma segunda transferência. Uma transferência que ficou `PENDING`
  (ex.: o serviço de contas caiu) é retomada quando o pedido é repetido.
- **Concorrência.** Há lock pessimista ao movimentar saldo e limite, e lock otimista (`@Version`)
  em cobranças e faturas.
- **Erros** seguem o formato Problem Details (RFC 9457), com um campo `code` estável (ex.:
  `INSUFFICIENT_FUNDS`):
  - 400: validação;
  - 404: recurso inexistente;
  - 409: conflito;
  - 422: regra de negócio;
  - 503: serviço dependente fora do ar.
- **Resultado no corpo.** Transferências e compras recusadas por regra de negócio são registradas
  e retornam `201` com `status` `FAILED` ou `DECLINED`. Isso acontece, por exemplo, com uma
  transferência sem saldo ou uma compra acima do limite.
- **Cartão.** Só os 4 últimos dígitos são guardados; o número completo aparece apenas na emissão.
  A compra reserva o valor total no limite, e cada fatura paga devolve sua parte ao limite.
- **Fatura.** Fecha 7 dias antes do vencimento: um job diário faz isso, ou o endpoint `/close`,
  que serve para simulação. Compras feitas a partir do fechamento entram na fatura seguinte.

## Como rodar

Requisito: JDK 25. Não é preciso instalar o Maven.

```bash
./mvnw verify                                   # compila e roda todos os testes
./mvnw -pl account-service spring-boot:run      # em um terminal
./mvnw -pl pix-service spring-boot:run          # em outro
./mvnw -pl card-service spring-boot:run         # em outro
```

Adicione `-Dspring-boot.run.profiles=dev` para ter logs de SQL e todos os endpoints do Actuator.

Em cada serviço (troque a porta):

- Swagger UI: http://localhost:8081/swagger-ui.html
- Console H2: http://localhost:8081/h2-console (JDBC URL: `jdbc:h2:mem:accountdb`, `pixdb` ou `carddb`; usuário `sa`)
- Health: http://localhost:8081/actuator/health

## Roteiro de teste manual

```bash
# 1. Contas
curl -s localhost:8081/api/accounts -H 'Content-Type: application/json' \
  -d '{"holderName":"Ana Souza","holderDocument":"11122233344","initialDeposit":500.00}'
curl -s localhost:8081/api/accounts -H 'Content-Type: application/json' \
  -d '{"holderName":"Loja do Bairro","holderDocument":"55566677788"}'

# 2. Chave Pix da loja (tipos: CPF, EMAIL, PHONE, RANDOM)
curl -s localhost:8082/api/pix/keys -H 'Content-Type: application/json' \
  -d '{"accountId":"<ID_LOJA>","type":"EMAIL","value":"contato@lojadobairro.com"}'

# 3. Transferência Pix
curl -s localhost:8082/api/pix/transfers -H 'Content-Type: application/json' -H 'Idempotency-Key: pedido-1' \
  -d '{"payerAccountId":"<ID_ANA>","payeeKey":"contato@lojadobairro.com","amount":120.00}'

# 4. Cobrança Pix (Pix como meio de pagamento)
curl -s localhost:8082/api/pix/charges -H 'Content-Type: application/json' \
  -d '{"receiverKey":"contato@lojadobairro.com","amount":59.90,"description":"Pedido 42"}'
curl -s localhost:8082/api/pix/charges/<TXID>/payments -H 'Content-Type: application/json' \
  -d '{"payerAccountId":"<ID_ANA>"}'

# 5. Cartão, compra parcelada e fatura
curl -s localhost:8083/api/cards -H 'Content-Type: application/json' \
  -d '{"accountId":"<ID_ANA>","brand":"VISA","creditLimit":2000.00,"dueDay":10}'
curl -s localhost:8083/api/cards/<ID_CARTAO>/purchases -H 'Content-Type: application/json' \
  -d '{"merchant":"Loja de Eletrônicos","amount":300.00,"installments":3}'
curl -s localhost:8083/api/cards/<ID_CARTAO>/invoices
curl -s -X POST localhost:8083/api/cards/<ID_CARTAO>/invoices/<ID_FATURA>/close
curl -s -X POST localhost:8083/api/cards/<ID_CARTAO>/invoices/<ID_FATURA>/payment

# 6. Extrato
curl -s localhost:8081/api/accounts/<ID_ANA>/entries
```

## Endpoints

| Serviço | Método e caminho                                       | Descrição                                   |
|---------|--------------------------------------------------------|---------------------------------------------|
| Contas  | `POST /api/accounts`                                   | Abre conta (com depósito inicial opcional)  |
|         | `GET /api/accounts/{id}`                               | Consulta conta e saldo                      |
|         | `GET /api/accounts/{id}/entries`                       | Extrato paginado                            |
|         | `POST /api/accounts/{id}/debits` e `/credits`          | Movimentação idempotente por `referenceId`  |
| Pix     | `POST /api/pix/keys`                                   | Registra chave (máx. 5 por conta)           |
|         | `GET/DELETE /api/pix/keys/{valor}` · `GET ?accountId=` | Consulta, remove e lista chaves             |
|         | `POST /api/pix/transfers`                              | Transferência (header `Idempotency-Key`)    |
|         | `GET /api/pix/transfers/{id}` · `GET ?accountId=`      | Consulta e lista transferências             |
|         | `POST /api/pix/charges` · `GET /api/pix/charges/{txid}`| Cria e consulta cobrança                    |
|         | `POST /api/pix/charges/{txid}/payments`                | Paga cobrança                               |
| Cartão  | `POST /api/cards` · `GET /api/cards/{id}`              | Emite e consulta cartão                     |
|         | `POST /api/cards/{id}/block` e `/unblock`              | Bloqueia e desbloqueia                      |
|         | `POST/GET /api/cards/{id}/purchases`                   | Autoriza compra (até 12x) e lista compras   |
|         | `GET /api/cards/{id}/invoices[/{invoiceId}]`           | Lista faturas e detalha com lançamentos     |
|         | `POST /api/cards/{id}/invoices/{invoiceId}/close`      | Antecipa o fechamento (simulação)           |
|         | `POST /api/cards/{id}/invoices/{invoiceId}/payment`    | Paga a fatura com débito em conta           |

## Estrutura

```
inter-study/
├── pom.xml                  # POM pai: versões, dependências comuns, enforcer
├── account-service/         # com.interstudy.account
├── pix-service/             # com.interstudy.pix
│   ├── account/             # cliente HTTP do account-service + gateway (tradução de erros)
│   ├── key/                 # chaves Pix
│   ├── transfer/            # transferências (saga)
│   └── charge/              # cobranças
└── card-service/            # com.interstudy.card
    ├── account/             # cliente HTTP do account-service
    ├── creditcard/          # cartão, ciclo de faturamento, número com Luhn
    ├── purchase/            # autorização e parcelamento
    └── invoice/             # faturas, fechamento e pagamento
```
