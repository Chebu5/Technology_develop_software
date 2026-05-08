// CellContentFragment.kt (обновленный с кликами)
package com.example.application.fragment

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.application.db.PostgresClient
import com.example.application.data.StorageLocation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CellContentFragment : Fragment() {

    private lateinit var containerCells: LinearLayout
    private val scope = CoroutineScope(Dispatchers.Main)
    private lateinit var postgresClient: PostgresClient

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        postgresClient = PostgresClient()

        // Создаем ScrollView
        val scrollView = ScrollView(requireContext()).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#F5F5F5"))
        }

        // Создаем основной контейнер
        val mainContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 24)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // Заголовок
        val titleText = TextView(requireContext()).apply {
            text = "🗄️ Складские стеллажи"
            textSize = 24f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 32)
            gravity = android.view.Gravity.CENTER
        }
        mainContainer.addView(titleText)

        // Легенда
        val legendTitle = TextView(requireContext()).apply {
            text = "Легенда:"
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 16)
        }
        mainContainer.addView(legendTitle)

        // Цветовая легенда
        val legendContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        legendContainer.addView(createLegendItem("#99CC00", "Свободна"))
        legendContainer.addView(createLegendItem("#FFB347", "Частично"))
        legendContainer.addView(createLegendItem("#FF6B6B", "Занята"))

        mainContainer.addView(legendContainer)

        // Разделитель
        val divider = View(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
            )
            setBackgroundColor(Color.parseColor("#CCCCCC"))
        }
        mainContainer.addView(divider)

        // Контейнер для стеллажей
        containerCells = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        mainContainer.addView(containerCells)

        scrollView.addView(mainContainer)

        // Загружаем данные
        scope.launch {
            loadCells()
        }

        return scrollView
    }
    fun refreshData() {
        scope.launch {
            loadCells()
        }
    }
    private fun createLegendItem(color: String, label: String): LinearLayout {
        return LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            gravity = android.view.Gravity.CENTER

            val colorView = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(40, 40).apply {
                    setMargins(0, 0, 8, 0)
                }
                setBackgroundColor(Color.parseColor(color))
            }
            addView(colorView)

            val textView = TextView(requireContext()).apply {
                text = label
                textSize = 12f
            }
            addView(textView)
        }
    }

    private suspend fun loadCells() {
        try {
            val cells = withContext(Dispatchers.IO) {
                postgresClient.getAllStorageLocations()
            }
            displayCells(cells)
        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "Ошибка загрузки: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun displayCells(cells: List<StorageLocation>) {
        if (::containerCells.isInitialized) {
            containerCells.removeAllViews()
        }

        // Группировка по row, floor, cell
        val groupedCells = cells.groupBy {
            Triple(it.row ?: "", it.floor ?: "", it.cell ?: "")
        }

        // Сначала выводим все стеллажи
        for ((location, locationCells) in groupedCells) {
            val (row, floor, cell) = location

            // Карточка стеллажа
            val cellCard = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 16, 24, 16)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 8, 0, 8)
                }
                setBackgroundColor(Color.WHITE)
            }

            // Заголовок стеллажа (адрес)
            val titleText = TextView(requireContext()).apply {
                text = "📍 Ряд: $row | Этаж: $floor | Стеллаж: $cell"
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 0, 12)
                setTextColor(Color.parseColor("#333333"))
            }
            cellCard.addView(titleText)

            // Секции внутри стеллажа
            for (storageCell in locationCells) {
                val statusColor = getStatusColor(storageCell.status)
                val statusText = getStatusText(storageCell.status)

                val sectionView = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(16, 12, 16, 12)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(0, 8, 0, 8)
                    }
                    setBackgroundColor(statusColor)
                    isClickable = true
                    setOnClickListener {
                        scope.launch {
                            showProductsForLocation(storageCell.locationId)
                        }
                    }
                }

                val sectionInfo = TextView(requireContext()).apply {
                    text = "Сектор: ${storageCell.sector} | Статус: $statusText"
                    textSize = 14f
                    setPadding(8, 4, 8, 4)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    setTextColor(Color.BLACK)
                }

                sectionView.addView(sectionInfo)
                cellCard.addView(sectionView)
            }

            containerCells.addView(cellCard)
        }

        // Разделитель перед напольными секторами
        val separator = View(requireContext()).apply {
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                2
            )
            params.setMargins(0, 32, 0, 32)
            layoutParams = params
            setBackgroundColor(Color.parseColor("#CCCCCC"))
        }
        containerCells.addView(separator)

        // Заголовок для напольных секторов
        val floorSectorHeader = TextView(requireContext()).apply {
            text = "🏭 Напольные сектора"
            textSize = 20f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(Color.parseColor("#2196F3"))
            setPadding(0, 0, 0, 16)
        }
        containerCells.addView(floorSectorHeader)

        // Получаем уникальные ряды (напольные сектора) из данных
        val floorSectors = cells.mapNotNull { it.row }.distinct().sortedWith(compareBy {
            when(it) {
                "А" -> 1
                "Б" -> 2
                "В" -> 3
                "Г" -> 4
                "Д" -> 5
                else -> 6
            }
        })

        // Выводим каждый напольный сектор отдельно
        for (sector in floorSectors) {
            val sectorCard = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 16, 24, 16)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 8, 0, 8)
                layoutParams = params
                setBackgroundColor(Color.parseColor("#E3F2FD"))
                isClickable = true
                setOnClickListener {
                    scope.launch {
                        showProductsForFloorSector(sector)
                    }
                }
            }

            val sectorText = TextView(requireContext()).apply {
                text = "📦 Напольный сектор: $sector"
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(Color.parseColor("#1976D2"))
                setPadding(0, 0, 0, 8)
            }
            sectorCard.addView(sectorText)

            containerCells.addView(sectorCard)
        }
    }

    private suspend fun showProductsForLocation(locationId: Int?) {
        if (locationId == null) {
            Toast.makeText(requireContext(), "ID локации не указан", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val products = withContext(Dispatchers.IO) {
                postgresClient.getProductsByLocationId(locationId)
            }

            val dialog = ProductListDialog.newInstance(
                products,
                "Товары в секторе #$locationId"
            )
            dialog.show(parentFragmentManager, "products_dialog")

        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "Ошибка загрузки товаров: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private suspend fun showProductsForFloorSector(floorSector: String) {
        try {
            val products = withContext(Dispatchers.IO) {
                postgresClient.getProductsByFloorSector(floorSector)
            }

            val dialog = ProductListDialog.newInstance(
                products,
                "Товары в напольном секторе $floorSector"
            )
            dialog.show(parentFragmentManager, "products_dialog")

        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "Ошибка загрузки товаров: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun getStatusColor(status: String): Int {
        return when (status) {
            "0" -> Color.parseColor("#99CC00")
            "1" -> Color.parseColor("#FFB347")
            "2" -> Color.parseColor("#FF6B6B")
            else -> Color.LTGRAY
        }
    }

    private fun getStatusText(status: String): String {
        return when (status) {
            "0" -> "Свободна 🟢"
            "1" -> "Частично занята 🟡"
            "2" -> "Занята 🔴"
            else -> "Неизвестно"
        }
    }
}