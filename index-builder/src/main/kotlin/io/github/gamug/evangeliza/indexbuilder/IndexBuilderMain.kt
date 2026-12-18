package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.tokenizer.E5TokenizerLoader

/**
 * Entry point of `:index-builder:buildIndexes`. Needs the real model and the Bible CSV files, so the gate never
 * runs it.
 */
fun main(args: Array<String>) {
    val options = BuildOptions.parse(args.toList())
    val tokenizers =
        TokenizerFactory { dir ->
            val tokenizer = E5TokenizerLoader.fromModelDir(dir)
            PassageTokenizer { tokenizer.encode(it) }
        }
    IndexBuildRunner(options, { OrtJvmEncoderSession.open(it) }, tokenizers, log = ::println).run()
}
