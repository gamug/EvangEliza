package io.github.gamug.evangeliza.core.json

private const val MAX_DEPTH = 256

private const val DOC_START = 0
private const val DOC_END = 1
private const val ARR_FIRST = 2
private const val ARR_NEXT = 3
private const val ARR_AFTER = 4
private const val OBJ_FIRST = 5
private const val OBJ_NEXT = 6
private const val OBJ_AFTER = 7
private const val OBJ_VALUE = 8

private val VALUE_STATES = setOf(DOC_START, ARR_FIRST, ARR_NEXT, OBJ_VALUE)

/** The two container kinds that [JsonStructure.enter] and [JsonStructure.exit] handle. */
internal enum class Container { ARRAY, OBJECT }

/** The grammar state of a [JsonReader]: where a value, a name, a comma or a closer may appear. */
internal class JsonStructure(private val lexer: JsonLexer) {
    private val stack = IntArray(MAX_DEPTH)
    private var depth = 1

    private var top: Int
        get() = stack[depth - 1]
        set(value) {
            stack[depth - 1] = value
        }

    init {
        stack[0] = DOC_START
    }

    /** Skips whitespace and checks that a value may start here. */
    fun beforeValue() {
        lexer.skipWhitespace()
        if (top !in VALUE_STATES) lexer.fail("a value is not allowed here")
    }

    /** Records that a complete value was read. */
    fun afterValue() {
        top =
            when (top) {
                DOC_START -> DOC_END
                ARR_FIRST, ARR_NEXT -> ARR_AFTER
                else -> OBJ_AFTER
            }
    }

    /** Pushes the state of a container whose opening character was just consumed. */
    fun enter(kind: Container) {
        if (depth == MAX_DEPTH) lexer.fail("nesting is deeper than $MAX_DEPTH")
        stack[depth++] = if (kind == Container.ARRAY) ARR_FIRST else OBJ_FIRST
    }

    /** Consumes the closing character of [kind], which must come right after the last item. */
    fun exit(kind: Container) {
        lexer.skipWhitespace()
        val isArray = kind == Container.ARRAY
        val validState = if (isArray) {
            top == ARR_FIRST || top == ARR_AFTER
        } else {
            top == OBJ_FIRST ||
                top == OBJ_AFTER
        }
        if (!validState) lexer.fail("the ${if (isArray) "array" else "object"} cannot end here")
        lexer.expectChar(if (isArray) ']' else '}')
        depth--
        afterValue()
    }

    /** Returns true when another item follows in the current container; consumes the comma. */
    fun hasNext(): Boolean {
        lexer.skipWhitespace()
        val closer = lexer.peek() == ']'.code || lexer.peek() == '}'.code
        val next =
            when (top) {
                ARR_FIRST, OBJ_FIRST, ARR_NEXT, OBJ_NEXT -> !closer
                ARR_AFTER, OBJ_AFTER -> readSeparator(closer)
                else -> lexer.fail("hasNext is not allowed here")
            }
        if (next && (top == ARR_AFTER || top == OBJ_AFTER)) {
            top = if (top == ARR_AFTER) ARR_NEXT else OBJ_NEXT
        }
        return next
    }

    private fun readSeparator(closer: Boolean): Boolean {
        if (closer) return false
        lexer.expectChar(',')
        lexer.skipWhitespace()
        if (lexer.peek() == ']'.code || lexer.peek() == '}'.code) lexer.fail("trailing comma")
        return true
    }

    /** Skips whitespace and checks that an object name may start here. */
    fun beforeName() {
        lexer.skipWhitespace()
        if (top != OBJ_FIRST && top != OBJ_NEXT) lexer.fail("a name is not allowed here")
    }

    /** Records that a name and its colon were read. */
    fun nameRead() {
        top = OBJ_VALUE
    }

    /** Checks that one value was read and nothing follows it. */
    fun endDocument() {
        lexer.skipWhitespace()
        if (top != DOC_END) lexer.fail("the document has no value")
        if (lexer.peek() != EOF) lexer.fail("trailing data after the value")
    }
}
