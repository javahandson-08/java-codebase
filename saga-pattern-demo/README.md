# Saga Pattern Demo: Orchestration with Spring Boot

Four **independent** Spring Boot 4 apps. Each one has its **own** H2 database, so no single database transaction can cover all of them. That's the problem the Saga pattern solves.

| Project             | Port | Owns                       | Forward action      | Compensation            |
|---------------------|------|----------------------------|---------------------|-------------------------|
| `order-service`     | 8081 | `orders` table             | create order (PENDING) | cancel order (CANCELLED) |
| `payment-service`   | 8082 | `payment` table            | collect payment     | refund payment          |
| `inventory-service` | 8083 | `product`, `reservation`   | reserve stock       | release stock           |
| `saga-orchestrator` | 8080 | `saga_instance` + step log | runs the workflow   | runs compensations in reverse |

```
                         POST /saga/orders
                                |
                       +-----------------+
                       | Saga Orchestrator|  (persists saga state after every step)
                       +-----------------+
             1 create  /        | 2 pay      \ 3 reserve      4 complete order
                      v         v             v
                  Order       Payment      Inventory
                  :8081       :8082        :8083
                  orderdb     paymentdb    inventorydb

 Inventory fails  ->  REFUND_PAYMENT  ->  CANCEL_ORDER   (reverse order)
```

## Run it

Prerequisites: Java 21+ and Maven.

```powershell
git clone https://github.com/javahandson-08/java-codebase.git
cd java-codebase/saga-pattern-demo
.\start-all.ps1     # builds if needed, opens one window per service (watch the logs!)
.\demo.ps1          # runs 3 scenarios and prints each service's database state
.\stop-all.ps1      # stops everything
```

Or run each service by hand in its own terminal: `cd order-service; mvn spring-boot:run` (repeat for the others).
In IntelliJ, open `requests.http` and click the run arrows.
In Postman, import `Saga-Pattern-Demo.postman_collection.json`. It has every request, grouped by scenario.

## Seed data

| Product   | Name         | Stock |
|-----------|--------------|-------|
| PHONE-001 | Pixel Phone  | 5     |
| PHONE-002 | Galaxy Phone | **0** (always fails) |

Payments above **Rs. 50,000** are declined. The limit is set in `payment.max-amount`.

## The scenarios

**1. Happy path:** `PHONE-001`, Rs. 20000 → HTTP 201, saga `COMPLETED`.

**2. Inventory fails (the classic case):** `PHONE-002`, Rs. 20000 → HTTP 409, saga `COMPENSATED`.

```
CREATE_ORDER      FORWARD      SUCCESS Order #2 created with status PENDING
PROCESS_PAYMENT   FORWARD      SUCCESS Collected Rs. 20000 (TXN-D71D8F92)
RESERVE_INVENTORY FORWARD      FAILED  HTTP 409 - Out of stock: Galaxy Phone (PHONE-002) ...
REFUND_PAYMENT    COMPENSATION SUCCESS Refund of Rs. 20000 initiated (RFND-425A1AB2) ...
CANCEL_ORDER      COMPENSATION SUCCESS Order #2 is now CANCELLED
```

Afterwards, the order row still exists with status `CANCELLED`, and the payment row still exists with status `REFUNDED` and its own refund reference.
**Nothing was rolled back or deleted.** New business transactions reversed the effects.

**3. Payment fails:** Rs. 75000 → only `CANCEL_ORDER` runs, because no money was taken.

## Where to look in the code

* `saga-orchestrator/.../saga/OrderSagaOrchestrator.java` is the heart of the demo:
  * `sagaDefinition()` pairs each step with its compensation.
  * `placeOrder()` runs the steps and pushes completed ones onto a stack.
  * `compensate()` pops the stack, which gives reverse order, and retries each compensation.
* `SagaInstance.java` holds the saga state. It's saved after every step. Browse it at http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:sagadb`, user `sa`).
* `PaymentService.pay()` and `refund()` show **idempotency**, which makes retries safe (no double charge or double refund).
* `InventoryService.reserve()` is where the failure comes from (HTTP 409).

Each service's H2 console is at `http://localhost:<port>/h2-console`. The JDBC URLs are `jdbc:h2:mem:orderdb`, `paymentdb`, `inventorydb` and `sagadb`.

## Experiments to try

1. **Compensation failure:** put a breakpoint in `OrderSagaOrchestrator.compensate()`. Run scenario 2, and when the breakpoint hits, stop `payment-service` and resume. The refund is retried 3 times, then the saga ends as `COMPENSATION_FAILED` with "MANUAL INTERVENTION REQUIRED" in its log. `CANCEL_ORDER` still runs.
2. **Service down before the saga:** stop `inventory-service` and place an order. `RESERVE_INVENTORY` fails with "Service unreachable", and the payment is refunded.
3. **Idempotency:** call `POST /payments/{orderId}/refund` twice. The second call is a no-op.

## What this demo intentionally simplifies

* Calls are synchronous REST. Production sagas often use Kafka plus the **Transactional Outbox** pattern, so a crash between "DB commit" and "send message" can't lose a step.
* If the orchestrator itself crashes mid-saga, the persisted `SagaInstance` shows what to resume or compensate. This demo doesn't include a recovery job that picks up stuck `STARTED` or `COMPENSATING` sagas.
* A forward-step **timeout** is treated as a failure. In reality the remote call may have succeeded, which is why every compensation here is idempotent and safe to call anyway.
