package io.github.trysac.iso42001_evidence_pack

/** Minimal JSON value tree with a deterministic renderer. */
sealed trait Json

/** Constructors and renderer for [[Json]]. */
object Json {

  /** A JSON string. */
  final case class Str(value: String) extends Json

  /** A JSON array. */
  final case class Arr(items: Seq[Json]) extends Json

  /** A JSON object; field order is preserved. */
  final case class Obj(fields: Seq[(String, Json)]) extends Json

  /** Builds a string value. */
  def str(value: String): Json = Str(value)

  /** Builds an array value. */
  def arr(items: Seq[Json]): Json = Arr(items)

  /** Builds an object value. */
  def obj(fields: (String, Json)*): Json = Obj(fields)

  /** Renders `json` with two-space indentation and a trailing newline. */
  def render(json: Json): String = go(json, 0) + "\n"

  private val Bs: Char = 92.toChar

  private def pad(level: Int): String = "  " * level

  private def go(json: Json, level: Int): String =
    json match {
      case Str(value)                  => quote(value)
      case Arr(items) if items.isEmpty => "[]"
      case Arr(items)                  =>
        items
          .map(item => pad(level + 1) + go(item, level + 1))
          .mkString("[\n", ",\n", "\n" + pad(level) + "]")
      case Obj(fields) if fields.isEmpty => "{}"
      case Obj(fields)                   =>
        fields
          .map { case (key, value) => pad(level + 1) + quote(key) + ": " + go(value, level + 1) }
          .mkString("{\n", ",\n", "\n" + pad(level) + "}")
    }

  private def quote(value: String): String = {
    val sb = new StringBuilder
    sb.append('"')
    value.foreach { c =>
      val piece = c.toInt match {
        case 34          => Bs.toString + '"'
        case 92          => Bs.toString + Bs
        case 10          => Bs.toString + "n"
        case 13          => Bs.toString + "r"
        case 9           => Bs.toString + "t"
        case n if n < 32 => Bs.toString + "u" + "%04x".format(n)
        case _           => c.toString
      }
      sb.append(piece)
    }
    sb.append('"').toString
  }
}
