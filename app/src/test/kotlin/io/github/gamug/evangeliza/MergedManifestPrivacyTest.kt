package io.github.gamug.evangeliza

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element

/**
 * Reads the merged debug and release manifests, so a library cannot add a permission or a telemetry component
 * unseen (FR-014, TASK-140). Changing [ALLOWED_PERMISSIONS] is a privacy decision: INTERNET is declared for the
 * vector download (TASK-087) and the AI provider requests (WI-027); only data/download and data/provider use it.
 * FR-014 still holds because no telemetry component is present and the search code names no network API.
 */
class MergedManifestPrivacyTest {
    private val properties = listOf(DEBUG_PROPERTY, RELEASE_PROPERTY)

    @Test
    fun bothMergedManifestsArePassedAndExist() {
        properties.forEach { name ->
            val path: String? = System.getProperty(name)
            assertNotNull("$name is not set: see MergedManifestPaths in app/build.gradle.kts", path)
            assertTrue("$name points to a missing file: $path", File(path.orEmpty()).isFile)
        }
    }

    @Test
    fun noVariantDeclaresAnOnnxRuntimeComponent() {
        properties.forEach { name ->
            val application = parse(name).getElementsByTagName("application").item(0) as Element
            COMPONENT_TAGS.forEach { tag ->
                val components = application.getElementsByTagName(tag)
                for (index in 0 until components.length) {
                    val component = components.item(index) as Element
                    val className = component.getAttributeNS(ANDROID_NS, "name")
                    val authorities = component.getAttributeNS(ANDROID_NS, "authorities")
                    assertFalse(
                        "$name declares $className",
                        className.startsWith("ai.onnxruntime.")
                    )
                    assertFalse(
                        "$name declares authority $authorities",
                        authorities.contains("onnxruntime")
                    )
                }
            }
        }
    }

    @Test
    fun eachVariantDeclaresExactlyTheAllowedPermissions() {
        properties.forEach { name ->
            val document = parse(name)
            val declared =
                PERMISSION_TAGS
                    .flatMap { tag ->
                        val nodes = document.getElementsByTagName(tag)
                        (0 until nodes.length).map {
                            (nodes.item(it) as Element).getAttributeNS(ANDROID_NS, "name")
                        }
                    }
                    .toSet()
            assertEquals("Permissions of $name", ALLOWED_PERMISSIONS, declared)
        }
    }

    private fun parse(property: String): Document {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        return factory.newDocumentBuilder().parse(
            File(requireNotNull(System.getProperty(property)))
        )
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
        const val DEBUG_PROPERTY = "evangeliza.mergedManifest.debug"
        const val RELEASE_PROPERTY = "evangeliza.mergedManifest.release"
        val COMPONENT_TAGS = listOf("provider", "service", "receiver", "activity")
        val PERMISSION_TAGS = listOf("uses-permission", "uses-permission-sdk-23")
        val ALLOWED_PERMISSIONS =
            setOf(
                "android.permission.INTERNET",
                "io.github.gamug.evangeliza.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
            )
    }
}
