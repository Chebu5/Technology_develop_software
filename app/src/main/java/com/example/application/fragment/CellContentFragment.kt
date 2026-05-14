package com.example.application.fragment

import android.app.AlertDialog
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
    private var currentLocationId: Int? = null
    private var currentLocationView: View? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        postgresClient = PostgresClient()

        val scrollView = ScrollView(requireContext()).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#F5F5F5"))
        }

        val mainContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 24)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val titleText = TextView(requireContext()).apply {
            text = "Складские стеллажи"
            textSize = 24f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 32)
            gravity = android.view.Gravity.CENTER
        }
        mainContainer.addView(titleText)

        val legendTitle = TextView(requireContext()).apply {
            text = "Легенда:"
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 16)
        }
        mainContainer.addView(legendTitle)

        val legendContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        legendContainer.addView(createLegendItem("#99CC00", "Свободна (0)"))
        legendContainer.addView(createLegendItem("#FFB347", "Частично занята (1)"))
        legendContainer.addView(createLegendItem("#FF6B6B", "Занята (2)"))

        mainContainer.addView(legendContainer)

        val divider = View(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
            )
            setBackgroundColor(Color.parseColor("#CCCCCC"))
        }
        mainContainer.addView(divider)

        containerCells = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        mainContainer.addView(containerCells)

        scrollView.addView(mainContainer)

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

        val groupedCells = cells.groupBy {
            Triple(it.row ?: "", it.floor ?: "", it.cell ?: "")
        }

        for ((location, locationCells) in groupedCells) {
            val (row, floor, cell) = location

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

            val titleText = TextView(requireContext()).apply {
                text = "Ряд: $row | Этаж: $cell | Стеллаж: $floor"
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 0, 12)
                setTextColor(Color.parseColor("#333333"))
            }
            cellCard.addView(titleText)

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
                    setOnLongClickListener {
                        // Долгое нажатие для изменения статуса
                        currentLocationId = storageCell.locationId
                        currentLocationView = this
                        showStatusChangeDialog(storageCell.locationId, storageCell.status)
                        true
                    }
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

        val floorSectorHeader = TextView(requireContext()).apply {
            text = "Напольные сектора"
            textSize = 20f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(Color.parseColor("#2196F3"))
            setPadding(0, 0, 0, 16)
        }
        containerCells.addView(floorSectorHeader)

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
                text = "Напольный сектор: $sector"
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(Color.parseColor("#1976D2"))
                setPadding(0, 0, 0, 8)
            }
            sectorCard.addView(sectorText)

            containerCells.addView(sectorCard)
        }
    }
    private fun showStatusChangeDialog(locationId: Int?, currentStatus: String) {
        if (locationId == null) {
            Toast.makeText(requireContext(), "ID локации не указан", Toast.LENGTH_SHORT).show()
            return
        }

        // Создаём кастомный layout для радиокнопок
        val radioGroup = android.widget.RadioGroup(requireContext())
        val radioButtons = mutableListOf<android.widget.RadioButton>()

        val statuses = listOf(
            Triple("0", "Свободна", "#99CC00"),
            Triple("1", "Частично занята", "#FFB347"),
            Triple("2", "Занята", "#FF6B6B")
        )

        for ((value, label, color) in statuses) {
            val radioButton = android.widget.RadioButton(requireContext()).apply {
                text = "$label ($value)"
                setTextColor(Color.BLACK)
                setPadding(50, 16, 16, 16)

                // Добавляем цветной индикатор
                val colorView = View(requireContext()).apply {
                    layoutParams = ViewGroup.LayoutParams(24, 24)
                    setBackgroundColor(Color.parseColor(color))
                }

                // Устанавливаем, выбран ли этот статус сейчас
                isChecked = currentStatus == value
            }
            radioButtons.add(radioButton)
            radioGroup.addView(radioButton)

            // Добавляем разделитель
            if (statuses.last() != Triple(value, label, color)) {
                val divider = View(requireContext()).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        1
                    )
                    setBackgroundColor(Color.parseColor("#CCCCCC"))
                }
                radioGroup.addView(divider)
            }
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Изменение статуса ячейки")
            .setMessage("Выберите новый статус для ячейки")
            .setView(radioGroup)
            .setPositiveButton("Применить") { dialog, _ ->
                val selectedIndex = radioGroup.checkedRadioButtonId
                if (selectedIndex != -1) {
                    val selectedButton = radioGroup.findViewById<android.widget.RadioButton>(selectedIndex)
                    val selectedText = selectedButton.text.toString()
                    val newStatus = when {
                        selectedText.contains("0") -> "0"
                        selectedText.contains("1") -> "1"
                        selectedText.contains("2") -> "2"
                        else -> currentStatus
                    }

                    // Запускаем обновление в фоне
                    scope.launch {
                        try {
                            val result = withContext(Dispatchers.IO) {
                                postgresClient.updateStorageLocationStatus(locationId, newStatus)
                            }

                            if (result != null) {
                                Toast.makeText(
                                    requireContext(),
                                    "Статус ячейки изменён на: ${selectedText}",
                                    Toast.LENGTH_SHORT
                                ).show()
                                refreshData()
                                dialog.dismiss()
                            } else {
                                Toast.makeText(
                                    requireContext(),
                                    "Ошибка при изменении статуса",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            Toast.makeText(
                                requireContext(),
                                "Ошибка: ${e.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                } else {
                    Toast.makeText(requireContext(), "Выберите статус", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        dialog.show()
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