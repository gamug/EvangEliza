package io.github.gamug.evangeliza.data.search.semantic

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64

private const val SPACE_MARK = "\u2581"
private const val MAX_LENGTH = 8

/** Test helper: the three tokenizer files of a tiny made-up vocabulary, in the format the real loader reads. */
object TinyTokenizerFiles {
    // A charsmap with an empty trie (one root unit) and no replacements: it changes nothing.
    private val emptyCharsMap: String = Base64.getEncoder().encodeToString(
        ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(4).putInt(0).array()
    )

    private val pieces = listOf(
        "<s>",
        "<pad>",
        "</s>",
        "<unk>",
        SPACE_MARK,
        SPACE_MARK + "a",
        "b",
        SPACE_MARK + "b",
        "c"
    )

    private fun added(id: Int, content: String) =
        """{"id":$id,"content":"$content","single_word":false,"lstrip":false,""" +
            """"rstrip":false,"normalized":false,"special":true}"""

    private fun special(token: String, id: Int) =
        """"$token":{"id":"$token","ids":[$id],"tokens":["$token"]}"""

    private val vocab = pieces.joinToString(",", "[", "]") { """["$it",-2.0]""" }

    val tokenizerJson: String =
        """{"version":"1.0","truncation":null,"padding":null,""" +
            """"added_tokens":[${added(
                0,
                "<s>"
            )},${added(1, "<pad>")},${added(2, "</s>")},${added(3, "<unk>")}],""" +
            """"normalizer":{"type":"Sequence","normalizers":[""" +
            """{"type":"Precompiled","precompiled_charsmap":"$emptyCharsMap"},""" +
            """{"type":"Replace","pattern":{"Regex":" {2,}"},"content":" "}]},""" +
            """"pre_tokenizer":{"type":"Metaspace","replacement":"$SPACE_MARK",""" +
            """"add_prefix_space":true,"prepend_scheme":"always"},""" +
            """"post_processor":{"type":"TemplateProcessing","single":[""" +
            """{"SpecialToken":{"id":"<s>","type_id":0}},""" +
            """{"Sequence":{"id":"A","type_id":0}},""" +
            """{"SpecialToken":{"id":"</s>","type_id":0}}],""" +
            """"pair":[{"Sequence":{"id":"A","type_id":0}}],""" +
            """"special_tokens":{${special("<s>", 0)},${special("</s>", 2)}}},""" +
            """"decoder":{"type":"Metaspace","replacement":"$SPACE_MARK"},""" +
            """"model":{"type":"Unigram","unk_id":3,"vocab":$vocab,"byte_fallback":false}}"""

    /** Writes the three files into [directory]; [tokenizer] replaces `tokenizer.json`. */
    fun write(directory: File, tokenizer: String = tokenizerJson) {
        directory.mkdirs()
        File(directory, "tokenizer.json").writeText(tokenizer)
        File(directory, "tokenizer_config.json").writeText("""{"model_max_length":$MAX_LENGTH}""")
        File(directory, "config.json").writeText("""{"max_position_embeddings":$MAX_LENGTH}""")
    }
}
