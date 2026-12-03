package io.github.trysac.iso42001_evidence_pack

import java.io.File
import java.nio.file.{Files, LinkOption, Path}
import java.util.Locale
import scala.jdk.CollectionConverters.*
import scala.util.Using

/** Read-only scan of a repository tree for evidence files. Nothing is executed or modified. */
object Repo {

  /** Maximum number of files considered. */
  val MaxFiles: Int = 5000

  /** Maximum directory depth walked. */
  val MaxDepth: Int = 8

  /** Maximum evidence files linked to one clause. */
  val MaxEvidence: Int = 5

  private val Skipped = Set(".git", "node_modules", "target", ".idea")

  /** Sorted relative POSIX paths of the regular files under `root` (symbolic links are ignored).
    *
    * @throws AimsError
    *   with code `invalid_repo` when `root` is not a directory
    */
  def scan(root: Path): List[String] = {
    if (!Files.isDirectory(root)) throw new AimsError("invalid_repo", "repo directory not found")
    Using.resource(Files.walk(root, MaxDepth)) { stream =>
      stream
        .iterator()
        .asScala
        .filter(p => Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
        .map(p => root.relativize(p).toString.replace(File.separatorChar, '/'))
        .filter(rel => !rel.split('/').exists(part => Skipped.contains(part)))
        .take(MaxFiles)
        .toList
        .sorted
    }
  }

  /** Files whose lower-cased path contains one of `keywords`, at most [[MaxEvidence]]. */
  def link(files: List[String], keywords: List[String]): List[String] =
    files
      .filter { file =>
        val lower = file.toLowerCase(Locale.ROOT)
        keywords.exists(k => lower.contains(k))
      }
      .take(MaxEvidence)
}
