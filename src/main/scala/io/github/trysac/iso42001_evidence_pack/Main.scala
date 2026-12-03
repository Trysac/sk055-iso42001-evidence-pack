package io.github.trysac.iso42001_evidence_pack

/** Entry point of the `aimspack` command line tool. */
object Main {

  /** Runs [[Cli.run]] on the process streams and exits with its code when it is not zero. */
  def main(args: Array[String]): Unit = {
    val code = Cli.run(args, System.out, System.err)
    if (code != 0) sys.exit(code)
  }
}
