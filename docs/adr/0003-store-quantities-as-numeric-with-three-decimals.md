# 0003. Store quantities as NUMERIC(12,3) and reject extra decimals

## Status

Accepted on 2026-12-22.

## Context

Products are measured in units, weight, volume, length and area, so stock quantities can be fractional (for example 0.250 KG). Binary floating point (`float`, `double`) cannot represent most decimal fractions exactly, and repeated additions drift. Every layer must agree on the same precision so that a value accepted by the API is stored and returned unchanged.

## Decision

- Java uses `BigDecimal`; PostgreSQL uses `NUMERIC(12,3)`: up to 9 integer digits and 3 decimal places.
- The API rejects values with more than 3 significant decimal places (`@Digits(integer = 9, fraction = 3)`) with `400 Bad Request`. Values are never rounded.
- Accepted values are normalized to scale 3 with `RoundingMode.UNNECESSARY`, which throws instead of rounding if a value bypasses validation.
- The scale and the integer digits are defined once, in `Quantities`, and referenced by validation and entity mappings.

## Alternatives

| Alternative | Reason for rejection |
|---|---|
| `double` / `DOUBLE PRECISION` | Inexact decimal arithmetic; balances drift after many movements |
| Integer in the smallest unit (grams, milliliters) | Requires a conversion factor per unit; `UN`, `CX` and `PCT` have no smaller unit |
| Round extra decimals with `HALF_UP` | Silently changes the value the client sent, hiding input errors |

## Consequences

- Balances are exact for any sequence of entries and exits within the column range.
- Responses always carry 3 decimal places (`5.000`), regardless of how the value was sent.
- The maximum quantity is 999,999,999.999; larger values are rejected by validation.
