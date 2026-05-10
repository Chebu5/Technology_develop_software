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
            val fragment = WaybillDetailFragment().apply {
                arguments = Bundle().apply {
                    putString("date", w.date.toString())
                    putString("supplier_name", w.supplierName)
                    putInt("supplier_id", w.supplierId)  // Добавляем supplier_id
                    putSerializable("items", ArrayList(w.items))
                }
            }

            (fragmentActivity as? androidx.appcompat.app.AppCompatActivity)?.supportFragmentManager?.beginTransaction()
                ?.replace(R.id.fragment_container, fragment)
                ?.addToBackStack(null)
                ?.commit()
        }
    }

    fun submitList(newItems: List<GroupedWaybill>) {
        items = newItems
        notifyDataSetChanged()
    }
}