package com.example.application.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.application.R
import com.example.application.data.AcceptanceAct
import java.time.format.DateTimeFormatter

class AcceptanceActAdapter(
    private val items: List<AcceptanceAct>,
    private val onClick: (AcceptanceAct) -> Unit
) : RecyclerView.Adapter<AcceptanceActAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvFileName: TextView = view.findViewById(R.id.tvFileName)
        val tvDescription: TextView = view.findViewById(R.id.tvDescription)
        val tvMeta: TextView = view.findViewById(R.id.tvMeta)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_acceptance_act, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val act = items[position]

        holder.tvFileName.text = act.fileName
        holder.tvDescription.text = act.description ?: "(без описания)"

        val dateStr = act.actDate?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) ?: "—"
        val sizeKb = act.fileSize / 1024
        holder.tvMeta.text = "Дата акта: $dateStr • Размер: ${sizeKb} КБ"

        holder.itemView.setOnClickListener { onClick(act) }
    }

    override fun getItemCount() = items.size
}