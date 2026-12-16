package io.github.gamug.evangeliza.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainImportCheckerTest {
    private val base = "io.github.gamug.evangeliza"

    private fun paths(source: String): List<String> =
        DomainImportChecker.violations(source).map { it.importPath }

    @Test
    fun acceptsAllowedImports() {
        val source = """
            import kotlinx.coroutines.CoroutineDispatcher
            import $base.domain.Secret
            import $base.core.X
            import java.util.Locale
        """.trimIndent()
        assertTrue(DomainImportChecker.violations(source).isEmpty())
    }

    @Test
    fun rejectsAndroidImport() {
        assertEquals(
            listOf(ImportViolation(1, "android.util.Log")),
            DomainImportChecker.violations("import android.util.Log")
        )
    }

    @Test
    fun rejectsAndroidxImport() {
        assertEquals(listOf("androidx.core.X"), paths("import androidx.core.X"))
    }

    @Test
    fun rejectsDataAndUiImports() {
        val source = "import $base.data.A\nimport $base.ui.B"
        assertEquals(listOf("$base.data.A", "$base.ui.B"), paths(source))
    }

    @Test
    fun rejectsWildcardImports() {
        val source = "import android.os.*\nimport $base.data.*"
        assertEquals(listOf("android.os.*", "$base.data.*"), paths(source))
    }

    @Test
    fun rejectsAliasedImport() {
        assertEquals(
            listOf("android.util.Log"),
            paths("import android.util.Log as AndroidLog")
        )
    }

    @Test
    fun rejectsBacktickedImport() {
        assertEquals(listOf("$base.data.Foo"), paths("import $base.`data`.Foo"))
    }

    @Test
    fun rejectsIndentedAndSemicolonImports() {
        val source = "    import android.util.Log;\n\timport androidx.core.X;"
        assertEquals(listOf("android.util.Log", "androidx.core.X"), paths(source))
    }

    @Test
    fun ignoresNearMissPackages() {
        val source = """
            import $base.database.Foo
            import $base.uikit.Foo
            import androidxtra.Foo
            import com.example.android.Foo
        """.trimIndent()
        assertTrue(DomainImportChecker.violations(source).isEmpty())
    }

    @Test
    fun ignoresNonImportLines() {
        val source = "// see android.util.Log\nval s = \"android.util.Log\""
        assertTrue(DomainImportChecker.violations(source).isEmpty())
    }

    @Test
    fun reportsLineNumbersInOrder() {
        val source =
            "package p\n\nimport android.util.Log\nimport java.util.Locale\nimport $base.ui.B"
        assertEquals(listOf(3, 5), DomainImportChecker.violations(source).map { it.line })
    }
}
