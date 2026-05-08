// com.example.application.adapter.SupplierAdapter
package com.example.application.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.application.R
import com.example.application.data.Supplier

class SupplierAdapter(
    private val suppliers: List<Supplier>
) : RecyclerView.Adapter<SupplierAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tv_supplier_name)
        val tvContact: TextView = itemView.findViewById(R.id.tv_contact_person)
        val tvPhone: TextView = itemView.findViewById(R.id.tv_phone)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_supplier, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = suppliers.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = suppliers[position]
        holder.tvName.text = item.name
        holder.tvContact.text = item.contactPerson ?: "—"
        holder.tvPhone.text = item.phone ?: "—"
    }
}