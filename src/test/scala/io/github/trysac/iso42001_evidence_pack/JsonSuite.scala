package io.github.trysac.iso42001_evidence_pack

class JsonSuite extends munit.ScalaCheckSuite {
  import org.scalacheck.Prop.forAll

  private val bs: String = 92.toChar.toString

  test("renders nested values with two-space indentation") {
    val json = Json.obj(
      "a" -> Json.str("x"),
      "b" -> Json.arr(Seq(Json.str("y"))),
      "c" -> Json.arr(Nil),
      "d" -> Json.obj(),
    )
    val expected = List(
      "{",
      "  \"a\": \"x\",",
      "  \"b\": [",
      "    \"y\"",
      "  ],",
      "  \"c\": [],",
      "  \"d\": {}",
      "}",
    )
    assertEquals(Json.render(json), expected.mkString("", "\n", "\n"))
  }

  test("escapes quotes, backslashes and control characters") {
    val input = "a\"b" + bs + "c\n\t\r" + 1.toChar
    val expected =
      "\"a" + bs + "\"b" + bs + bs + "c" + bs + "n" + bs + "t" + bs + "r" + bs + "u0001\"\n"
    assertEquals(Json.render(Json.Str(input)), expected)
  }

  property("a rendered string never contains a raw control character") {
    forAll((s: String) => Json.render(Json.Str(s)).init.forall(_ >= ' '))
  }
}
