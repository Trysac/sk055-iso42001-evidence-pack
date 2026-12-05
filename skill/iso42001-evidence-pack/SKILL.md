---
name: iso42001-evidence-pack
description: "Build an ISO/IEC 42001 AI management system pack: scope, AI policy and an evidence register mapped to clauses, with gaps. Not legal or certification advice; clause data carries a verification date. Use when drafting an ISO/IEC 42001 AI policy, scope or evidence register."
metadata:
  version: "1.0.0"
---

# ISO/IEC 42001 evidence pack (Lite)

Not legal advice. Clause data last verified 2026-12-03; re-check before each delivery. This skill does not certify conformity: it structures what the team already does and lists what a human must review.

## When to use

- "We need an AI policy according to ISO 42001."
- "Define the scope of the AI management system."
- "What evidence do I have for clause 6?"
- "Prepare the AI risk register."
- An `aims.yaml` file is present.

## When NOT to use

- A certification decision or audit opinion: the pack prepares evidence; a certification body decides.
- EU AI Act risk classification: use eu-ai-act-classification-dossier.
- Mapping to the NIST AI RMF for a customer questionnaire: use nist-ai-rmf-control-map.
- SOC 2 trust criteria: use soc2-evidence-map.
- Writing the team rules for AI-assisted coding: use ai-usage-policy-provenance.

## Agent flow

1. Collect context, interested parties and AI systems into `aims.yaml` (see `references/aims-yaml.md`).
2. Run `sh scripts/gaps.sh aims.yaml` and read each `file:line: RULE message` line.
3. Draft the scope and the AI policy from the file, using `references/clause-structure.md` for the clause headings.
4. List evidence the team already has next to each clause; mark clauses without evidence as gaps.
5. Propose an owner and a review date for every gap.
6. Cite the verification date above and remind the user this is not certification advice.

## Scripts

`scripts/gaps.sh` uses only grep-free POSIX sh and awk, reads only the file you pass, and exits 0 (no findings), 1 (findings) or 2 (usage error). It checks SK055-R01 (scope boundaries), R02 (management commitment), R03 (AI system inventory), R04 (risk assessment) and R06 (review plan).

## Limits

No audit, no certification, no text of the standard: only structure and own summaries.
