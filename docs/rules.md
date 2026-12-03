# Rules

Not legal advice. Clause data last verified 2026-12-03. Every rule is a heuristic over the fields of aims.yaml: it checks that something is stated, not that it is true or adequate. A human review is always needed.

## SK055-R01

- What: the scope states no boundaries (`scope.boundaries` missing or blank).
- Why: the scope must say what is in and out of the AI management system.
- Fix: write `scope.boundaries` naming the AI systems, units and locations covered.
- Caveat: any non-blank text satisfies the rule.

## SK055-R02

- What: the policy has no management commitment (`policy.management_commitment`).
- Why: the policy is set by top management.
- Fix: add a commitment statement signed off by top management.
- Caveat: the text is not judged.

## SK055-R03

- What: no inventory of AI systems (`ai_systems` empty or missing).
- Why: scope, risk and impact work all start from the list of systems.
- Fix: list every AI system you build or use, with a purpose.
- Caveat: completeness of the list is not checked.

## SK055-R04

- What: no AI risk assessment recorded (`risk_assessment` empty or missing).
- Why: risk assessment drives treatment and controls.
- Fix: describe the method and where results are kept.
- Caveat: the method is not evaluated.

## SK055-R05

- What: a control in `controls` has no `owner`.
- Why: each control needs an accountable person or role.
- Fix: add `owner` to the control.
- Caveat: an empty `controls` list raises no finding; the owner name is not validated.

## SK055-R06

- What: no review plan (`review.plan`).
- Why: the system is reviewed at planned intervals.
- Fix: state who reviews, how often and propose `review.next_date`.
- Caveat: the interval is not checked.

## SK055-R07

- What: the clause data was verified more than 180 days before the reference date.
- Why: clause structure and wording of requirements change; stale data misleads.
- Fix: re-verify the data against the current standard and update `clauses_verified`.
- Caveat: needs `--today` or `as_of`; exactly 180 days is still fresh.
