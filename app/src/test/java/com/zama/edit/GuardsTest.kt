package com.zama.edit

import com.zama.edit.model.Project
import com.zama.edit.ui.pickProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Permanent guards for bugs that shipped once already. These run on the JVM, no phone needed.
 */
class GuardsTest {

    private fun projectRoot(): File {
        var dir = File(".").absoluteFile
        while (dir.parentFile != null) {
            if (File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir.parentFile
        }
        throw IllegalStateException("project root not found from " + File(".").absolutePath)
    }

    @Test
    fun tappingAProjectOpensThatExactProject() {
        val first = Project(name = "First")
        val second = Project(name = "Second")
        val all = listOf(first, second)
        assertEquals(second.id, pickProject(all, second.id)?.id)
        assertEquals(first.id, pickProject(all, first.id)?.id)
        assertNull(pickProject(all, "no-such-project"))
    }

    @Test
    fun buildConfigVersionMatchesGradleFile() {
        val gradle = File(projectRoot(), "app/build.gradle.kts").readText()
        val code = Regex("versionCode\\s*=\\s*(\\d+)").find(gradle)?.groupValues?.get(1)?.toInt()
        val name = Regex("versionName\\s*=\\s*\"([^\"]+)\"").find(gradle)?.groupValues?.get(1)
        assertEquals("versionCode in build.gradle.kts vs BuildConfig", code, BuildConfig.VERSION_CODE)
        assertTrue(
            "versionName $name vs BuildConfig " + BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_NAME.startsWith(name!!)
        )
    }

    @Test
    fun noDeadVoiceEnhanceSwitchLeft() {
        val src = File(projectRoot(), "app/src/main/java")
        val hits = src.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.readText().contains("voiceEnhance") }
            .map { it.name }
            .toList()
        assertTrue("voiceEnhance still present in: $hits", hits.isEmpty())
    }

    @Test
    fun noFunctionCallsItselfAsItsWholeBody() {
        // catches the "compiles fine, recurses forever" mistake: a local function whose only
        // statement is a call to itself (this shipped once during a refactor)
        val src = File(projectRoot(), "app/src/main/java")
        val pattern = Regex("""fun\s+(\w+)\s*\([^)]*\)\s*\{\s*\n\s*(\w+)\s*\([^)]*\)\s*\n\s*\}""")
        val bad = src.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { f ->
                pattern.findAll(f.readText())
                    .filter { it.groupValues[1] == it.groupValues[2] }
                    .map { f.name + ": " + it.groupValues[1] }
            }
            .toList()
        assertTrue("self-recursive function bodies: $bad", bad.isEmpty())
    }

    @Test
    fun leavingTheEditorAlwaysSaves() {
        // Auto-save off must never lose the edit: the back path saves unconditionally.
        val src = File(projectRoot(), "app/src/main/java/com/zama/edit/ui/ZamaEditApp.kt").readText()
        assertTrue(
            "editor back path must save without an autosave guard",
            src.contains("project?.let { store.save(it) }")
        )
        assertTrue(
            "autosave must not gate the save on leaving the editor",
            !src.contains("if (autosave) store.save(it)")
        )
    }
}
