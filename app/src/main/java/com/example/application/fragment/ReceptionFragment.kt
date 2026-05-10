package com.example.application.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.application.R
import com.example.application.adapter.WaybillAdapter
import com.example.application.db.PostgresClient
import kotlinx.coroutines.launch

class ReceptionFragment : Fragment(R.layout.fragment_reception) {

    private val db = PostgresClient()
    private lateinit var adapter: WaybillAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerWaybills)


        // Инициализация адаптера ДО того, как он понадобится
        adapter = WaybillAdapter(emptyList(), requireActivity())
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter  // ← Убедитесь, что адаптер установлен


        refreshWaybills()
    }

    private fun openCamera() {
        val cameraFragment = ReceptionCameraFragment()
        cameraFragment.setBarcodeCallback { article, supplierCode ->
            processScannedBarcode(article, supplierCode)
        }
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, cameraFragment)
            .addToBackStack(null)
            .commit()
    }

    private fun processScannedBarcode(article: String, supplierCode: String) {
        lifecycleScope.launch {
            try {
                val existingProduct = db.getProductByArticleCode(article)
                if (existingProduct != null) {
                    showAddQuantityDialog(existingProduct, supplierCode)
                } else {
                    Toast.makeText(requireContext(), "Товар не найден", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun showAddQuantityDialog(product: com.example.application.data.Product, supplierCode: String) {
        val quantityInput = android.widget.EditText(requireContext()).apply {
            hint = "Количество"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Добавить товар")
            .setMessage("${product.name}\nАртикул: ${product.articleCode}")
            .setView(quantityInput)
            .setPositiveButton("Добавить") { _, _ ->
                val quantity = quantityInput.text.toString().toIntOrNull()
                if (quantity != null && quantity > 0) {
                    lifecycleScope.launch {
                        val supplier = db.getSupplierByCode(supplierCode)
                        if (supplier != null) {
                            val waybill = com.example.application.data.Waybill(
                                supplierId = supplier.id?.toInt(),
                                article = product.articleCode,
                                productName = product.name,
                                quantity = quantity,
                                date = java.time.LocalDate.now()
                            )
                            db.addWaybill(waybill)
                            refreshWaybills()
                            Toast.makeText(requireContext(), "Добавлено", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    fun refreshWaybills() {
        lifecycleScope.launch {
            try {
                val waybills = db.getGroupedWaybills()
                adapter.submitList(waybills)
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}