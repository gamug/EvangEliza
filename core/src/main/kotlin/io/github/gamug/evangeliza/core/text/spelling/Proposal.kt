package io.github.gamug.evangeliza.core.text.spelling

/** How a modern form was proposed: A = a spelling rule, B = nearest word by edit distance, C = no proposal. */
enum class Confidence { A, B, C }

/** A proposed modern form of a variant. [rule] joins the rule labels with "+"; [alternatives] are the next best. */
data class Proposal(val modern: String, val rule: String, val alternatives: List<String>)
