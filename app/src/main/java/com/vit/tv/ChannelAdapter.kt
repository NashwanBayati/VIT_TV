package com.vit.tv

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class ChannelAdapter(
    private val items: List<Channel>,
    private val onFocus: ((Channel) -> Unit)? = null,
    private val onChanged: (() -> Unit)? = null
) : RecyclerView.Adapter<ChannelAdapter.Holder>() {
    class Holder(v: View) : RecyclerView.ViewHolder(v) {
        val logo: ImageView = v.findViewById(R.id.logo)
        val name: TextView = v.findViewById(R.id.name)
        val group: TextView = v.findViewById(R.id.group)
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_channel, parent, false))
    override fun getItemCount() = items.size
    override fun onBindViewHolder(h: Holder, position: Int) {
        val ch = items[position]
        val fav = Store.favorites(h.itemView.context).contains(ch.url)
        h.name.text = if (fav) "★ ${ch.name}" else ch.name
        h.group.text = ch.group
        if (ch.logo.isNotBlank()) Glide.with(h.logo).load(ch.logo).fitCenter().into(h.logo)
        else h.logo.setImageResource(R.drawable.ic_launcher)
        h.itemView.setOnFocusChangeListener { v, focused ->
            v.animate().scaleX(if (focused) 1.06f else 1f).scaleY(if (focused) 1.06f else 1f).setDuration(120).start()
            if (focused) onFocus?.invoke(ch)
        }
        h.itemView.setOnClickListener { v ->
            Playlist.channels = items
            v.context.startActivity(Intent(v.context, PlayerActivity::class.java).apply {
                putExtra("index", position); putExtra("name", ch.name); putExtra("url", ch.url)
                putExtra("logo", ch.logo); putExtra("group", ch.group)
            })
        }
        h.itemView.setOnLongClickListener { v ->
            val added = Store.toggleFavorite(v.context, ch)
            Toast.makeText(v.context, if (added) "أضيفت إلى المفضلة ★" else "حذفت من المفضلة", Toast.LENGTH_SHORT).show()
            onChanged?.invoke(); true
        }
    }
}
