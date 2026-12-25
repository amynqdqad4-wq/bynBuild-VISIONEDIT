package com.visionedit.pro

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditorViewModel(app: Application) : AndroidViewModel(app) {
    val clips = MutableLiveData<List<Clip>>(emptyList())
    val failed = MutableLiveData(false)
    var selected = 0
    private val undoStack = ArrayDeque<List<Clip>>()
    private val redoStack = ArrayDeque<List<Clip>>()
    private val current get() = clips.value.orEmpty()

    fun edit(next: List<Clip>) {
        if (next == current) return
        undoStack.addLast(current)
        redoStack.clear()
        clips.value = next
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(current)
        clips.value = previous
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(current)
        clips.value = next
    }

    fun addMedia(uris: List<Uri>) = viewModelScope.launch {
        val added = withContext(Dispatchers.IO) { uris.mapNotNull(::read) }
        if (added.size < uris.size) failed.value = true
        edit(current + added)
    }

    private fun read(uri: Uri): Clip? = runCatching {
        val context = getApplication<Application>()
        val mime = context.contentResolver.getType(uri)
        val length = if (mime?.startsWith("image/") == true) 3000L else {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
            } finally {
                retriever.release()
            }
        }
        Clip(uri.toString(), mime, 0, length)
    }.getOrNull()
}
