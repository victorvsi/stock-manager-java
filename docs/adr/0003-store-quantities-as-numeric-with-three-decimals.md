# 0003. Store quantities as NUMERIC(12,3) and reject extra decimals

## Status

Accepted on 2026-12-22.

## Context

Products are measured in units, weight, volume, length and area, so quantities can be fractional. `float` and `double` cannot represent most decimal fractions exactly, and the error grows with each movement.

## Decision

`BigDecimal` in Java and `NUMERIC(12,3)` in PostgreSQL. Values with more than three decimal places are rejected with `400`, never rounded.

## Alternatives

| Alternative | Reason for rejection |
|---|---|
| `double` | Inexact decimal arithmetic |
| Integer in the smallest unit | Needs a conversion factor per unit, and `UN`, `CX` and `PCT` have no smaller unit |
| Rounding extra decimals | Changes the value sent by the client without notice |

## Consequences

- Balances are exact after any number of movements.
- The maximum quantity is 999,999,999.999.
