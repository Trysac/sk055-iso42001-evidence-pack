package io.github.trysac.iso42001_evidence_pack

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A rule of the pack: stable id, title and the command that evaluates it. */
final case class Rule(id: String, title: String, command: String)

/** One finding: the rule id, where it was found and a message. */
final case class Finding(rule: String, location: String, message: String)

/** The SK055 rules, evaluated over a parsed `aims.yaml`. */
object Rules {

  /** Clause data older than this many days at the reference date is stale (SK055-R07). */
  val StaleDays: Long = 180L

  /** Every rule of the pack in id order. */
  val all: List[Rule] = List(
    Rule("SK055-R01", "Scope without boundaries", "scope"),
    Rule("SK055-R02", "Policy without management commitment", "policy"),
    Rule("SK055-R03", "No inventory of AI systems", "scope"),
    Rule("SK055-R04", "No AI risk assessment", "register"),
    Rule("SK055-R05", "Control without an owner", "register"),
    Rule("SK055-R06", "No review plan", "policy"),
    Rule("SK055-R07", "Clause data not verified in the last 180 days", "register"),
  )

  /** Rules evaluated by the `scope` command: R01 and R03. */
  def scope(aims: Any): List[Finding] =
    List(
      Option.when(!Yaml.present(aims, "scope", "boundaries"))(
        Finding(
          "SK055-R01",
          "scope.boundaries",
          "The scope states no boundaries (what is in and out of the AI management system).",
        ),
      ),
      Option.when(!Yaml.present(aims, "ai_systems"))(
        Finding("SK055-R03", "ai_systems", "No inventory of AI systems is listed."),
      ),
    ).flatten

  /** Rules evaluated by the `policy` command: R02 and R06. */
  def policy(aims: Any): List[Finding] =
    List(
      Option.when(!Yaml.present(aims, "policy", "management_commitment"))(
        Finding(
          "SK055-R02",
          "policy.management_commitment",
          "The policy states no management commitment.",
        ),
      ),
      Option.when(!Yaml.present(aims, "review", "plan"))(
        Finding("SK055-R06", "review.plan", "No review plan is stated."),
      ),
    ).flatten

  /** Rules evaluated by the `register` command: R04, R05 and R07 (R07 needs a reference date). */
  def register(aims: Any, data: ClauseData, today: LocalDate): List[Finding] = {
    val risk = Option
      .when(!Yaml.present(aims, "risk_assessment"))(
        Finding("SK055-R04", "risk_assessment", "No AI risk assessment is recorded."),
      )
      .toList
    val items = Yaml.items(aims, "controls")
    val noControls =
      if (items.isEmpty)
        List(
          Finding(
            "SK055-R05",
            "controls",
            "No controls are listed, so no control has an owner; the clause owners in the register are only suggestions.",
          ),
        )
      else Nil
    val controls = items.zipWithIndex.collect {
      case (control, index) if Yaml.text(control, "owner").isEmpty =>
        val id = Yaml.text(control, "id").getOrElse(s"#${index + 1}").take(60)
        Finding("SK055-R05", s"controls[$index]", s"Control $id has no owner.")
    }
    val age = ChronoUnit.DAYS.between(data.verified, today)
    val stale =
      if (age < 0)
        List(
          Finding(
            "SK055-R07",
            "clauses_verified",
            s"The reference date $today is before the clause data verification date ${data.verified}.",
          ),
        )
      else if (age > StaleDays)
        List(
          Finding(
            "SK055-R07",
            "clauses_verified",
            s"Clause data was verified on ${data.verified}, more than $StaleDays days before $today.",
          ),
        )
      else Nil
    risk ++ noControls ++ controls ++ stale
  }
}
