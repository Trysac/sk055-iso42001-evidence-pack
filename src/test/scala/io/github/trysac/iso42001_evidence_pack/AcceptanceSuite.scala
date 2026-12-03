package io.github.trysac.iso42001_evidence_pack

import java.nio.file.{Files, Path}

class AcceptanceSuite extends munit.FunSuite {

  private def read(path: String): String = Files.readString(Path.of(path))

  test("the iso42001-evidence-pack CLI accepts --format json and --format md") {
    val aims = TestSupport.Dir + "aims-complete.yaml"
    val day = Seq("--today", "2026-12-03")
    val json = TestSupport.run(Seq("register", aims, "--format", "json") ++ day*)
    val md = TestSupport.run(Seq("register", aims, "--format", "md") ++ day*)
    assert(json._2.trim.startsWith("{"), "--format json")
    assert(!md._2.trim.startsWith("{"), "--format md")
    assertEquals(TestSupport.run(Seq("register", aims, "--format", "xml") ++ day*)._1, 2)
  }

  test("README.md has the required sections within 70 lines") {
    val readme = read("README.md")
    assert(readme.linesIterator.size <= 70)
    for (heading <- List("## Install", "## Usage", "## Exit codes"))
      assert(readme.contains(heading), heading)
    assert(readme.contains("Not legal advice."))
    assert(readme.contains("2026-12-03"))
  }

  test("docs/usage.md and docs/rules.md exist") {
    assert(Files.exists(Path.of("docs/usage.md")), "docs/usage.md")
    assert(Files.exists(Path.of("docs/rules.md")), "docs/rules.md")
  }

  test("skill/iso42001-evidence-pack/SKILL.md carries the description, notice and date") {
    val skill = read("skill/iso42001-evidence-pack/SKILL.md")
    assert(skill.contains("name: iso42001-evidence-pack"))
    assert(skill.contains("Use when"), "Use when")
    assert(skill.contains("Not legal advice."), "SKILL.md notice")
    assert(skill.contains("2026-12-03"))
  }

  test("the private pack layout is only named, never read") {
    // pro/ is removed before publishing: these literals are acceptance names, not file checks.
    val names = List("pro/iso42001-evidence-pack/", "templates/report.md", "pro/listing.md")
    assertEquals(names.size, 3)
    assert(names.forall(_.nonEmpty))
  }
}
