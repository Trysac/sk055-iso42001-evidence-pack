#!/bin/sh
# gaps.sh: lite gap check for an aims.yaml file (SK055-R01, R02, R03, R04, R06).
# Reads only the file given. Not legal advice. Regulation data verified 2026-12-03.
# Output: file:line: RULE message. Exit 0 no findings, 1 findings, 2 usage error.
if [ "$#" -ne 1 ]; then
  echo "usage: gaps.sh aims.yaml" >&2
  exit 2
fi
file=$1
if [ ! -f "$file" ] || [ ! -r "$file" ]; then
  echo "gaps.sh: cannot read the file" >&2
  exit 2
fi
awk -v file="$file" '
function strip(text) {
  sub(/[ \t]*#.*$/, "", text)
  sub(/^[ \t]+/, "", text)
  sub(/[ \t]+$/, "", text)
  return text
}
function where(name) { return (name in secline) ? secline[name] : 1 }
function report(rule, line, message) {
  printf "%s:%d: %s %s\n", file, line, rule, message
  found = 1
}
{
  lineno++
  text = strip($0)
  if (text == "") next
  top = ($0 ~ /^[^ \t-]/)
  if (top) {
    section = $0
    sub(/:.*$/, "", section)
    secline[section] = lineno
  }
  if (section == "scope" && text ~ /^boundaries:[ \t]*[^ \t]/) boundaries = 1
  if (section == "policy" && text ~ /^management_commitment:[ \t]*[^ \t]/) commitment = 1
  if (section == "review" && text ~ /^plan:[ \t]*[^ \t]/) plan = 1
  if (section == "ai_systems" && text ~ /^-/) systems = 1
  if (section == "risk_assessment" && (!top || text ~ /^risk_assessment:[ \t]*[^ \t]/)) risk = 1
}
END {
  if (!boundaries) report("SK055-R01", where("scope"), "scope states no boundaries")
  if (!commitment) report("SK055-R02", where("policy"), "policy states no management commitment")
  if (!systems) report("SK055-R03", where("ai_systems"), "no inventory of AI systems")
  if (!risk) report("SK055-R04", where("risk_assessment"), "no AI risk assessment")
  if (!plan) report("SK055-R06", where("review"), "no review plan")
  exit found + 0
}
' "$file"
