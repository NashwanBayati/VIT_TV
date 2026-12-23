package com.vit.tv

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors

class AddPlaylistActivity : AppCompatActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add)
        val input = findViewById<EditText>(R.id.url)
        val error = findViewById<TextView>(R.id.error)
        val progress = findViewById<ProgressBar>(R.id.progress)
        input.setText(Store.playlistUrl(this))
        findViewById<Button>(R.id.load).setOnClickListener {
            val url = input.text.toString().trim()
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                error.text = "أدخل رابطاً صحيحاً يبدأ بـ http أو https"; return@setOnClickListener
            }
            error.text = "جارٍ تحميل القائمة…"; progress.visibility = View.VISIBLE
            executor.execute {
                try {
                    val channels = Playlist.fetch(url)
                    if (channels.isEmpty()) throw IllegalStateException("لم يتم العثور على قنوات في هذه القائمة")
                    Store.savePlaylistUrl(this, url); Store.saveChannels(this, channels); Playlist.channels = channels
                    runOnUiThread { progress.visibility = View.GONE; finish() }
                } catch (e: Exception) {
                    runOnUiThread { progress.visibility = View.GONE; error.text = e.message ?: "تعذر تحميل القائمة" }
                }
            }
        }
        input.requestFocus()
    }
}
