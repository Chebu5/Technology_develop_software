package com.example.application.fragment

import android.os.Bundle
import android.view.View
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
import java.time.LocalDate

class ReceptionListFragment : Fragment(R.layout.fragment_reception_list) {

    private val db = PostgresClient()
    private lateinit var adapter: WaybillAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerWaybills)


        adapter = WaybillAdapter(emptyList(), requireActivity())
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter


        refreshWaybills()
    }

    private fun openCameraForScanning() {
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
                    Toast.makeText(requireContext(), "Товар с артикулом $article не найден", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showAddQuantityDialog(product: com.example.application.data.Product, supplierCode: String) {
        val quantityInput = android.widget.EditText(requireContext()).apply {
            hint = "Введите количество"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Добавление товара")
            .setMessage("Товар: ${product.name}\nАртикул: ${product.articleCode}")
            .setView(quantityInput)
            .setPositiveButton("Добавить") { _, _ ->
                val quantity = quantityInput.text.toString().toIntOrNull()
                if (quantity != null && quantity > 0) {
                    lifecycleScope.launch {
                        try {
                            val supplier = db.getSupplierByCode(supplierCode)
                            if (supplier != null) {
                                val waybill = com.example.application.data.Waybill(
                                    supplierId = supplier.id?.toInt(),
                                    article = product.articleCode,
                                    productName = product.name,
                                    quantity = quantity,
                                    date = LocalDate.now()
                                )
                                db.addWaybill(waybill)
                                Toast.makeText(requireContext(), "Товар добавлен", Toast.LENGTH_SHORT).show()
                                refreshWaybills()
                            } else {
                                Toast.makeText(requireContext(), "Поставщик не найден", Toast.LENGTH_LONG).show()
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                } else {
                    Toast.makeText(requireContext(), "Введите корректное количество", Toast.LENGTH_SHORT).show()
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

                if (waybills.isEmpty()) {
                    Toast.makeText(requireContext(), "Нет накладных", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), "Ошибка загрузки: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}