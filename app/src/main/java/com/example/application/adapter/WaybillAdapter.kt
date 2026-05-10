package com.example.application.adapter

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.RecyclerView
import com.example.application.R
import com.example.application.db.PostgresClient.GroupedWaybill
import com.example.application.fragment.WaybillDetailFragment

class WaybillAdapter(
    private var items: List<GroupedWaybill> = emptyList(),
    private val fragmentActivity: FragmentActivity
) : RecyclerView.Adapter<WaybillAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val dateText: TextView = view.findViewById(R.id.dateText)
        val supplierText: TextView = view.findViewById(R.id.supplierText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_waybill, parent, false)
        return VH(view)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val w = items[position]
        holder.dateText.text = "Дата: ${w.date}"
        holder.supplierText.text = "Поставщик: ${w.supplierName}"

        holder.itemView.setOnClickListener {
            // Убираем дефис из артикулов при передаче
            val itemsWithoutDash = w.items.map { item ->
                item.copy(article = item.article.replace("-", ""))
            }

            val fragment = WaybillDetailFragment().apply {
                arguments = Bundle().apply {
                    putSerializable("date", w.date)
                    putString("supplier_name", w.supplierName)
                    putString("supplier_code", w.supplierCode)
                    putInt("supplier_id", w.supplierId)
                    putSerializable("items", ArrayList(itemsWithoutDash))
                }
            }

            fragmentActivity.supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit()
        }
    }

    fun submitList(newItems: List<GroupedWaybill>) {
        items = newItems
        notifyDataSetChanged()
    }
}