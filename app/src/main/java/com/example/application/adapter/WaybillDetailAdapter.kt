package com.example.application.adapter

import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.application.R
import com.example.application.db.PostgresClient.WaybillItem

class WaybillDetailAdapter(
    private var items: List<WaybillItem>
) : RecyclerView.Adapter<WaybillDetailAdapter.ViewHolder>() {

    private val quantities = mutableMapOf<Int, String>()
    private val processedItems = mutableSetOf<Int>()
    private val addedQuantities = mutableMapOf<Int, Int>()
    private val enteredQuantities = mutableMapOf<Int, Int>()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val articleText: TextView = view.findViewById(R.id.tvArticle)
        val productNameText: TextView = view.findViewById(R.id.tvProductName)
        val statusIcon: TextView = view.findViewById(R.id.tvStatusIcon)
        val enteredQuantityText: TextView = view.findViewById(R.id.tvEnteredQuantity)

        private var textWatcher: TextWatcher? = null
        private var currentPosition: Int = RecyclerView.NO_POSITION
        private var onQuantityChangedListener: ((Int, String) -> Unit)? = null

        fun bind(
            item: WaybillItem,
            quantity: String?,
            isProcessed: Boolean,
            addedQuantity: Int,
            enteredQuantity: Int,
            position: Int,
            onQuantityChanged: (Int, String) -> Unit
        ) {
            currentPosition = position
            onQuantityChangedListener = onQuantityChanged

            articleText.text = item.article
            productNameText.text = item.productName


            if (enteredQuantity > 0) {
                enteredQuantityText.text = "+$enteredQuantity"
                enteredQuantityText.visibility = View.VISIBLE
            } else {
                enteredQuantityText.visibility = View.GONE
            }

            if (isProcessed) {
                statusIcon.text = "✓"
                statusIcon.setTextColor(ContextCompat.getColor(itemView.context, android.R.color.holo_green_dark))
                if (addedQuantity > 0) {
                    productNameText.text = "${item.productName} (+$addedQuantity шт.)"
                }
            } else {
                statusIcon.text = "○"
                statusIcon.setTextColor(ContextCompat.getColor(itemView.context, android.R.color.darker_gray))

            }

            textWatcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    onQuantityChangedListener?.invoke(currentPosition, s.toString())
                }
            }

        }

        fun unbind() {
            textWatcher = null
            onQuantityChangedListener = null
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_waybill_detail, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val quantity = quantities[position]
        val isProcessed = processedItems.contains(position)
        val addedQuantity = addedQuantities[position] ?: 0
        val enteredQuantity = enteredQuantities[position] ?: 0

        holder.bind(item, quantity, isProcessed, addedQuantity, enteredQuantity, position) { pos, newQuantity ->
            val isProc = processedItems.contains(pos)
            if (!isProc) {
                quantities[pos] = newQuantity
            }
        }
    }

    override fun onViewRecycled(holder: ViewHolder) {
        super.onViewRecycled(holder)
        holder.unbind()
    }

    override fun getItemCount(): Int = items.size

    fun markAsProcessed(position: Int, addedQuantity: Int, enteredQuantity: Int = 0) {
        processedItems.add(position)
        addedQuantities[position] = addedQuantity
        if (enteredQuantity > 0) {
            enteredQuantities[position] = enteredQuantity
        }
        notifyItemChanged(position)
    }

    fun updateEnteredQuantity(position: Int, enteredQuantity: Int) {
        enteredQuantities[position] = enteredQuantity
        notifyItemChanged(position)
    }

    fun updateItem(position: Int, newItem: WaybillItem, addedQuantity: Int) {
        if (position < items.size) {
            (items as MutableList)[position] = newItem
            if (addedQuantity > 0) {
                addedQuantities[position] = (addedQuantities[position] ?: 0) + addedQuantity
            }
            notifyItemChanged(position)
        }
    }

    fun getQuantities(): List<String> {
        return items.indices.map { index ->
            quantities[index] ?: ""
        }
    }

    fun getEnteredQuantities(): Map<Int, Int> {
        return enteredQuantities.toMap()
    }

    fun getProcessedItems(): Set<Int> {
        return processedItems.toSet()
    }

    fun getAddedQuantities(): Map<Int, Int> {
        return addedQuantities.toMap()
    }

    fun submitList(
        newItems: List<WaybillItem>,
        savedProcessedItems: Set<Int> = emptySet(),
        savedEnteredQuantities: Map<Int, Int> = emptyMap()
    ) {
        items = newItems
        quantities.clear()
        processedItems.clear()
        addedQuantities.clear()
        enteredQuantities.clear()
        processedItems.addAll(savedProcessedItems)
        enteredQuantities.putAll(savedEnteredQuantities)
        notifyDataSetChanged()
    }
}