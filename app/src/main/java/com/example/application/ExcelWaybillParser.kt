package com.example.application

import android.content.Context
import android.net.Uri
import android.util.Log
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.DateUtil
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class ParsedWaybill(
    val date: LocalDate,
    val supplierName: String,
    val items: List<ParsedWaybillItem>
)

data class ParsedWaybillItem(
    val number: Int,
    val productName: String,
    val article: String,
    val quantity: Int
)

class ExcelWaybillParser {

    companion object {
        private const val TAG = "ExcelWaybillParser"
    }

    fun parse(context: Context, uri: Uri): ParsedWaybill? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val workbook = WorkbookFactory.create(input)
                val sheet = workbook.getSheetAt(0)

                var date: LocalDate? = null
                var supplierName: String? = null
                val items = mutableListOf<ParsedWaybillItem>()
                var headerRowIndex = -1

                for (rowIndex in 0..sheet.lastRowNum) {
                    val row = sheet.getRow(rowIndex) ?: continue
                    val firstCell = getStringCell(row.getCell(0)).trim()

                    when {
                        firstCell.equals("Дата", true) -> {
                            val dateCell = row.getCell(1)
                            date = parseDateCell(dateCell)
                            Log.d(TAG, "Дата: $date")
                        }
                        firstCell.equals("Поставщик", true) -> {
                            supplierName = getStringCell(row.getCell(1)).trim()
                            Log.d(TAG, "Поставщик: $supplierName")
                        }
                        firstCell.equals("Номер", true) -> {
                            headerRowIndex = rowIndex
                            Log.d(TAG, "Заголовок таблицы на строке $rowIndex")
                        }
                        headerRowIndex >= 0 && rowIndex > headerRowIndex -> {
                            val number = getIntCell(row.getCell(0))
                            val name = getStringCell(row.getCell(1)).trim()
                            val article = getStringCell(row.getCell(2)).trim()
                            val qty = getIntCell(row.getCell(3))

                            if (article.isNotEmpty() && qty > 0) {
                                items.add(
                                    ParsedWaybillItem(
                                        number = number,
                                        productName = name,
                                        article = article,
                                        quantity = qty
                                    )
                                )
                            }
                        }
                    }
                }

                workbook.close()

                if (date == null || supplierName == null || items.isEmpty()) {
                    Log.e(TAG, "Не удалось разобрать файл: date=$date, supplier=$supplierName, items=${items.size}")
                    null
                } else {
                    ParsedWaybill(date, supplierName, items)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка парсинга Excel: ${e.message}", e)
            null
        }
    }

    private fun parseDateCell(cell: Cell?): LocalDate? {
        if (cell == null) return null
        return try {
            if (cell.cellType == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
                cell.localDateTimeCellValue.toLocalDate()
            } else {
                val text = getStringCell(cell).trim()
                parseDateString(text)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Не удалось разобрать дату: ${e.message}")
            null
        }
    }

    private fun parseDateString(raw: String): LocalDate? {
        val formats = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
            "dd.MM.yyyy",
            "dd/MM/yyyy",
            "dd-MM-yyyy"
        )
        for (fmt in formats) {
            try {
                val formatter = DateTimeFormatter.ofPattern(fmt)
                return LocalDate.parse(raw.take(fmt.length), formatter)
            } catch (_: Exception) { }
        }
        return try { LocalDate.parse(raw) } catch (_: Exception) { null }
    }

    private fun getStringCell(cell: Cell?): String {
        if (cell == null) return ""
        return when (cell.cellType) {
            CellType.STRING -> cell.stringCellValue
            CellType.NUMERIC -> {
                if (DateUtil.isCellDateFormatted(cell)) {
                    cell.localDateTimeCellValue.toString()
                } else {
                    val num = cell.numericCellValue
                    if (num == num.toLong().toDouble()) num.toLong().toString() else num.toString()
                }
            }
            CellType.BOOLEAN -> cell.booleanCellValue.toString()
            CellType.FORMULA -> try { cell.stringCellValue } catch (_: Exception) { cell.cellFormula }
            else -> ""
        }
    }

    private fun getIntCell(cell: Cell?): Int {
        if (cell == null) return 0
        return when (cell.cellType) {
            CellType.NUMERIC -> cell.numericCellValue.toInt()
            CellType.STRING -> cell.stringCellValue.trim().toIntOrNull() ?: 0
            else -> 0
        }
    }
}