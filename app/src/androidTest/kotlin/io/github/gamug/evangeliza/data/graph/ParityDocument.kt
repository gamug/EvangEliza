package io.github.gamug.evangeliza.data.graph

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** One recorded call of P's store: the method, the arguments and the result, all in P's words (IRIs). */
internal class ParityCase(
    val index: Int,
    val method: String,
    val args: JsonObject,
    val result: JsonElement
)

/**
 * `store-records.json` of TASK-178: the 136 calls, the base IRI of the invented graph and the IRIs of the claims
 * that the graph keeps, in the order of their ids (the claim id is its position plus one, adr-026 Amendment).
 */
internal class ParityDocument(
    val baseIri: String,
    val claimOrder: List<String>,
    val cases: List<ParityCase>
) {
    companion object {
        private const val RESOURCE = "graph-parity/store-records.json"

        fun load(): ParityDocument {
            val stream =
                checkNotNull(
                    ParityDocument::class.java.classLoader?.getResourceAsStream(RESOURCE)
                ) {
                    "Missing resource $RESOURCE: copy it from app/src/test/resources/graph-parity"
                }
            val root = Json.parseToJsonElement(
                stream.use {
                    it.readBytes().decodeToString()
                }
            ).jsonObject
            val records = root.getValue("records").jsonArray
            return ParityDocument(
                baseIri = root.getValue("base_iri").jsonPrimitive.content,
                claimOrder = root.getValue("claim_order").jsonArray.map {
                    it.jsonPrimitive.content
                },
                cases =
                    records.mapIndexed { index, record ->
                        val body = record.jsonObject
                        ParityCase(
                            index = index,
                            method = body.getValue("method").jsonPrimitive.content,
                            args = body.getValue("args").jsonObject,
                            result = body.getValue("result")
                        )
                    }
            )
        }
    }
}
