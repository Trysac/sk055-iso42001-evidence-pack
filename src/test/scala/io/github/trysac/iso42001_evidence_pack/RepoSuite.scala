package io.github.trysac.iso42001_evidence_pack

import java.nio.file.{Files, Path}

class RepoSuite extends munit.FunSuite {

  test("scan lists the fixture files sorted") {
    assertEquals(
      Repo.scan(Path.of(TestSupport.Dir + "repo")),
      List("docs/ai-policy.md", "docs/risk-assessment.md"),
    )
  }

  test("scan skips tool and dependency directories") {
    val root = Files.createTempDirectory("repo")
    for (dir <- List(".git", "node_modules", "src")) Files.createDirectories(root.resolve(dir))
    for (file <- List(".git/config", "node_modules/policy.md", "src/policy.md"))
      Files.writeString(root.resolve(file), "inert")
    assertEquals(Repo.scan(root), List("src/policy.md"))
  }

  test("scan rejects a missing directory") {
    val error = intercept[AimsError](Repo.scan(Path.of("no-such-directory")))
    assertEquals(error.code, "invalid_repo")
  }

  test("link matches keywords case-insensitively and caps the evidence") {
    val files = (1 to 8).map(n => s"docs/Policy-$n.md").toList :+ "docs/other.md"
    assertEquals(Repo.link(files, List("policy")).size, Repo.MaxEvidence)
    assertEquals(Repo.link(files, List("other")), List("docs/other.md"))
    assertEquals(Repo.link(files, Nil), Nil)
    assertEquals(Repo.link(files, List("missing")), Nil)
  }
}
