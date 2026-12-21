package io.github.gamug.evangeliza.core.text.spelling

/** Invented text only: no Bible text is used in any test. */
internal fun vocabularyOf(vararg texts: String): Vocabulary {
    val builder = VocabularyBuilder()
    texts.forEach(builder::add)
    return builder.build()
}
