package com.visionedit.pro

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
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
    private val vm: EditorViewModel by viewModels()

    private val picker =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            uris.forEach {
                runCatching {
                    contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            if (uris.isNotEmpty()) vm.addMedia(uris)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityEditorBinding.inflate(layoutInflater)
        setContentView(ui.root)
        player = ExoPlayer.Builder(this).build()
        ui.preview.player = player
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = highlight()
            override fun onPlayerError(error: PlaybackException) = showError()
        })
        ui.add.setOnClickListener { picker.launch(arrayOf("video/*", "image/*")) }

        tool(R.string.split) { c, i -> Timeline.split(c, i, player.currentPosition) }
        tool(R.string.trim_start) { c, i -> Timeline.trimStart(c, i, player.currentPosition) }
        tool(R.string.trim_end) { c, i -> Timeline.trimEnd(c, i, player.currentPosition) }
        tool(R.string.delete) { c, i -> Timeline.delete(c, i) }
        tool(R.string.duplicate) { c, i -> Timeline.duplicate(c, i) }
        tool(R.string.move_left) { c, i -> Timeline.move(c, i, i - 1).also { if (i > 0) vm.selected = i - 1 } }
        tool(R.string.move_right) { c, i ->
            Timeline.move(c, i, i + 1).also { if (i < c.lastIndex) vm.selected = i + 1 }
        }
        button(R.string.undo) { remember(); vm.undo() }
        button(R.string.redo) { remember(); vm.redo() }

        vm.clips.observe(this) { render(it) }
        vm.failed.observe(this) {
            if (it) {
                showError()
                vm.failed.value = false
            }
        }
    }

    private fun showError() = Toast.makeText(this, R.string.play_error, Toast.LENGTH_LONG).show()

    private fun button(label: Int, action: () -> Unit) {
        val b = MaterialButton(this)
        b.setText(label)
        b.setOnClickListener { action() }
        ui.tools.addView(b)
    }

    private fun tool(label: Int, operation: (List<Clip>, Int) -> List<Clip>) = button(label) {
        remember()
        val clips = vm.clips.value.orEmpty()
        vm.edit(operation(clips, vm.selected))
    }

    private fun remember() {
        if (player.mediaItemCount > 0) vm.selected = player.currentMediaItemIndex
    }

    private fun render(clips: List<Clip>) {
        vm.selected = vm.selected.coerceIn(0, maxOf(0, clips.lastIndex))
        player.pause()
        player.setMediaItems(clips.map(::mediaItem), vm.selected, 0)
        player.prepare()
        ui.clips.removeAllViews()
        clips.forEachIndexed { index, clip ->
            val b = MaterialButton(this)
            b.text = "%d · %.1fs".format(index + 1, clip.lengthMs / 1000f)
            val width = (clip.lengthMs / 1000f * 24).toInt().coerceIn(96, 480)
            b.minWidth = (width * resources.displayMetrics.density).toInt()
            b.setOnClickListener {
                if (player.playerError != null) player.prepare()
                player.seekTo(index, 0)
                vm.selected = index
                highlight()
            }
            ui.clips.addView(b)
        }
        highlight()
    }

    private fun mediaItem(clip: Clip): MediaItem {
        val item = MediaItem.Builder().setUri(clip.uri).setMimeType(clip.mime)
        if (clip.isImage) {
            item.setImageDurationMs(clip.lengthMs)
        } else {
            item.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.startMs)
                    .setEndPositionMs(clip.endMs)
                    .build()
            )
        }
        return item.build()
    }

    private fun highlight() {
        for (i in 0 until ui.clips.childCount) {
            ui.clips.getChildAt(i).alpha = if (i == player.currentMediaItemIndex) 1f else 0.5f
        }
    }

    override fun onStop() {
        super.onStop()
        remember()
        player.pause()
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }
}
