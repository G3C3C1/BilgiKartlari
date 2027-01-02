package com.alge.quickcard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/** [count] seçili moddaki kart sayısı, [known]/[total] konunun genel öğrenme durumu. */
data class TopicRow(
    val name: String,
    val count: Int,
    val known: Int,
    val total: Int,
    val showKnown: Boolean
)

class TopicAdapter(
    private val onClick: (String) -> Unit
) : RecyclerView.Adapter<TopicAdapter.TopicViewHolder>() {

    private var rows: List<TopicRow> = emptyList()

    fun submit(newRows: List<TopicRow>) {
        if (newRows == rows) return
        rows = newRows
        @Suppress("NotifyDataSetChanged")
        notifyDataSetChanged()
    }

    class TopicViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTopicName: TextView = itemView.findViewById(R.id.tvTopicName)
        val tvTopicCount: TextView = itemView.findViewById(R.id.tvTopicCount)
        val emblem: EmblemView = itemView.findViewById(R.id.emblem)
        val railTop: View? = itemView.findViewById(R.id.railTop)
        val railBottom: View? = itemView.findViewById(R.id.railBottom)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TopicViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_topic, parent, false)
        return TopicViewHolder(view)
    }

    override fun onBindViewHolder(holder: TopicViewHolder, position: Int) {
        val row = rows[position]
        val style = TopicStyle.of(row.name)
        holder.tvTopicName.text = style.title ?: row.name
        holder.tvTopicCount.text =
            if (row.showKnown && row.known > 0) "${row.count} kart, ${row.known} öğrenildi" else "${row.count} kart"
        val ratio = if (row.total == 0) 0f else row.known / row.total.toFloat()
        holder.emblem.bind(style.label, style.icon, ratio, animate = true)
        holder.railTop?.visibility = if (position == 0) View.INVISIBLE else View.VISIBLE
        holder.railBottom?.visibility = if (position == rows.lastIndex) View.INVISIBLE else View.VISIBLE
        holder.itemView.setOnClickListener { onClick(row.name) }
    }

    override fun getItemCount(): Int = rows.size
}
