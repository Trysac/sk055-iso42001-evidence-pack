# Usage

Not legal advice. Clause data last verified 2026-12-03. The tool reads only the files you name (and the `--repo` tree, read-only), never uses the network or the environment, and never runs analysed code.

## Commands

| Command | What it does | Rules |
|---|---|---|
| `aimspack scope <aims.yaml>` | Scope statement: organization, boundaries, context, parties, AI systems | SK055-R01, R03 |
| `aimspack policy <aims.yaml>` | AI policy covering every clause, with commitment, objectives and review | SK055-R02, R06 |
| `aimspack register <aims.yaml> --today DATE [--repo DIR]` | Evidence register per clause, gaps with a proposed owner | SK055-R04, R05, R07 |
| `aimspack rules` | Lists the rule ids | none |

Run from the repository with `sbt "run <command> ..."`.

## Flags

- `--format json|md`: output format, default `json`.
- `--repo DIR`: link evidence files by keyword (register only). At most 5000 files, depth 8, `.git`, `node_modules` and `target` skipped, symbolic links ignored.
- `--today YYYY-MM-DD`: required for `register`; the reference date for SK055-R07 (the tool reads no clock). Without it the command exits 2. The `as_of` field of aims.yaml is ignored. A date before the clause verification date is also an R07 finding.
- Evidence paths declared in `aims.yaml` count only when they are relative, have no `..` segment and exist in the `--repo` scan; otherwise they are listed as `unverified_evidence` and the clause stays a gap.
- SK055-R05 is also raised when `controls` is missing or empty; the clause owner role is only a proposed owner.
- `--clauses FILE`: use another clause data file instead of the bundled one.

## aims.yaml

A YAML subset: block maps and lists, plain or quoted scalars, `#` comments; no flow style, anchors or tabs. Limits: 1,000,000 characters, 20,000 lines, depth 16.

```yaml
organization: Example Co
as_of: 2026-12-10
scope:
  boundaries: What is in and out of scope
interested_parties:
  - Customers
ai_systems:
  - name: Ticket triage model
policy:
  management_commitment: Top management commits to the policy.
risk_assessment:
  method: Yearly workshop
controls:
  - id: C-01
    owner: Head of Engineering
review:
  plan: Quarterly management review
  next_date: 2027-03-01
owners:
  5.2: Policy owner
evidence:
  - clause: 5.2
    path: docs/ai-policy.md
```

## Output

JSON: `scope`, `policy` or `register[]` and `gaps[]`, plus `findings[]`, `clauses_verified`, `regulation_verified` and `notice`. Output is byte-identical for the same input.

## Exit codes

`0` no findings and no gaps, `1` findings or gaps, `2` usage error (message `error[code]: ...` on stderr).
