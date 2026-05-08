// ProductListDialog.kt
package com.example.application.fragment

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.application.data.Product
import com.example.application.db.PostgresClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProductListDialog : DialogFragment() {

    private var products: List<Product> = emptyList()
    private var title: String = ""
    private lateinit var postgresClient: PostgresClient
    private val scope = CoroutineScope(Dispatchers.Main)

    companion object {
        fun newInstance(products: List<Product>, title: String): ProductListDialog {
            val dialog = ProductListDialog()
            dialog.products = products
            dialog.title = title
            return dialog
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        postgresClient = PostgresClient()

        return AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setView(createProductListView())
            .setPositiveButton("Закрыть", null)
            .create()
    }

    private fun createProductListView(): ScrollView {
        val scrollView = ScrollView(requireContext()).apply {
            setPadding(16, 16, 16, 16)
        }

        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        if (products.isEmpty()) {
            val emptyText = TextView(requireContext()).apply {
                text = "📦 В этом месте нет товаров"
                textSize = 16f
                setPadding(16, 32, 16, 32)
                gravity = android.view.Gravity.CENTER
            }
            container.addView(emptyText)
        } else {
            for (product in products) {
                val productCard = createProductCard(product)
                container.addView(productCard)
            }
        }

        scrollView.addView(container)
        return scrollView
    }

    private fun createProductCard(product: Product): LinearLayout {
        val card = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 8, 0, 8)
            }
            setBackgroundColor(Color.WHITE)
        }

        // Название товара
        val nameText = TextView(requireContext()).apply {
            text = "📦 ${product.name}"
            textSize = 16f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(Color.parseColor("#333333"))
        }
        card.addView(nameText)

        // Детали товара
        val currentLocation = when {
            product.locationId != null -> "📍 Сектор #${product.locationId}"
            product.floorSector != null -> "🏭 Напольный сектор ${product.floorSector}"
            else -> "❓ Местоположение не указано"
        }

        val detailsText = TextView(requireContext()).apply {
            text = """
                Артикул: ${product.articleCode}
                Количество: ${product.quantity} шт.
                Штрих-код: ${product.barcode ?: "—"}
                Текущее расположение: $currentLocation
            """.trimIndent()
            textSize = 14f
            setTextColor(Color.parseColor("#666666"))
            setPadding(0, 8, 0, 8)
        }
        card.addView(detailsText)

        // Кнопка перемещения
        val moveButton = Button(requireContext()).apply {
            text = "🔄 Переместить товар"
            setBackgroundColor(Color.parseColor("#2196F3"))
            setTextColor(Color.WHITE)
            setPadding(16, 8, 16, 8)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 8
            }
            setOnClickListener {
                showMoveOptions(product)
            }
        }
        card.addView(moveButton)

        return card
    }

    private fun showMoveOptions(product: Product) {
        val options = arrayOf("📦 В сектор (стеллаж)", "🏭 В напольный сектор")

        AlertDialog.Builder(requireContext())
            .setTitle("Выберите новое местоположение для \"${product.name}\"")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showLocationPicker(product)
                    1 -> showFloorSectorPicker(product)
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showLocationPicker(product: Product) {
        scope.launch {
            try {
                val locations = withContext(Dispatchers.IO) {
                    postgresClient.getAllStorageLocationsSimple()
                }

                val locationNames = locations.map { it.second }.toTypedArray()
                val locationIds = locations.map { it.first }.toIntArray()

                AlertDialog.Builder(requireContext())
                    .setTitle("Выберите сектор (стеллаж)")
                    .setItems(locationNames) { _, which ->
                        val newLocationId = locationIds[which]
                        moveProductToLocation(product, newLocationId)
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Ошибка загрузки локаций: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showFloorSectorPicker(product: Product) {
        val floorSectors = arrayOf("А", "Б", "В", "Г", "Д")

        AlertDialog.Builder(requireContext())
            .setTitle("Выберите напольный сектор")
            .setItems(floorSectors) { _, which ->
                val newFloorSector = floorSectors[which]
                moveProductToFloorSector(product, newFloorSector)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun moveProductToLocation(product: Product, newLocationId: Int) {
        scope.launch {
            try {
                val success = withContext(Dispatchers.IO) {
                    postgresClient.updateProductLocation(
                        productId = product.productId!!,
                        locationId = newLocationId,
                        floorSector = null
                    )
                }

                if (success) {
                    Toast.makeText(requireContext(), "✅ Товар перемещен в сектор #$newLocationId", Toast.LENGTH_LONG).show()
                    dismiss()
                    // Обновляем родительский фрагмент
                    (parentFragment as? CellContentFragment)?.refreshData()
                } else {
                    Toast.makeText(requireContext(), "❌ Ошибка при перемещении", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun moveProductToFloorSector(product: Product, newFloorSector: String) {
        scope.launch {
            try {
                val success = withContext(Dispatchers.IO) {
                    postgresClient.updateProductLocation(
                        productId = product.productId!!,
                        locationId = null,
                        floorSector = newFloorSector
                    )
                }

                if (success) {
                    Toast.makeText(requireContext(), "✅ Товар перемещен в напольный сектор $newFloorSector", Toast.LENGTH_LONG).show()
                    dismiss()
                    // Обновляем родительский фрагмент
                    (parentFragment as? CellContentFragment)?.refreshData()
                } else {
                    Toast.makeText(requireContext(), "❌ Ошибка при перемещении", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}