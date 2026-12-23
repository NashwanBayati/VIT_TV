package com.vit.tv

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SearchActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)
        val all = Store.loadChannels(this)
        val results = findViewById<RecyclerView>(R.id.results)
        results.layoutManager = GridLayoutManager(this, 5)
        fun show(q: String) {
            val filtered = if (q.isBlank()) all.take(200) else all.filter {
                it.name.contains(q, true) || it.group.contains(q, true)
            }.take(500)
            results.adapter = ChannelAdapter(filtered)
        }
        show("")
        findViewById<EditText>(R.id.query).addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = show(s?.toString()?.trim() ?: "")
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }
}
