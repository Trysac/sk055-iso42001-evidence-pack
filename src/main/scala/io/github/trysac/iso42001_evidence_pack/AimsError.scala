package io.github.trysac.iso42001_evidence_pack

/** Base error of the library; `code` is a stable machine-readable identifier. */
class AimsError(val code: String, message: String)
    extends IllegalArgumentException(AimsError.clip(message))

/** Helpers of [[AimsError]]. */
object AimsError {

  /** Maximum length of an error message. */
  val MaxMessage: Int = 200

  /** Truncates `text` to at most [[MaxMessage]] characters. */
  def clip(text: String): String =
    if (text.length <= MaxMessage) text else text.take(MaxMessage - 3) + "..."
}
