# Deterministic CLI with an in-house YAML subset parser and a data-driven clause register

Status: accepted (generated, pending human review)

## Context

The pack must read aims.yaml and clause data, run offline with identical bytes across runs, read no environment and no clock, and the project allows no dependencies. A full YAML library is therefore unavailable.

## Decision

Implement a small block-style YAML subset parser (maps, lists, lists of maps, scalars, comments) with size, line and depth limits and a typed AimsError with stable codes. Keep clause structure in a bundled data file (own summaries and evidence keywords). Evaluate rules as pure functions, each command evaluating a documented subset, and take the reference date for SK055-R07 from --today or as_of instead of a clock.

## Consequences

Output is deterministic and testable; flow-style YAML is rejected with exit 2; R07 is skipped when no reference date is given; evidence linking is a keyword heuristic that needs human review; clause data must be re-verified and its date updated.
