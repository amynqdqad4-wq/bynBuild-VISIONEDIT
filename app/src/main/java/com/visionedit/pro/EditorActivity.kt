package com.visionedit.pro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.google.android.material.button.MaterialButton
import com.visionedit.pro.databinding.ActivityEditorBinding

class EditorActivity : AppCompatActivity() {
    private lateinit var ui: ActivityEditorBinding
    private lateinit var player: ExoPlayer
    private val media = ArrayList<Uri>()

    private val picker =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            uris.forEach {
                runCatching {
                    contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            add(uris)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityEditorBinding.inflate(layoutInflater)
        setContentView(ui.root)
        player = ExoPlayer.Builder(this).build()
        ui.preview.player = player
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = highlight()
            override fun onPlayerError(error: PlaybackException) {
                Toast.makeText(this@EditorActivity, R.string.play_error, Toast.LENGTH_LONG).show()
            }
        })
        ui.add.setOnClickListener { picker.launch(arrayOf("video/*", "image/*")) }
        @Suppress("DEPRECATION")
        val saved = savedInstanceState?.getParcelableArrayList<Uri>("media")
        if (saved != null) add(saved)
    }

    private fun add(uris: List<Uri>) {
        uris.forEach { uri ->
            val type = contentResolver.getType(uri)
            val image = type?.startsWith("image/") == true
            val item = MediaItem.Builder().setUri(uri).setMimeType(type)
            if (image) item.setImageDurationMs(3000)
            player.addMediaItem(item.build())

            val index = media.size
            media.add(uri)
            val clip = MaterialButton(this)
            clip.text = "${index + 1} · ${getString(if (image) R.string.image else R.string.video)}"
            clip.setOnClickListener {
                if (player.playerError != null) player.prepare()
                player.seekTo(index, 0)
                highlight()
            }
            ui.clips.addView(clip)
        }
        player.prepare()
        highlight()
    }

    private fun highlight() {
        for (i in 0 until ui.clips.childCount) {
            ui.clips.getChildAt(i).alpha = if (i == player.currentMediaItemIndex) 1f else 0.5f
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList("media", media)
    }

    override fun onStop() {
        super.onStop()
        player.pause()
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }
}
