package io.github.trysac.iso42001_evidence_pack

import java.time.LocalDate

/** Builds the scope, policy and register reports in JSON and Markdown. Pure functions. */
object Pack {

  /** Notice carried by every report. */
  val Notice: String =
    "Not legal advice. This pack does not certify conformity to ISO/IEC 42001; it needs human review and a certification body."

  /** Date the regulation data was last verified. */
  val RegulationVerified: String = "2026-12-03"

  /** A report: JSON tree, Markdown text and whether it carries findings or gaps. */
  final case class Report(json: Json, markdown: String, hasFindings: Boolean)

  private final case class Entry(
      clause: Clause,
      evidence: List[String],
      owner: String,
      unverified: List[String],
  )

  /** A declared evidence path is safe when it is relative and has no `..` segment. */
  private def safePath(path: String): Boolean =
    !path.startsWith("/") && !path.startsWith("\\") && !path.matches("^[A-Za-z]:.*") &&
      !path.split("[/\\\\]").contains("..")

  private def text(aims: Any, path: String*): String = Yaml.text(aims, path*).getOrElse("")

  private def orNone(value: String): String = if (value.isEmpty) "(not stated)" else value

  private def names(aims: Any, path: String*): List[String] =
    Yaml.items(aims, path*).flatMap {
      case s: String    => List(s)
      case m: Map[?, ?] => Yaml.text(m, "name").toList
      case _            => Nil
    }

  private def bullets(items: Seq[String]): String =
    if (items.isEmpty) "- (none)" else items.map(i => s"- $i").mkString("\n")

  private def strings(items: Seq[String]): Json = Json.arr(items.map(Json.str))

  private def findingsJson(findings: List[Finding]): Json =
    Json.arr(
      findings.map(f =>
        Json.obj(
          "rule" -> Json.str(f.rule),
          "location" -> Json.str(f.location),
          "message" -> Json.str(f.message),
        ),
      ),
    )

  private def findingsMd(findings: List[Finding]): String =
    if (findings.isEmpty) "## Findings\n\nNo findings."
    else
      "## Findings\n\n" + findings
        .map(f => s"- ${f.rule} (${f.location}): ${f.message}")
        .mkString("\n")

  private def header(title: String, data: ClauseData): String =
    s"# $title\n\n> $Notice\n\nRegulation data last verified: $RegulationVerified (clauses_verified: ${data.verified})"

  private def envelope(
      body: Seq[(String, Json)],
      findings: List[Finding],
      data: ClauseData,
  ): Json = {
    val tail: Seq[(String, Json)] = Seq(
      "findings" -> findingsJson(findings),
      "clauses_verified" -> Json.str(data.verified.toString),
      "regulation_verified" -> Json.str(RegulationVerified),
      "notice" -> Json.str(Notice),
    )
    Json.Obj(body ++ tail)
  }

  /** The `scope` report (rules R01 and R03). */
  def scope(aims: Any, data: ClauseData): Report = {
    val findings = Rules.scope(aims)
    val org = text(aims, "organization")
    val boundaries = text(aims, "scope", "boundaries")
    val context = text(aims, "scope", "context")
    val parties = names(aims, "interested_parties")
    val systems = names(aims, "ai_systems")
    val body: Seq[(String, Json)] = Seq(
      "scope" -> Json.obj(
        "organization" -> Json.str(org),
        "boundaries" -> Json.str(boundaries),
        "context" -> Json.str(context),
        "interested_parties" -> strings(parties),
        "ai_systems" -> strings(systems),
      ),
    )
    val md = List(
      header("AI management system scope", data),
      "## Organization",
      orNone(org),
      "## Boundaries",
      orNone(boundaries),
      "## Context",
      orNone(context),
      "## Interested parties",
      bullets(parties),
      "## AI systems",
      bullets(systems),
      findingsMd(findings),
    ).mkString("\n\n") + "\n"
    Report(envelope(body, findings, data), md, findings.nonEmpty)
  }

  /** The `policy` report (rules R02 and R06); it covers every clause of `data`. */
  def policy(aims: Any, data: ClauseData): Report = {
    val findings = Rules.policy(aims)
    val org = text(aims, "organization")
    val title = if (org.isEmpty) "AI policy" else s"AI policy of $org"
    val commitment = text(aims, "policy", "management_commitment")
    val boundaries = text(aims, "scope", "boundaries")
    val objectives = names(aims, "policy", "objectives")
    val review = text(aims, "review", "plan")
    val coverage = data.clauses.map(c =>
      Json.obj(
        "clause" -> Json.str(c.id),
        "title" -> Json.str(c.title),
        "statement" -> Json.str(c.summary),
      ),
    )
    val body: Seq[(String, Json)] = Seq(
      "policy" -> Json.obj(
        "title" -> Json.str(title),
        "management_commitment" -> Json.str(commitment),
        "scope_statement" -> Json.str(boundaries),
        "objectives" -> strings(objectives),
        "review_plan" -> Json.str(review),
        "clause_coverage" -> Json.arr(coverage),
      ),
    )
    val md = List(
      header(title, data),
      "## Management commitment",
      orNone(commitment),
      "## Scope",
      orNone(boundaries),
      "## Objectives",
      bullets(objectives),
      "## Review",
      orNone(review),
      "## Clause coverage",
      bullets(data.clauses.map(c => s"${c.id} ${c.title}: ${c.summary}")),
      findingsMd(findings),
    ).mkString("\n\n") + "\n"
    Report(envelope(body, findings, data), md, findings.nonEmpty)
  }

  private def status(entry: Entry): String =
    if (entry.evidence.nonEmpty) "evidenced"
    else if (entry.unverified.nonEmpty) "unverified"
    else "gap"

  private def evidenceText(entry: Entry): String = {
    val parts = entry.evidence ++ entry.unverified.map(p => s"unverified: $p")
    if (parts.isEmpty) "-" else parts.mkString(", ")
  }

  /** The `register` report (rules R04, R05, R07 and clause gaps).
    *
    * @param repoFiles
    *   relative file paths from [[Repo.scan]], linked to clauses by keyword
    */
  def register(
      aims: Any,
      data: ClauseData,
      today: LocalDate,
      repoFiles: Option[List[String]],
  ): Report = {
    val findings = Rules.register(aims, data, today)
    val files = repoFiles.getOrElse(Nil)
    def verified(path: String): Boolean = safePath(path) && files.contains(path)
    val declared = Yaml.items(aims, "evidence").flatMap { item =>
      for {
        clause <- Yaml.text(item, "clause")
        path <- Yaml.text(item, "path")
      } yield (clause, path)
    }
    val reviewDate = Yaml.text(aims, "review", "next_date").getOrElse("to be scheduled")
    val entries = data.clauses.map { c =>
      val claimed = declared.collect { case (id, path) if id == c.id => path }
      val evidence = (claimed.filter(verified) ++ Repo.link(files, c.keywords)).distinct
      val unverified = claimed.filterNot(verified).distinct
      Entry(c, evidence, Yaml.text(aims, "owners", c.id).getOrElse(c.ownerRole), unverified)
    }
    val gaps = entries.filter(_.evidence.isEmpty)
    val registerJson = entries.map(e =>
      Json.obj(
        "clause" -> Json.str(e.clause.id),
        "title" -> Json.str(e.clause.title),
        "status" -> Json.str(status(e)),
        "owner" -> Json.str(e.owner),
        "review_date" -> Json.str(reviewDate),
        "evidence" -> strings(e.evidence),
        "unverified_evidence" -> strings(e.unverified),
      ),
    )
    val gapsJson = gaps.map(e =>
      Json.obj(
        "clause" -> Json.str(e.clause.id),
        "title" -> Json.str(e.clause.title),
        "proposed_owner" -> Json.str(e.owner),
        "review_date" -> Json.str(reviewDate),
      ),
    )
    val body: Seq[(String, Json)] =
      Seq("register" -> Json.arr(registerJson), "gaps" -> Json.arr(gapsJson))
    val rows = entries.map(e =>
      s"| ${e.clause.id} | ${e.clause.title} | ${status(e)} | ${e.owner} | ${evidenceText(e)} |",
    )
    val table =
      ("| Clause | Title | Status | Owner | Evidence |" :: "|---|---|---|---|---|" :: rows)
        .mkString("\n")
    val gapText =
      if (gaps.isEmpty) "No gaps."
      else
        gaps
          .map(e =>
            s"- ${e.clause.id} ${e.clause.title}: proposed owner ${e.owner}, review by $reviewDate",
          )
          .mkString("\n")
    val md = List(
      header("AI management system evidence register", data),
      "## Register",
      table,
      "## Gaps",
      gapText,
      findingsMd(findings),
    ).mkString("\n\n") + "\n"
    Report(envelope(body, findings, data), md, findings.nonEmpty || gaps.nonEmpty)
  }

  /** The `rules` report: every rule id with its title and evaluating command. */
  def rules(data: ClauseData): Report = {
    val body: Seq[(String, Json)] = Seq(
      "rules" -> Json.arr(
        Rules.all.map(r =>
          Json.obj(
            "id" -> Json.str(r.id),
            "title" -> Json.str(r.title),
            "command" -> Json.str(r.command),
          ),
        ),
      ),
    )
    val md = List(
      header("Rules", data),
      Rules.all.map(r => s"- ${r.id}: ${r.title} (command: ${r.command})").mkString("\n"),
    ).mkString("\n\n") + "\n"
    Report(envelope(body, Nil, data), md, false)
  }
}
