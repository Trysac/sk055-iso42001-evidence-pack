# iso42001-evidence-pack

Deterministic Scala CLI (`aimspack`) that builds an ISO/IEC 42001 AI management system pack from an `aims.yaml`: scope, AI policy and an evidence register mapped to clauses, with gaps.

Not legal advice. Clause data last verified 2026-12-03 (re-check before each delivery). It does not certify conformity and does not replace a certification audit; findings and gaps need a human review. Only own summaries of the clause structure are included, never the text of the standard.

## Install

Requires JDK 21 and sbt.

```sh
sbt compile
```

The free skill in `skill/iso42001-evidence-pack/` works without building anything: `sh scripts/gaps.sh aims.yaml`.

## Usage

```sh
sbt "run scope aims.yaml --format md"
```

With an `aims.yaml` holding `organization: Example Co` and a `scope.boundaries` entry, the output is:

```text
# AI management system scope

> Not legal advice. This pack does not certify conformity to ISO/IEC 42001; it needs human review and a certification body.

Regulation data last verified: 2026-12-03 (clauses_verified: 2026-12-03)

## Organization

Example Co

## Boundaries

Support product AI features

## Context

(not stated)

## Interested parties

- (none)

## AI systems

- (none)

## Findings

- SK055-R03 (ai_systems): No inventory of AI systems is listed.
```

Commands: `scope`, `policy`, `register --today DATE [--repo DIR]` (`--today` is required for R07) and `rules`; all take `--format json|md`. See `docs/usage.md` and `docs/rules.md`.

## Exit codes

- `0`: no findings and no gaps.
- `1`: findings or gaps.
- `2`: usage or input error (bad flag, unreadable or invalid YAML).
