package com.visionedit.pro

data class Clip(val uri: String, val mime: String?, val startMs: Long, val endMs: Long) {
    val lengthMs get() = endMs - startMs
    val isImage get() = mime?.startsWith("image/") == true
}

/** Pure edit operations. Invalid edits return the same list. Positions are relative to the clip start. */
object Timeline {
    const val MIN_MS = 100L

    private fun valid(c: List<Clip>, i: Int, at: Long) =
        i in c.indices && at >= MIN_MS && at <= c[i].lengthMs - MIN_MS

    private fun change(c: List<Clip>, block: MutableList<Clip>.() -> Unit) = c.toMutableList().apply(block)

    fun split(c: List<Clip>, i: Int, at: Long) = if (!valid(c, i, at)) c else change(c) {
        val clip = c[i]
        set(i, clip.copy(endMs = clip.startMs + at))
        add(i + 1, clip.copy(startMs = clip.startMs + at))
    }

    fun trimStart(c: List<Clip>, i: Int, at: Long) =
        if (!valid(c, i, at)) c else change(c) { set(i, c[i].copy(startMs = c[i].startMs + at)) }

    fun trimEnd(c: List<Clip>, i: Int, at: Long) =
        if (!valid(c, i, at)) c else change(c) { set(i, c[i].copy(endMs = c[i].startMs + at)) }

    fun delete(c: List<Clip>, i: Int) = if (i !in c.indices) c else change(c) { removeAt(i) }

    fun duplicate(c: List<Clip>, i: Int) = if (i !in c.indices) c else change(c) { add(i + 1, c[i]) }

    fun move(c: List<Clip>, i: Int, to: Int) =
        if (i !in c.indices || to !in c.indices) c else change(c) { add(to, removeAt(i)) }
}
