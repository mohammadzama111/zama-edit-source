package com.zama.edit.model

/**
 * Dip-to-colour transitions between clips. The same maths drives the export (burned into the
 * file) and the preview (black/white wash over the player), so what you see is what you get.
 */
object Transitions {

    const val NONE = "none"
    const val BLACK = "black"
    const val WHITE = "white"

    fun isNone(project: Project): Boolean =
        project.transition == NONE || project.transitionMs <= 0L || project.clips.size < 2

    /** 0 = clear picture, 1 = fully covered by the transition colour. */
    fun alphaAt(project: Project, timeMs: Long): Float {
        if (isNone(project)) return 0f
        val t = project.transitionMs.coerceAtLeast(1L)
        var cursor = 0L
        project.clips.forEachIndexed { index, clip ->
            val start = cursor
            val end = cursor + clip.durationMs
            if (timeMs >= start && timeMs < end) {
                if (index > 0 && timeMs < start + t) {
                    return (1f - (timeMs - start).toFloat() / t).coerceIn(0f, 1f)
                }
                if (index < project.clips.size - 1 && timeMs > end - t) {
                    return ((timeMs - (end - t)).toFloat() / t).coerceIn(0f, 1f)
                }
                return 0f
            }
            cursor = end
        }
        return 0f
    }

    fun colorArgb(project: Project): Int =
        if (project.transition == WHITE) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
}
