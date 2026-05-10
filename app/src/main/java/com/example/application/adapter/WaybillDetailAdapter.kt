package com.example.application.adapter

import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.application.R
import com.example.application.db.PostgresClient.WaybillItem

class WaybillDetailAdapter(
    private var items: List<WaybillItem>
) : RecyclerView.Adapter<WaybillDetailAdapter.ViewHolder>() {

    private val quantities = mutableMapOf<Int, String>()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val articleText: TextView = view.findViewById(R.id.tvArticle)
        val productNameText: TextView = view.findViewById(R.id.tvProductName)
        val quantityEdit: EditText = view.findViewById(R.id.etQuantity)
        private var textWatcher: TextWatcher? = null

        fun bind(item: WaybillItem, position: Int, quantity: String?, onQuantityChanged: (Int, String) -> Unit) {
            articleText.text = item.article
            productNameText.text = item.productName

            // Удаляем старый TextWatcher
            textWatcher?.let { quantityEdit.removeTextChangedListener(it) }

            // Устанавливаем значение
            quantityEdit.setText(quantity ?: "")

            // Создаем новый TextWatcher
            textWatcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    onQuantityChanged(position, s.toString())
                }
            }

            textWatcher?.let { quantityEdit.addTextChangedListener(it) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_waybill_detail, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val currentQuantity = quantities[position] ?: ""

        holder.bind(item, position, currentQuantity) { pos, newQuantity ->
            quantities[pos] = newQuantity
        }
    }

    fun getQuantities(): List<String> {
        return items.indices.map { index ->
            quantities[index] ?: ""
        }
    }

    fun submitList(newItems: List<WaybillItem>) {
        items = newItems
        quantities.clear()
        notifyDataSetChanged()
    }
}