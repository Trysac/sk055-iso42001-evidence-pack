# Project record

## Objective

Build an ISO/IEC 42001 AI management system pack: scope, AI policy and an evidence register mapped to clauses, with gaps. Not legal or certification advice; clause data carries a verification date

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested.
- Out of scope: anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 960493 / 258326 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.7976 |

## Factory run sk055 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 5071 | 128000 | 0 | 6514 | 0.6454 |
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 5071 | 97275 | 0 | 6514 | 0.4918 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | no | 6 | 4252 | 16241 | 50980 | 0.0882 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | no | 10 | 1888 | 10901 | 84337 | 0.0546 |
| 2026-12-03 | audit | claude-sonnet-5-5 | no | 16 | 5133 | 29516 | 188889 | 0.1440 |
| 2026-12-03 | fix-3 | claude-sonnet-5-5 | no | 28 | 17561 | 53813 | 573139 | 0.3675 |
| 2026-12-03 | docs | claude-haiku-5-5 | no | 39918 | 4217 | 0 | 0 | 0.0061 |

Total: $1.7976. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
