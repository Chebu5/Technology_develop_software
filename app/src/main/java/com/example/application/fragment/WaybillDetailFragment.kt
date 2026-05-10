package com.example.application.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.application.R
import com.example.application.adapter.WaybillDetailAdapter  // Добавьте этот импорт
import com.example.application.db.PostgresClient
import com.example.application.db.PostgresClient.WaybillItem
import kotlinx.coroutines.launch

class WaybillDetailFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: WaybillDetailAdapter
    private lateinit var saveButton: Button
    private lateinit var titleTextView: TextView

    private var date: String? = null
    private var supplierName: String? = null
    private var supplierId: Int? = null
    private var items: List<WaybillItem> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_waybill_detail, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        arguments?.let {
            date = it.getString("date")
            supplierName = it.getString("supplier_name")
            supplierId = it.getInt("supplier_id")
            items = it.getSerializable("items") as? List<WaybillItem> ?: emptyList()
        }

        initViews(view)
        setupRecyclerView()

        saveButton.setOnClickListener {
            saveQuantities()
        }
    }

    private fun initViews(view: View) {
        recyclerView = view.findViewById(R.id.recyclerWaybillItems)
        saveButton = view.findViewById(R.id.btnSaveQuantities)
        titleTextView = view.findViewById(R.id.tvTitle)

        titleTextView.text = "Накладная от $date\nПоставщик: $supplierName"
    }

    private fun setupRecyclerView() {
        adapter = WaybillDetailAdapter(items)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter
    }

    private fun saveQuantities() {
        val quantities = adapter.getQuantities()
        var hasChanges = false

        for ((index, quantityStr) in quantities.withIndex()) {
            if (quantityStr.isNotEmpty()) {
                val item = items[index]
                val quantity = quantityStr.toIntOrNull()
                if (quantity != null && quantity > 0) {
                    updateWaybillItemQuantity(item.article, quantity, date ?: "", supplierId ?: 0)
                    hasChanges = true
                }
            }
        }

        if (hasChanges) {
            Toast.makeText(requireContext(), "Количество сохранено", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        } else {
            Toast.makeText(requireContext(), "Нет данных для сохранения", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateWaybillItemQuantity(article: String, quantity: Int, date: String, supplierId: Int) {
        lifecycleScope.launch {
            val db = PostgresClient()
            db.updateWaybillItemQuantity(article, quantity, date, supplierId)
        }
    }
}