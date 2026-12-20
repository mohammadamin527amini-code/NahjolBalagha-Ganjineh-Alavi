package ir.nahj.ganjine.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import java.io.File

/**
 * Plays app-bundled or app-downloaded audio. Pass only a licensed local file path.
 * No audio files are bundled in this starter project.
 */
class LocalAudioPlayer(context: Context) {
    private val player = ExoPlayer.Builder(context.applicationContext).build()

    fun playLocalFile(path: String) {
        val file = File(path)
        require(file.isFile) { "Audio file not found: $path" }
        player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
        player.prepare()
        player.play()
    }

    fun pause() = player.pause()
    fun stop() = player.stop()
    fun release() = player.release()
}
