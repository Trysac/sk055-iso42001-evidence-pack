package io.github.trysac.iso42001_evidence_pack

import scala.annotation.tailrec
import scala.collection.immutable.ListMap

/** Parser for the small YAML subset used by `aims.yaml` and the clause data, plus path accessors.
  *
  * Supported: block maps, block lists (also at the key's indentation), lists of maps, scalars
  * (plain or quoted) and `#` comments. Flow style, block scalars, anchors and tabs are rejected
  * with an [[AimsError]].
  */
object Yaml {

  /** Maximum accepted input length in characters. */
  val MaxChars: Int = 1000000

  /** Maximum nesting depth. */
  val MaxDepth: Int = 16

  /** Maximum number of significant lines. */
  val MaxLines: Int = 20000

  private final case class Line(indent: Int, text: String, no: Int)

  private val KeyValue = "^([A-Za-z0-9_.-]+):(?: +(.*))?$".r

  /** Parses `source` into an ordered map.
    *
    * @throws AimsError
    *   with code `invalid_yaml` or `input_too_large`
    */
  def parse(source: String): Map[String, Any] = {
    if (source.length > MaxChars) throw new AimsError("input_too_large", "YAML input is too large")
    val lines = source.linesIterator.zipWithIndex.flatMap { case (raw, index) =>
      val leading = raw.takeWhile(c => c == ' ' || c == '\t')
      if (leading.contains('\t')) throw invalid(index + 1, "tab indentation is not allowed")
      val trimmed = raw.strip()
      if (trimmed.isEmpty || trimmed.startsWith("#")) None
      else Some(Line(leading.length, stripComment(trimmed), index + 1))
    }.toVector
    if (lines.size > MaxLines)
      throw new AimsError("input_too_large", "YAML input has too many lines")
    new Parser(lines).document()
  }

  /** Follows `path` through nested maps; `None` when a step is missing or not a map. */
  def at(root: Any, path: String*): Option[Any] =
    path.foldLeft(Option(root)) { (current, key) =>
      current.flatMap {
        case m: Map[?, ?] => m.iterator.collectFirst { case (k, v) if k == key => v }
        case _            => None
      }
    }

  /** The stripped non-blank string at `path`, if any. */
  def text(root: Any, path: String*): Option[String] =
    at(root, path*).collect { case s: String if s.strip().nonEmpty => s.strip() }

  /** The list at `path`, or an empty list. */
  def items(root: Any, path: String*): List[Any] =
    at(root, path*) match {
      case Some(list: List[?]) => list
      case _                   => Nil
    }

  /** True when `path` holds a non-blank string or a non-empty list or map. */
  def present(root: Any, path: String*): Boolean =
    at(root, path*) match {
      case Some(s: String)    => s.strip().nonEmpty
      case Some(l: List[?])   => l.nonEmpty
      case Some(m: Map[?, ?]) => m.nonEmpty
      case _                  => false
    }

  private def invalid(no: Int, message: String): AimsError =
    new AimsError("invalid_yaml", s"line $no: $message")

  private def stripComment(text: String): String = {
    val index = text.indexOf(" #")
    if (index >= 0 && !text.contains("\"") && !text.contains("'")) text.take(index).strip()
    else text
  }

  private def isItem(text: String): Boolean = text == "-" || text.startsWith("- ")

  private def scalar(text: String, no: Int): String =
    text.head match {
      case '"' | '\'' =>
        if (text.length < 2 || !text.endsWith(text.head.toString))
          throw invalid(no, "unterminated quoted string")
        text.substring(1, text.length - 1)
      case '[' | '{' | '|' | '>' | '&' | '*' | '!' => throw invalid(no, "unsupported YAML syntax")
      case _                                       => text
    }

  private final class Parser(lines: Vector[Line]) {

    def document(): Map[String, Any] = mapping(lines, 0, 0, 0)._1

    private def here(ls: Vector[Line], pos: Int): Int = if (pos < ls.size) ls(pos).no else 0

    private def mapping(
        ls: Vector[Line],
        start: Int,
        indent: Int,
        depth: Int,
    ): (Map[String, Any], Int) = {
      if (depth > MaxDepth) throw invalid(here(ls, start), "nesting is too deep")

      @tailrec
      def loop(pos: Int, entries: Vector[(String, Any)]): (Int, Vector[(String, Any)]) =
        if (pos < ls.size && ls(pos).indent == indent && !isItem(ls(pos).text)) {
          val line = ls(pos)
          line.text match {
            case KeyValue(key, rest) =>
              if (entries.exists(_._1 == key)) throw invalid(line.no, "duplicate key")
              val (value, next) =
                if (Option(rest).forall(_.isEmpty)) child(ls, pos + 1, indent, depth)
                else (scalar(rest, line.no), pos + 1)
              loop(next, entries :+ (key -> value))
            case _ => throw invalid(line.no, "expected 'key: value'")
          }
        } else (pos, entries)

      val (end, entries) = loop(start, Vector.empty)
      if (end < ls.size && ls(end).indent >= indent)
        throw invalid(here(ls, end), "unexpected indentation or content")
      (ListMap.from(entries), end)
    }

    private def child(ls: Vector[Line], pos: Int, indent: Int, depth: Int): (Any, Int) =
      if (pos < ls.size && ls(pos).indent > indent) {
        val next = ls(pos)
        if (isItem(next.text)) sequence(ls, pos, next.indent, depth + 1)
        else mapping(ls, pos, next.indent, depth + 1)
      } else if (pos < ls.size && ls(pos).indent == indent && isItem(ls(pos).text)) {
        sequence(ls, pos, indent, depth + 1)
      } else {
        ("", pos)
      }

    private def sequence(
        ls: Vector[Line],
        start: Int,
        indent: Int,
        depth: Int,
    ): (List[Any], Int) = {
      if (depth > MaxDepth) throw invalid(here(ls, start), "nesting is too deep")

      @tailrec
      def loop(pos: Int, items: Vector[Any]): (Int, Vector[Any]) =
        if (pos < ls.size && ls(pos).indent == indent && isItem(ls(pos).text)) {
          val line = ls(pos)
          val rest = line.text.drop(1).strip()
          if (rest.isEmpty) {
            val (value, next) = child(ls, pos + 1, indent, depth)
            loop(next, items :+ value)
          } else if (KeyValue.findFirstIn(rest).isDefined) {
            val patched = ls.updated(pos, Line(indent + 2, rest, line.no))
            val (value, next) = mapping(patched, pos, indent + 2, depth + 1)
            loop(next, items :+ value)
          } else {
            loop(pos + 1, items :+ scalar(rest, line.no))
          }
        } else (pos, items)

      val (end, items) = loop(start, Vector.empty)
      if (end < ls.size && ls(end).indent > indent)
        throw invalid(here(ls, end), "unexpected indentation")
      (items.toList, end)
    }
  }
}
