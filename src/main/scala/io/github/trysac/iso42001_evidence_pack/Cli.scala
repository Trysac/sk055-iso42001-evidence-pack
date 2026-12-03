package io.github.trysac.iso42001_evidence_pack

import java.io.{IOException, PrintStream}
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, InvalidPathException, Path}
import java.time.LocalDate
import java.time.format.DateTimeParseException
import scala.annotation.tailrec

/** Command line front end. It reads only the files named on the command line and never uses the
  * network.
  */
object Cli {

  private val Help: String = List(
    "aimspack: ISO/IEC 42001 evidence pack (not legal advice)",
    "usage:",
    "  aimspack scope <aims.yaml> [--format json|md]",
    "  aimspack policy <aims.yaml> [--format json|md]",
    "  aimspack register <aims.yaml> [--repo DIR] [--format json|md] --today YYYY-MM-DD",
    "  aimspack rules [--format json|md]",
    "option: --clauses FILE uses another clause data file",
    "exit codes: 0 no findings, 1 findings or gaps, 2 usage error",
  ).mkString("\n")

  private final case class Options(
      file: Option[String],
      format: String,
      repo: Option[String],
      today: Option[String],
      clauses: Option[String],
  )

  /** Runs the CLI and returns the exit code: 0 no findings, 1 findings or gaps, 2 usage or input
    * error.
    */
  def run(args: Array[String], out: PrintStream, err: PrintStream): Int =
    try execute(args.toList, out)
    catch {
      case e: AimsError =>
        err.println(s"error[${e.code}]: ${e.getMessage}")
        2
      case _: IOException | _: InvalidPathException =>
        err.println("error[io]: cannot read the input")
        2
    }

  private def usage(message: String): AimsError = new AimsError("usage", message)

  private def execute(args: List[String], out: PrintStream): Int =
    args match {
      case Nil                    => throw usage("missing command; try --help")
      case ("-h" | "--help") :: _ =>
        out.println(Help)
        0
      case "rules" :: rest =>
        val opts = parseOptions(rest)
        if (opts.file.isDefined) throw usage("rules takes no file argument")
        emit(Pack.rules(loadClauses(opts)), opts.format, out)
      case (name @ ("scope" | "policy" | "register")) :: rest => analyse(name, rest, out)
      case other :: _ => throw usage(s"unknown command: $other")
    }

  private def analyse(command: String, rest: List[String], out: PrintStream): Int = {
    val opts = parseOptions(rest)
    val file = opts.file.getOrElse(throw usage(s"$command needs an aims.yaml path"))
    val aims = Yaml.parse(read(file))
    val data = loadClauses(opts)
    val report = command match {
      case "scope"  => Pack.scope(aims, data)
      case "policy" => Pack.policy(aims, data)
      case _        =>
        val today = parseDate(
          opts.today.getOrElse(throw usage("register needs --today YYYY-MM-DD (rule SK055-R07)")),
        )
        Pack.register(aims, data, today, opts.repo.map(dir => Repo.scan(Path.of(dir))))
    }
    emit(report, opts.format, out)
  }

  private def emit(report: Pack.Report, format: String, out: PrintStream): Int = {
    out.print(if (format == "md") report.markdown else Json.render(report.json))
    if (report.hasFindings) 1 else 0
  }

  private def loadClauses(opts: Options): ClauseData =
    opts.clauses.fold(Clauses.load())(file => Clauses.parse(read(file)))

  private def read(file: String): String = {
    val path = Path.of(file)
    if (Files.size(path) > Yaml.MaxChars.toLong)
      throw new AimsError("input_too_large", "input file is too large")
    Files.readString(path, StandardCharsets.UTF_8)
  }

  private def parseDate(text: String): LocalDate =
    try LocalDate.parse(text.strip())
    catch {
      case _: DateTimeParseException =>
        throw new AimsError("invalid_date", "dates must use the format YYYY-MM-DD")
    }

  private def parseOptions(args: List[String]): Options = {
    @tailrec def loop(rest: List[String], opts: Options): Options =
      rest match {
        case Nil                                => opts
        case "--format" :: value :: tail        => loop(tail, opts.copy(format = value))
        case "--repo" :: value :: tail          => loop(tail, opts.copy(repo = Some(value)))
        case "--today" :: value :: tail         => loop(tail, opts.copy(today = Some(value)))
        case "--clauses" :: value :: tail       => loop(tail, opts.copy(clauses = Some(value)))
        case flag :: _ if flag.startsWith("--") =>
          throw usage(s"unknown or incomplete option: $flag")
        case path :: tail =>
          if (opts.file.isDefined) throw usage("only one input file is accepted")
          loop(tail, opts.copy(file = Some(path)))
      }
    val opts = loop(args, Options(None, "json", None, None, None))
    if (opts.format != "json" && opts.format != "md") throw usage("--format must be json or md")
    opts
  }
}
