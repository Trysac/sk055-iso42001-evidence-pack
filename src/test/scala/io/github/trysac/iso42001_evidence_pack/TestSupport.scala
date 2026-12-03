package io.github.trysac.iso42001_evidence_pack

import java.io.{ByteArrayOutputStream, PrintStream}
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path}

object TestSupport {
  val Dir: String = "src/test/resources/fixtures/"

  def fixture(name: String): String = Files.readString(Path.of(Dir + name))

  def temp(content: String): String = {
    val path = Files.createTempFile("aims", ".yaml")
    Files.writeString(path, content)
    path.toFile.deleteOnExit()
    path.toString
  }

  def yaml(lines: String*): String = temp(lines.mkString("\n") + "\n")

  def run(args: String*): (Int, String, String) = {
    val out = new ByteArrayOutputStream()
    val err = new ByteArrayOutputStream()
    val code = Cli.run(
      args.toArray,
      new PrintStream(out, true, StandardCharsets.UTF_8),
      new PrintStream(err, true, StandardCharsets.UTF_8),
    )
    (code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8))
  }
}
