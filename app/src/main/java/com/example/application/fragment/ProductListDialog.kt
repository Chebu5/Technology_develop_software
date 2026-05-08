// ProductListDialog.kt
package com.example.application.fragment

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.application.data.Product

class ProductListDialog : DialogFragment() {

    private var products: List<Product> = emptyList()
    private var title: String = ""

    companion object {
        fun newInstance(products: List<Product>, title: String): ProductListDialog {
            val dialog = ProductListDialog()
            dialog.products = products
            dialog.title = title
            return dialog
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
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
                val productCard = LinearLayout(requireContext()).apply {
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

                val nameText = TextView(requireContext()).apply {
                    text = "📦 ${product.name}"
                    textSize = 16f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setTextColor(Color.parseColor("#333333"))
                }
                productCard.addView(nameText)

                val detailsText = TextView(requireContext()).apply {
                    text = """
                        Артикул: ${product.articleCode}
                        Количество: ${product.quantity} шт.
                        Штрих-код: ${product.barcode ?: "—"}
                    """.trimIndent()
                    textSize = 14f
                    setTextColor(Color.parseColor("#666666"))
                    setPadding(0, 8, 0, 0)
                }
                productCard.addView(detailsText)

                container.addView(productCard)
            }
        }

        scrollView.addView(container)
        return scrollView
    }
}