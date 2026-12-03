package io.github.trysac.iso42001_evidence_pack

import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Locale
import scala.util.Using

/** One clause of the ISO/IEC 42001 structure with an own short summary (never the standard's text).
  */
final case class Clause(
    id: String,
    title: String,
    summary: String,
    ownerRole: String,
    keywords: List[String],
)

/** The clause structure and the date it was last verified. */
final case class ClauseData(verified: LocalDate, clauses: List[Clause])

/** Loader of the clause data (data only, never executed). */
object Clauses {

  /** Classpath location of the bundled clause data. */
  val ResourcePath: String = "/data/clauses.yaml"

  /** Loads the bundled clause data.
    *
    * @throws AimsError
    *   when the data is missing or invalid
    */
  def load(): ClauseData = {
    val stream = Option(getClass.getResourceAsStream(ResourcePath))
      .getOrElse(throw new AimsError("missing_data", "bundled clause data not found"))
    parse(Using.resource(stream)(s => new String(s.readAllBytes(), StandardCharsets.UTF_8)))
  }

  /** Parses clause data from YAML text.
    *
    * @throws AimsError
    *   with code `invalid_data` or `invalid_yaml`
    */
  def parse(source: String): ClauseData = {
    val root = Yaml.parse(source)
    val verified =
      Yaml.text(root, "clauses_verified").getOrElse(throw bad("clauses_verified is missing"))
    val date =
      try LocalDate.parse(verified)
      catch { case _: DateTimeParseException => throw bad("clauses_verified is not a date") }
    val clauses = Yaml.items(root, "clauses").map(item => clause(item))
    if (clauses.isEmpty) throw bad("no clauses listed")
    ClauseData(date, clauses)
  }

  private def bad(message: String): AimsError = new AimsError("invalid_data", message)

  private def clause(item: Any): Clause = {
    def field(name: String): String =
      Yaml.text(item, name).getOrElse(throw bad(s"clause field $name is missing"))
    val keywords = Yaml
      .text(item, "keywords")
      .map(_.split(",").toList.map(_.strip().toLowerCase(Locale.ROOT)).filter(_.nonEmpty))
      .getOrElse(Nil)
    Clause(field("id"), field("title"), field("summary"), field("owner_role"), keywords)
  }
}
