package com.vit.tv

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private var onlyFavorites = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.btnAdd).setOnClickListener { startActivity(Intent(this, AddPlaylistActivity::class.java)) }
        findViewById<Button>(R.id.btnHero).setOnClickListener {
            val channels = Store.loadChannels(this)
            if (channels.isEmpty()) startActivity(Intent(this, AddPlaylistActivity::class.java))
            else play(channels.first())
        }
        findViewById<Button>(R.id.btnSearch).setOnClickListener { startActivity(Intent(this, SearchActivity::class.java)) }
        findViewById<Button>(R.id.btnFavorites).setOnClickListener { onlyFavorites = true; render() }
        findViewById<Button>(R.id.btnHome).setOnClickListener { onlyFavorites = false; render() }
        refreshIfNeeded()
    }

    override fun onResume() { super.onResume(); render() }

    private fun play(ch: Channel) {
        Playlist.channels = Store.loadChannels(this)
        startActivity(Intent(this, PlayerActivity::class.java).apply {
            putExtra("index", Playlist.channels.indexOfFirst { it.url == ch.url }.coerceAtLeast(0))
            putExtra("name", ch.name); putExtra("url", ch.url); putExtra("logo", ch.logo); putExtra("group", ch.group)
        })
    }

    private fun refreshIfNeeded() {
        val url = Store.playlistUrl(this)
        if (url.isBlank() || Store.loadChannels(this).isNotEmpty()) return
        executor.execute {
            try {
                val channels = Playlist.fetch(url); Store.saveChannels(this, channels)
                runOnUiThread { render() }
            } catch (_: Exception) { }
        }
    }

    private fun render() {
        val all = Store.loadChannels(this)
        Playlist.channels = all
        val rows = findViewById<LinearLayout>(R.id.rows); rows.removeAllViews()
        val status = findViewById<TextView>(R.id.status)
        val heroTitle = findViewById<TextView>(R.id.heroTitle)
        val heroSub = findViewById<TextView>(R.id.heroSub)
        val heroKicker = findViewById<TextView>(R.id.heroKicker)
        val heroBtn = findViewById<Button>(R.id.btnHero)
        if (all.isEmpty()) {
            status.text = "لا توجد قائمة تشغيل بعد. اضغط «قائمة M3U» وأضف رابطك."
            heroKicker.text = "مشغل M3U فارغ"; heroTitle.text = "أضف قائمتك وابدأ المشاهدة"
            heroSub.text = "لا توجد قنوات جاهزة داخل التطبيق — أنت تضيف رابط M3U الخاص بك"
            heroBtn.text = "＋ إضافة القائمة"; return
        }
        val favUrls = Store.favorites(this)
        val favorites = all.filter { favUrls.contains(it.url) }
        val recent = Store.recentUrls(this).mapNotNull { u -> all.firstOrNull { it.url == u } }
        val featured = recent.firstOrNull() ?: favorites.firstOrNull() ?: all.first()
        heroKicker.text = "▶ تشغيل الآن • ${featured.group}"
        heroTitle.text = featured.name
        heroSub.text = "${all.size} قناة • ${all.map { it.group }.distinct().size} مجموعة • اضغط مطولاً على أي قناة للمفضلة"
        heroBtn.text = "▶ تشغيل الآن"
        status.text = if (onlyFavorites) "المفضلة (${favorites.size})" else "استخدم أسهم الريموت للتنقل، OK للتشغيل، والضغط المطول للمفضلة"

        if (onlyFavorites) {
            if (favorites.isEmpty()) status.text = "لا توجد قنوات مفضلة بعد. اضغط مطولاً على قناة لإضافتها."
            else addRow(rows, "★ المفضلة", favorites)
            return
        }
        if (recent.isNotEmpty()) addRow(rows, "متابعة المشاهدة", recent)
        if (favorites.isNotEmpty()) addRow(rows, "★ المفضلة", favorites)
        all.groupBy { it.group }.entries.sortedByDescending { it.value.size }.take(30).forEach { (group, channels) ->
            addRow(rows, group, channels.take(100))
        }
        addRow(rows, "جميع القنوات", all.take(200))
    }

    private fun addRow(parent: LinearLayout, title: String, channels: List<Channel>) {
        val view = LayoutInflater.from(this).inflate(R.layout.row_section, parent, false)
        view.findViewById<TextView>(R.id.rowTitle).text = title
        val list = view.findViewById<RecyclerView>(R.id.rowList)
        list.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        list.adapter = ChannelAdapter(channels, onFocus = { ch ->
            findViewById<TextView>(R.id.heroKicker).text = "▶ ${ch.group}"
            findViewById<TextView>(R.id.heroTitle).text = ch.name
        }, onChanged = { render() })
        parent.addView(view)
    }
}
