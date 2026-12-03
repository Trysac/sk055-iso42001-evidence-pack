package io.github.trysac.iso42001_evidence_pack

/** The input is empty or holds only whitespace; the message is `input is blank`. */
final class BlankInputException extends IllegalArgumentException("input is blank")
