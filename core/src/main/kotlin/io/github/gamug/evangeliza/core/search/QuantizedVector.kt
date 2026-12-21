package io.github.gamug.evangeliza.core.search

/** A symmetric int8 vector: real value of element i is values[i] * scale. */
class QuantizedVector(val values: ByteArray, val scale: Float)
