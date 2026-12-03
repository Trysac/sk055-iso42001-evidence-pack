package io.github.trysac.iso42001_evidence_pack

import java.time.LocalDate

class RulesSuite extends munit.FunSuite {

  private def aims(xs: String*): Map[String, Any] = Yaml.parse(xs.mkString("\n"))
  private val full = Yaml.parse(TestSupport.fixture("aims-complete.yaml"))
  private val data = Clauses.load()
  private val ref = LocalDate.of(2026, 12, 3)
  private def ids(fs: List[Finding]): List[String] = fs.map(_.rule)

  test("SK055-R01 scope without boundaries: positive, blank and negative") {
    assertEquals(
      ids(Rules.scope(aims("scope:", "  context: c", "ai_systems:", "  - a"))),
      List("SK055-R01"),
    )
    assertEquals(
      ids(Rules.scope(aims("scope:", "  boundaries:", "ai_systems:", "  - a"))),
      List("SK055-R01"),
    )
    assertEquals(Rules.scope(full), Nil)
  }

  test("SK055-R02 policy without management commitment: positive and negative") {
    assertEquals(ids(Rules.policy(aims("review:", "  plan: p"))), List("SK055-R02"))
    assertEquals(Rules.policy(full), Nil)
  }

  test("SK055-R03 no inventory of AI systems: positive and negative") {
    assertEquals(ids(Rules.scope(aims("scope:", "  boundaries: b"))), List("SK055-R03"))
    assertEquals(
      ids(Rules.scope(aims("scope:", "  boundaries: b", "ai_systems:"))),
      List("SK055-R03"),
    )
    assert(!ids(Rules.scope(full)).contains("SK055-R03"))
  }

  test("SK055-R04 no risk assessment: positive and negative") {
    val owned = Seq("controls:", "  - id: C", "    owner: Me")
    assertEquals(
      ids(Rules.register(aims(Seq("organization: X") ++ owned*), data, ref)),
      List("SK055-R04"),
    )
    assertEquals(Rules.register(full, data, ref), Nil)
    assertEquals(Rules.register(aims(Seq("risk_assessment: yes") ++ owned*), data, ref), Nil)
  }

  test("SK055-R05 empty or missing controls list is reported") {
    val found = Rules.register(aims("risk_assessment: yes"), data, ref)
    assertEquals(ids(found), List("SK055-R05"))
    assertEquals(found.head.location, "controls")
    assertEquals(
      ids(Rules.register(aims("risk_assessment: yes", "controls:"), data, ref)),
      List("SK055-R05"),
    )
  }

  test("SK055-R05 control without an owner: positive and negative") {
    val found = Rules.register(
      aims(
        "risk_assessment: yes",
        "controls:",
        "  - id: C-1",
        "  - owner: Someone",
        "    name: x",
        "  - plain",
      ),
      data,
      ref,
    )
    assertEquals(ids(found), List("SK055-R05", "SK055-R05"))
    assertEquals(found.head.message, "Control C-1 has no owner.")
    assertEquals(found(1).location, "controls[2]")
    assert(!ids(Rules.register(full, data, ref)).contains("SK055-R05"))
  }

  test("SK055-R06 no review plan: positive and negative") {
    assertEquals(
      ids(Rules.policy(aims("policy:", "  management_commitment: c"))),
      List("SK055-R06"),
    )
    assert(!ids(Rules.policy(full)).contains("SK055-R06"))
  }

  test("SK055-R07 stale clause data: 180 days is fresh, 181 is stale") {
    assertEquals(data.verified, LocalDate.of(2026, 12, 3))
    assertEquals(Rules.register(full, data, LocalDate.of(2027, 6, 1)), Nil)
    assertEquals(ids(Rules.register(full, data, LocalDate.of(2027, 6, 2))), List("SK055-R07"))
    assertEquals(ids(Rules.register(full, data, LocalDate.of(2026, 1, 1))), List("SK055-R07"))
  }

  test("the rule list names every rule id") {
    assertEquals(Rules.all.map(_.id), (1 to 7).map(n => s"SK055-R0$n").toList)
  }

  test("bundled clause data has the full structure") {
    assertEquals(data.clauses.size, 27)
    assertEquals(data.clauses.map(_.id).distinct.size, 27)
    assertEquals(data.clauses.head.id, "4.1")
    assertEquals(data.clauses.last.id, "10.2")
    assert(data.clauses.forall(_.keywords.nonEmpty))
  }

  for (
    (label, source) <- Seq(
      "missing date" -> "clauses:\n  - id: 1",
      "bad date" -> "clauses_verified: nope\nclauses:\n  - id: 1",
      "no clauses" -> "clauses_verified: 2026-12-03",
      "missing field" -> "clauses_verified: 2026-12-03\nclauses:\n  - id: 1",
    )
  )
    test(s"clause data parser rejects: $label") {
      assertEquals(intercept[AimsError](Clauses.parse(source)).code, "invalid_data")
    }

  test("clause data parser reads a clause without keywords") {
    val parsed = Clauses.parse(
      "clauses_verified: 2026-12-03\nclauses:\n  - id: 1\n    title: t\n    summary: s\n    owner_role: o\n",
    )
    assertEquals(parsed.clauses, List(Clause("1", "t", "s", "o", Nil)))
  }
}
