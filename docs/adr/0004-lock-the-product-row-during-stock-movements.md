# 0004. Lock the product row during stock movements

## Status

Accepted on 2026-12-22.

## Context

The balance is stored in `products.current_stock` and the history in `stock_movements`. Two simultaneous exits can read the same balance, both pass the check and leave the stock negative.

## Decision

- Each movement is one transaction that starts with `SELECT ... FOR UPDATE` on the product. The check, the balance update and the insert happen under that lock.
- An entry also takes a shared lock on its supplier, which cannot be deactivated before the commit.
- Other product updates use optimistic locking (`version`) and fail with `409` when they race with a movement.

## Alternatives

| Alternative | Reason for rejection |
|---|---|
| Optimistic locking only | Valid simultaneous movements would fail and need a retry |
| `UPDATE ... WHERE current_stock >= ?` | Moves the rule into SQL and does not tell why the movement was refused |
| `SERIALIZABLE` isolation | Every serialization failure needs a retry |
| Balance computed from the history | Reads get slower as the history grows, and exits still need a lock |

## Consequences

- Movements of the same product run one at a time; different products do not block each other.
- A waiting request holds a database connection, so the transaction must stay short.
- An operation on several products, such as a transfer, must lock them in a fixed order to avoid deadlocks.
