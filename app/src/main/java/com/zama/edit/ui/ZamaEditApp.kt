package com.zama.edit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.zama.edit.data.ProjectStore
import com.zama.edit.model.Project
import com.zama.edit.ui.theme.ZamaColors

private enum class Screen { Home, Settings, Editor }

/** Which project a tap should open. Kept out of the composable so it can be unit tested. */
internal fun pickProject(projects: List<Project>, id: String): Project? =
    projects.firstOrNull { it.id == id }

@Composable
fun ZamaEditApp() {
    val context = LocalContext.current
    val store = remember { ProjectStore(context) }
    val prefs = remember { context.getSharedPreferences("zama", android.content.Context.MODE_PRIVATE) }
    var darkMode by rememberSaveable { mutableStateOf(prefs.getBoolean("dark", false)) }
    ZamaColors.dark = darkMode
    var beginner by rememberSaveable { mutableStateOf(true) }
    var autosave by rememberSaveable { mutableStateOf(true) }
    var exportHeight by rememberSaveable { mutableStateOf(prefs.getInt("exportHeight", 1080)) }
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var project by remember { mutableStateOf<Project?>(null) }
    var projects by remember { mutableStateOf(store.list()) }

    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            val forward = targetState != Screen.Home
            val offset = if (forward) 1 else -1
            (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { offset * it / 10 }) togetherWith
                (fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { -offset * it / 10 })
        },
        label = "screen"
    ) { current ->
        when (current) {
            Screen.Home -> HomeScreen(
                beginner = beginner,
                onToggleMode = { beginner = !beginner },
                onNewProject = {
                    val p = Project(name = "Project ${projects.size + 1}")
                    project = p
                    store.save(p)
                    projects = store.list()
                    screen = Screen.Editor
                },
                onOpenProject = { id: String ->
                    pickProject(projects, id)?.let {
                        project = it
                        screen = Screen.Editor
                    }
                },
                onSettings = { screen = Screen.Settings },
                recentProjects = projects
            )
            Screen.Settings -> SettingsScreen(
                beginner = beginner,
                onToggleMode = { beginner = !beginner },
                autosave = autosave,
                onToggleAutosave = { autosave = !autosave },
                exportHeight = exportHeight,
                onToggleExportHeight = {
                    exportHeight = if (exportHeight >= 1080) 720 else 1080
                    prefs.edit().putInt("exportHeight", exportHeight).apply()
                },
                darkMode = darkMode,
                onToggleDark = {
                    darkMode = !darkMode
                    prefs.edit().putBoolean("dark", darkMode).apply()
                },
                onBack = { screen = Screen.Home }
            )
            Screen.Editor -> {
                val p = project
                if (p != null) {
                    EditorScreen(
                        project = p,
                        exportHeight = exportHeight,
                        onChange = { updated ->
                            project = updated
                            if (autosave) store.save(updated)
                            projects = store.list()
                        },
                        onBack = {
                            // Always save when leaving the editor. Auto-save off only means
                            // "don't save on every keystroke", never "lose the edit".
                            project?.let { store.save(it) }
                            projects = store.list()
                            screen = Screen.Home
                        }
                    )
                }
            }
        }
    }
}
