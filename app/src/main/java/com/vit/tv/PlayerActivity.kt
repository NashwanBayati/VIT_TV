package com.vit.tv

import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class PlayerActivity : AppCompatActivity() {
    private var player: ExoPlayer? = null
    private var index = 0
    private lateinit var channels: List<Channel>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)
        channels = Playlist.channels.ifEmpty { Store.loadChannels(this) }
        index = intent.getIntExtra("index", 0).coerceIn(0, (channels.size - 1).coerceAtLeast(0))
        if (channels.isEmpty()) {
            channels = listOf(Channel(intent.getStringExtra("name") ?: "قناة", intent.getStringExtra("url") ?: "", intent.getStringExtra("logo") ?: "", intent.getStringExtra("group") ?: "عام"))
            index = 0
        }
        player = ExoPlayer.Builder(this).build().also { exo ->
            findViewById<PlayerView>(R.id.playerView).player = exo
            exo.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    Toast.makeText(this@PlayerActivity, "تعذر تشغيل هذه القناة: ${error.errorCodeName}", Toast.LENGTH_LONG).show()
                }
            })
        }
        findViewById<Button>(R.id.btnNext).setOnClickListener { switch(1) }
        findViewById<Button>(R.id.btnPrev).setOnClickListener { switch(-1) }
        findViewById<Button>(R.id.btnFav).setOnClickListener {
            val added = Store.toggleFavorite(this, channels[index]); updateFavButton()
            Toast.makeText(this, if (added) "أضيفت إلى المفضلة ★" else "حذفت من المفضلة", Toast.LENGTH_SHORT).show()
        }
        playCurrent()
    }

    private fun playCurrent() {
        val ch = channels[index]
        Store.addRecent(this, ch)
        findViewById<TextView>(R.id.channelName).text = ch.name
        findViewById<TextView>(R.id.channelGroup).text = ch.group
        updateFavButton()
        player?.apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(ch.url)))
            prepare(); playWhenReady = true
        }
        findViewById<View>(R.id.overlay).visibility = View.VISIBLE
    }

    private fun updateFavButton() {
        val fav = Store.favorites(this).contains(channels[index].url)
        findViewById<Button>(R.id.btnFav).text = if (fav) "★ في المفضلة" else "☆ إضافة للمفضلة"
    }

    private fun switch(delta: Int) {
        if (channels.isEmpty()) return
        index = (index + delta + channels.size) % channels.size
        playCurrent()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_DPAD_UP -> { switch(1); return true }
                KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_DPAD_DOWN -> { switch(-1); return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    val overlay = findViewById<View>(R.id.overlay)
                    overlay.visibility = if (overlay.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onStop() { super.onStop(); player?.pause() }
    override fun onDestroy() { player?.release(); player = null; super.onDestroy() }
}
