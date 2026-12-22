# 0004. Lock the product row during stock movements

## Status

Accepted on 2026-12-22.

## Context

The balance is stored in `products.current_stock`, and `stock_movements` keeps the history. Both must change together. Two simultaneous exits can read the same balance and both pass the availability check, leaving the stock negative or losing an update.

## Decision

- Each movement runs in one transaction that starts by reading the product with `SELECT ... FOR UPDATE` (`PESSIMISTIC_WRITE`). Validation, balance update and movement insert happen while the row is locked.
- An entry with a supplier also reads the supplier with a shared lock (`PESSIMISTIC_READ`), so it cannot be deactivated between the status check and the commit. Entries of the same supplier do not block each other.
- Product updates outside movements keep using the `version` column. A product update that races with a movement fails with `409` instead of overwriting the balance.
- `CHECK (current_stock >= 0)` remains as the last safeguard.
- `current_stock` is a controlled duplication of the history: it avoids summing all movements on every read. Integration tests compare the two after sequential and concurrent movements.

## Alternatives

| Alternative | Reason for rejection |
|---|---|
| Optimistic locking only | Safe, but valid simultaneous movements of the same product fail and must be retried by the client |
| Conditional `UPDATE ... WHERE current_stock >= ?` | Safe and fast, but moves the rule into SQL and needs extra queries to tell insufficient stock from an inactive or missing product |
| `SERIALIZABLE` isolation | Requires retry handling for every serialization failure |
| Balance computed from the history | No duplication, but reads get slower as history grows and exits still need a lock |

## Consequences

- Simultaneous movements of the same product run one after the other; different products do not block each other.
- A waiting request holds a database connection until the lock is released. There is no lock timeout, so the transaction must stay short and free of external calls.
- Each movement locks a single product, then at most one supplier. Operations that lock several products, such as transfers, must lock them in a fixed order to avoid deadlocks.
