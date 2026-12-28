package com.zama.edit.data

import android.content.Context
import com.zama.edit.model.Project
import com.zama.edit.model.projectFromJson
import com.zama.edit.model.toJson
import java.io.File

class ProjectStore(private val context: Context) {

    private val dir: File get() = File(context.filesDir, "projects").apply { mkdirs() }

    fun save(project: Project) {
        val p = project.copy(modifiedAt = System.currentTimeMillis())
        File(dir, p.id + ".json").writeText(p.toJson())
    }

    fun load(id: String): Project? {
        val f = File(dir, id + ".json")
        if (!f.exists()) return null
        return runCatching { projectFromJson(f.readText()) }.getOrNull()
    }

    fun list(): List<Project> =
        dir.listFiles { f -> f.extension == "json" }
            ?.mapNotNull { f -> runCatching { projectFromJson(f.readText()) }.getOrNull() }
            ?.sortedByDescending { it.modifiedAt }
            ?: emptyList()

    fun delete(id: String) {
        File(dir, id + ".json").delete()
    }
}
