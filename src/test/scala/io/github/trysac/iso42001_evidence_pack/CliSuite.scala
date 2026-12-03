package io.github.trysac.iso42001_evidence_pack

import TestSupport.*

class CliSuite extends munit.FunSuite {

  private val complete = Dir + "aims-complete.yaml"
  private val small = Dir + "clauses-small.yaml"
  private val repo = Dir + "repo"
  private val data = Clauses.load()
  private val D = "2026-12-03"

  private def ids(out: String): List[String] =
    (1 to 7).map(n => s"SK055-R0$n").filter(id => out.contains(id)).toList

  test("scope on a complete file has no findings and carries the notice and date") {
    val (code, out, err) = run("scope", complete)
    assertEquals(code, 0)
    assertEquals(ids(out), Nil)
    assert(out.contains("Not legal advice."))
    assert(out.contains("2026-12-03"))
    assertEquals(err, "")
  }

  test("SK055-R01 scope without boundaries") {
    val (code, out, _) = run("scope", yaml("scope:", "  context: c", "ai_systems:", "  - name: a"))
    assertEquals(code, 1)
    assertEquals(ids(out), List("SK055-R01"))
  }

  test("SK055-R03 no inventory of AI systems") {
    val (code, out, _) = run("scope", yaml("scope:", "  boundaries: b"))
    assertEquals(code, 1)
    assertEquals(ids(out), List("SK055-R03"))
  }

  test("policy on a complete file has no findings and covers every clause") {
    val (code, out, _) = run("policy", complete)
    assertEquals(code, 0)
    assert(data.clauses.forall(c => out.contains("\"clause\": \"" + c.id + "\"")))
    assert(out.contains("Not legal advice."))
  }

  test("SK055-R02 policy without management commitment") {
    val (code, out, _) = run("policy", yaml("review:", "  plan: p"))
    assertEquals(code, 1)
    assertEquals(ids(out), List("SK055-R02"))
  }

  test("SK055-R06 no review plan") {
    val (code, out, _) = run("policy", yaml("policy:", "  management_commitment: c"))
    assertEquals(code, 1)
    assertEquals(ids(out), List("SK055-R06"))
  }

  test("register links evidence and exits 0 when nothing is missing") {
    val (code, out, _) = run("register", complete, "--clauses", small, "--repo", repo, "--today", D)
    assertEquals(code, 0)
    assert(out.contains("docs/ai-policy.md"))
    assert(out.contains("docs/risk-assessment.md"))
    assert(out.contains("\"status\": \"evidenced\""))
    assert(out.contains("\"gaps\": []"))
    assertEquals(ids(out), Nil)
  }

  test("register covers every clause and reports gaps without a repo") {
    val (code, out, _) = run("register", complete, "--today", D)
    assertEquals(code, 1)
    assert(data.clauses.forall(c => out.contains("\"clause\": \"" + c.id + "\"")))
    assert(out.contains("\"status\": \"gap\""))
    assert(out.contains("Not legal advice."))
  }

  test("every gap has a proposed owner, and owners can be overridden") {
    val (code, out, _) = run(
      "register",
      yaml("owners:", "  5.2: Policy Owner", "risk_assessment: yes"),
      "--clauses",
      small,
      "--today",
      D,
    )
    assertEquals(code, 1)
    assert(out.contains("\"proposed_owner\": \"Policy Owner\""))
    assert(out.contains("\"proposed_owner\": \"Risk lead\""))
    assert(out.contains("\"review_date\": \"to be scheduled\""))
  }

  private val owned = Seq("controls:", "  - id: C-1", "    owner: Me")

  test("declared evidence that exists under --repo is linked to its clause") {
    val aims = yaml(
      "risk_assessment: yes",
      "evidence:",
      "  - clause: 5.2",
      "    path: docs/ai-policy.md",
    )
    val (_, out, _) = run("register", aims, "--clauses", small, "--repo", repo, "--today", D)
    assert(out.contains("docs/ai-policy.md"))
    assert(out.contains("\"unverified_evidence\": []"))
  }

  test("declared evidence that does not exist is unverified and the clause stays a gap") {
    val nomatch = yaml(
      "clauses_verified: 2026-12-03",
      "clauses:",
      "  - id: 9.9",
      "    title: t",
      "    summary: s",
      "    owner_role: o",
      "    keywords: zzzzqq",
    )
    for (path <- Seq("docs/made-up.md", "../outside.md", "/etc/passwd")) {
      val aims = yaml(
        Seq("risk_assessment: yes", "evidence:", "  - clause: 9.9", s"    path: $path") ++ owned*,
      )
      val (code, out, _) = run("register", aims, "--clauses", nomatch, "--repo", repo, "--today", D)
      assertEquals(code, 1, path)
      assert(out.contains("\"status\": \"unverified\""), path)
      assert(out.contains("\"unverified_evidence\": [\n"), path)
      assert(out.contains("\"" + path + "\""), path)
      assert(!out.contains("\"gaps\": []"), path)
    }
  }

  test("declared evidence without --repo cannot be verified") {
    val aims = yaml("risk_assessment: yes", "evidence:", "  - clause: 5.2", "    path: docs/x.md")
    val (code, out, _) = run("register", aims, "--clauses", small, "--today", D)
    assertEquals(code, 1)
    assert(out.contains("\"status\": \"unverified\""))
  }

  test("SK055-R04 no risk assessment") {
    val (code, out, _) =
      run("register", yaml(Seq("organization: X") ++ owned*), "--clauses", small, "--today", D)
    assertEquals(code, 1)
    assertEquals(ids(out), List("SK055-R04"))
  }

  test("SK055-R05 control without an owner") {
    val aims = yaml("risk_assessment: yes", "controls:", "  - id: C-9")
    val (code, out, _) = run("register", aims, "--clauses", small, "--today", D)
    assertEquals(code, 1)
    assertEquals(ids(out), List("SK055-R05"))
  }

  test("SK055-R05 empty controls list is reported") {
    val (code, out, _) =
      run("register", yaml("risk_assessment: yes"), "--clauses", small, "--today", D)
    assertEquals(code, 1)
    assertEquals(ids(out), List("SK055-R05"))
    assert(out.contains("No controls are listed"))
  }

  test("register without --today is a usage error") {
    val (code, out, err) = run("register", complete, "--clauses", small, "--repo", repo)
    assertEquals(code, 2)
    assertEquals(out, "")
    assert(err.startsWith("error[usage]"), err)
  }

  test("SK055-R07 expired clause data, by flag, ignoring as_of, and by an old data file") {
    val (fresh, freshOut, _) =
      run("register", complete, "--clauses", small, "--repo", repo, "--today", "2027-06-01")
    assertEquals(fresh, 0)
    assertEquals(ids(freshOut), Nil)
    val (code, out, _) =
      run("register", complete, "--clauses", small, "--repo", repo, "--today", "2027-06-02")
    assertEquals(code, 1)
    assertEquals(ids(out), List("SK055-R07"))
    val (asOfCode, asOfOut, _) = run(
      "register",
      yaml(Seq("as_of: 2026-12-03", "risk_assessment: yes") ++ owned*),
      "--clauses",
      small,
      "--repo",
      repo,
      "--today",
      "2027-06-02",
    )
    assertEquals(asOfCode, 1)
    assertEquals(ids(asOfOut), List("SK055-R07"))
    val (earlyCode, earlyOut, _) =
      run("register", complete, "--clauses", small, "--repo", repo, "--today", "2026-01-01")
    assertEquals(earlyCode, 1)
    assertEquals(ids(earlyOut), List("SK055-R07"))
    val old = yaml(
      "clauses_verified: 2025-01-01",
      "clauses:",
      "  - id: 5.2",
      "    title: t",
      "    summary: s",
      "    owner_role: o",
      "    keywords: policy",
    )
    val (oldCode, oldOut, _) =
      run("register", complete, "--clauses", old, "--repo", repo, "--today", D)
    assertEquals(oldCode, 1)
    assertEquals(ids(oldOut), List("SK055-R07"))
  }

  test("scope markdown matches the README example") {
    val file =
      yaml("organization: Example Co", "scope:", "  boundaries: Support product AI features")
    val (code, out, _) = run("scope", file, "--format", "md")
    val expected = List(
      "# AI management system scope",
      "",
      "> Not legal advice. This pack does not certify conformity to ISO/IEC 42001; it needs human review and a certification body.",
      "",
      "Regulation data last verified: 2026-12-03 (clauses_verified: 2026-12-03)",
      "",
      "## Organization",
      "",
      "Example Co",
      "",
      "## Boundaries",
      "",
      "Support product AI features",
      "",
      "## Context",
      "",
      "(not stated)",
      "",
      "## Interested parties",
      "",
      "- (none)",
      "",
      "## AI systems",
      "",
      "- (none)",
      "",
      "## Findings",
      "",
      "- SK055-R03 (ai_systems): No inventory of AI systems is listed.",
    )
    assertEquals(code, 1)
    assertEquals(out, expected.mkString("", "\n", "\n"))
  }

  test("markdown output of policy, register and rules") {
    val (_, policy, _) = run("policy", complete, "--format", "md")
    assert(policy.startsWith("# AI policy of Example Co"))
    assert(policy.contains("## Clause coverage"))
    assert(policy.contains("No findings."))
    val (_, reg, _) = run("register", complete, "--clauses", small, "--format", "md", "--today", D)
    assert(reg.contains("| Clause | Title | Status | Owner | Evidence |"))
    assert(reg.contains("## Gaps"))
    val (_, full, _) =
      run("register", complete, "--clauses", small, "--repo", repo, "--format", "md", "--today", D)
    assert(full.contains("No gaps."))
    val (code, rules, _) = run("rules", "--format", "md")
    assertEquals(code, 0)
    assert(
      rules.contains(
        "- SK055-R07: Clause data not verified in the last 180 days (command: register)",
      ),
    )
  }

  test("rules lists every rule id in JSON") {
    val (code, out, _) = run("rules")
    assertEquals(code, 0)
    assertEquals(ids(out), (1 to 7).map(n => s"SK055-R0$n").toList)
    assert(out.contains("Not legal advice."))
  }

  test("output is byte-identical across two runs") {
    val commands = List(
      Seq("scope", complete),
      Seq("policy", complete, "--format", "md"),
      Seq("register", complete, "--repo", repo, "--today", D),
      Seq("register", complete, "--repo", repo, "--format", "md", "--today", D),
      Seq("rules"),
    )
    for (args <- commands) assertEquals(run(args*), run(args*))
  }

  test("help exits 0") {
    val (code, out, _) = run("--help")
    assertEquals(code, 0)
    assert(out.contains("aimspack"))
  }

  test("invalid YAML exits 2") {
    val (code, out, err) = run("scope", Dir + "aims-invalid.yaml")
    assertEquals(code, 2)
    assertEquals(out, "")
    assert(err.contains("invalid_yaml"))
  }

  test("usage errors exit 2") {
    val cases = List(
      Seq(),
      Seq("frobnicate"),
      Seq("scope"),
      Seq("scope", complete, "--bogus"),
      Seq("scope", complete, "--format"),
      Seq("scope", complete, "--format", "xml"),
      Seq("scope", complete, complete),
      Seq("rules", complete),
      Seq("scope", "no-such-file.yaml"),
      Seq("register", complete, "--today", "yesterday"),
      Seq("register", complete, "--repo", "no-such-directory", "--today", D),
      Seq("register", complete, "--clauses", Dir + "aims-invalid.yaml", "--today", D),
      Seq("register", complete, "--clauses", yaml("clauses_verified: x"), "--today", D),
      Seq("register", complete),
    )
    for (args <- cases) {
      val (code, out, err) = run(args*)
      assertEquals(code, 2, args.mkString(" "))
      assertEquals(out, "")
      assert(err.startsWith("error["), err)
    }
  }

  test("an oversized input file exits 2") {
    val (code, _, err) = run("scope", temp("#" * (Yaml.MaxChars + 1)))
    assertEquals(code, 2)
    assert(err.contains("input_too_large"))
  }

  test("a missing file reports an io error") {
    val (code, _, err) = run("policy", "no-such-file.yaml")
    assertEquals(code, 2)
    assert(err.contains("error[io]"))
  }

  test("empty aims file reports the findings of every command") {
    val file = Dir + "aims-empty.yaml"
    assertEquals(ids(run("scope", file)._2), List("SK055-R01", "SK055-R03"))
    assertEquals(ids(run("policy", file)._2), List("SK055-R02", "SK055-R06"))
    assertEquals(run("register", file, "--today", D)._1, 1)
  }
}
