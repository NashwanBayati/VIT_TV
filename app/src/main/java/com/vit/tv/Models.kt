package com.vit.tv

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Channel(val name: String, val url: String, val logo: String = "", val group: String = "عام") {
    fun toJson() = JSONObject().put("name", name).put("url", url).put("logo", logo).put("group", group)
    companion object {
        fun fromJson(o: JSONObject) = Channel(o.optString("name"), o.optString("url"), o.optString("logo"), o.optString("group", "عام").ifBlank { "عام" })
    }
}

object Store {
    private fun prefs(c: Context) = c.getSharedPreferences("vit_tv", Context.MODE_PRIVATE)
    fun playlistUrl(c: Context) = prefs(c).getString("playlist_url", "") ?: ""
    fun savePlaylistUrl(c: Context, url: String) = prefs(c).edit().putString("playlist_url", url).apply()
    fun favorites(c: Context): MutableSet<String> = prefs(c).getStringSet("favorites", emptySet())?.toMutableSet() ?: mutableSetOf()
    fun toggleFavorite(c: Context, ch: Channel): Boolean {
        val set = favorites(c); val added = if (set.contains(ch.url)) { set.remove(ch.url); false } else { set.add(ch.url); true }
        prefs(c).edit().putStringSet("favorites", set).apply(); return added
    }
    fun recentUrls(c: Context): List<String> = (prefs(c).getString("recent", "") ?: "").split("\n").filter { it.isNotBlank() }
    fun addRecent(c: Context, ch: Channel) {
        val list = (listOf(ch.url) + recentUrls(c)).distinct().take(30)
        prefs(c).edit().putString("recent", list.joinToString("\n")).apply()
    }
    fun saveChannels(c: Context, channels: List<Channel>) {
        val arr = JSONArray(); channels.forEach { arr.put(it.toJson()) }
        File(c.filesDir, "channels.json").writeText(arr.toString())
    }
    fun loadChannels(c: Context): List<Channel> = try {
        val f = File(c.filesDir, "channels.json"); if (!f.exists()) emptyList() else {
            val arr = JSONArray(f.readText()); List(arr.length()) { Channel.fromJson(arr.getJSONObject(it)) }.filter { it.url.isNotBlank() }
        }
    } catch (_: Exception) { emptyList() }
}

object Playlist {
    @Volatile var channels: List<Channel> = emptyList()

    fun fetch(urlText: String): List<Channel> {
        var url = URL(urlText.trim())
        repeat(5) {
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000; readTimeout = 30000; instanceFollowRedirects = false
                setRequestProperty("User-Agent", "VIT TV/1.0 Android")
                setRequestProperty("Accept", "*/*")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location") ?: throw IllegalStateException("إعادة توجيه غير صالحة")
                url = URL(url, loc); conn.disconnect(); return@repeat
            }
            if (code !in 200..299) throw IllegalStateException("تعذر تحميل القائمة (HTTP $code)")
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()
            return parse(text)
        }
        throw IllegalStateException("إعادة توجيه كثيرة")
    }

    fun parse(text: String): List<Channel> {
        val result = mutableListOf<Channel>()
        var name = ""; var logo = ""; var group = "عام"; var pending = false
        val attr = Regex("""([\w-]+)="([^"]*)"""")
        for (raw in text.lineSequence()) {
            val line = raw.trim(); if (line.isEmpty()) continue
            when {
                line.startsWith("#EXTINF", true) -> {
                    val attrs = attr.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    logo = attrs["tvg-logo"] ?: ""
                    group = attrs["group-title"]?.ifBlank { "عام" } ?: "عام"
                    name = line.substringAfterLast(",", "").trim().ifBlank { attrs["tvg-name"] ?: "قناة" }
                    pending = true
                }
                line.startsWith("#EXTGRP:", true) -> group = line.substringAfter(":").trim().ifBlank { "عام" }
                line.startsWith("#") -> Unit
                pending -> {
                    result += Channel(name, line, logo, group)
                    pending = false; name = ""; logo = ""; group = "عام"
                    if (result.size >= 10000) break
                }
            }
        }
        return result.distinctBy { it.url }
    }
}
