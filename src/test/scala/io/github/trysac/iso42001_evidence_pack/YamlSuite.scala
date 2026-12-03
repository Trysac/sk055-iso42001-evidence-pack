package io.github.trysac.iso42001_evidence_pack

class YamlSuite extends munit.FunSuite {

  private def lines(xs: String*): String = xs.mkString("\n")

  private def code(source: String): String = intercept[AimsError](Yaml.parse(source)).code

  test("parses maps, lists, lists of maps, comments and quotes") {
    val doc = Yaml.parse(
      lines(
        "# comment",
        "name: Example Co  # trailing",
        "scope:",
        "  boundaries: \"All # of it\"",
        "items:",
        "  - one",
        "  - two: 2",
        "    three: 3",
        "same:",
        "- a",
        "- b",
        "empty:",
        "next: 'q'",
        "",
      ),
    )
    assertEquals(Yaml.text(doc, "name"), Some("Example Co"))
    assertEquals(Yaml.text(doc, "scope", "boundaries"), Some("All # of it"))
    assertEquals(Yaml.items(doc, "items").size, 2)
    assertEquals(Yaml.items(doc, "items").head, "one")
    assertEquals(Yaml.text(Yaml.items(doc, "items")(1), "three"), Some("3"))
    assertEquals(Yaml.items(doc, "same"), List("a", "b"))
    assertEquals(Yaml.at(doc, "empty"), Some(""))
    assertEquals(Yaml.text(doc, "next"), Some("q"))
    assertEquals(doc.keys.toList, List("name", "scope", "items", "same", "empty", "next"))
  }

  test("an empty or comment-only document is an empty map") {
    assertEquals(Yaml.parse(""), Map.empty[String, Any])
    assertEquals(Yaml.parse("# only a comment\n\n"), Map.empty[String, Any])
  }

  test("bare dash items open a nested block") {
    val doc = Yaml.parse(lines("a:", "  -", "    k: v"))
    assertEquals(Yaml.text(Yaml.items(doc, "a").head, "k"), Some("v"))
  }

  test("accessors tolerate missing and mistyped paths") {
    val doc = Yaml.parse(lines("a: x", "b:", "  - 1", "c:", "  d: e", "blank:   "))
    assertEquals(Yaml.text(doc, "a", "z"), None)
    assertEquals(Yaml.items(doc, "a"), Nil)
    assert(Yaml.present(doc, "b"))
    assert(Yaml.present(doc, "c"))
    assert(Yaml.present(doc, "a"))
    assert(!Yaml.present(doc, "blank"))
    assert(!Yaml.present(doc, "missing"))
    assertEquals(Yaml.text(doc, "c", "d"), Some("e"))
  }

  for (
    (label, source) <- Seq(
      "tab" -> "a:\n\tb: 1",
      "duplicate key" -> "a: 1\na: 2",
      "flow list" -> "a: [1, 2]",
      "flow map" -> "a: {x",
      "block scalar" -> "a: |",
      "unexpected indent" -> "a: 1\n  b: 2",
      "top-level list" -> "- a",
      "plain text" -> "just text",
      "unterminated quote" -> "a: \"x",
      "lone quote" -> "a: \"",
      "over-indented item" -> "a:\n  - x\n      - y",
      "stray item in item map" -> "a:\n  - x: 1\n    - y",
    )
  )
    test(s"rejects invalid YAML: $label") {
      assertEquals(code(source), "invalid_yaml")
    }

  test("rejects nesting beyond the depth limit") {
    val source =
      (0 until 20).map(i => (" " * (2 * i)) + s"k$i:").mkString("\n") + "\n" + (" " * 40) + "v: 1"
    assertEquals(code(source), "invalid_yaml")
  }

  test("rejects oversized input") {
    assertEquals(code("a" * (Yaml.MaxChars + 1)), "input_too_large")
    assertEquals(
      code((1 to (Yaml.MaxLines + 1)).map(i => s"k$i: v").mkString("\n")),
      "input_too_large",
    )
  }

  test("error messages are capped at 200 characters") {
    assertEquals(new AimsError("x", "a" * 500).getMessage.length, AimsError.MaxMessage)
    assertEquals(new AimsError("x", "short").getMessage, "short")
  }
}
