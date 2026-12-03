# Architecture

## Purpose

`io.github.trysac:iso42001-evidence-pack` is a small, dependency-free Scala 3 library: Build an ISO/IEC 42001 AI management system pack: scope, AI policy and an evidence register mapped to clauses, with gaps. Not legal or certification advice; clause data carries a verification date

## Shape

```text
caller code --> package io.github.trysac.iso42001_evidence_pack (src/main/scala)
                    |
                    +-- objects and functions that are pure; no I/O, no global mutable state
                    +-- private helpers (optional)
```

- **Public API**: every public declaration of the package. `private` and `private[iso42001_evidence_pack]`
  declarations may change without a major version.
- **Errors**: invalid input throws an `IllegalArgumentException` subclass of the library (such as
  `BlankInputException`) documented with `@throws`. The library never prints or exits.
- **Side effects**: none. If a feature needs I/O, accept an `InputStream`, a `Reader` or a small
  trait instead of opening resources, and record the choice in an ADR.

## Quality contract

`scripts/Check.java` is the single definition of the gates; `fabrica.json` tells the factory and CI
how to run it. See [TESTING.md](TESTING.md).

## Decisions

Architecture decisions are recorded in [decisions/](decisions/) as numbered ADRs.
