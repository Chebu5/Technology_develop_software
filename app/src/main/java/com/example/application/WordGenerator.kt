package com.example.application.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.example.application.db.PostgresClient.WaybillItem
import org.apache.poi.xwpf.usermodel.*
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class WordGenerator(private val context: Context) {

    fun generateAcceptanceReport(
        date: LocalDate,
        supplierName: String,
        supplierCode: String,
        items: List<WaybillItem>,
        enteredQuantities: Map<Int, Int>,
        processedItems: Set<Int>
    ): File? {
        return try {
            // Создаем документ
            val document = XWPFDocument()

            // Заголовок
            val title = document.createParagraph()
            title.setAlignment(ParagraphAlignment.CENTER)
            val titleRun = title.createRun()
            titleRun.setText("АКТ ПРИЁМКИ ТОВАРА")
            titleRun.setBold(true)
            titleRun.setFontSize(18)

            // Пустая строка
            document.createParagraph()

            // Информация о накладной
            val infoPara = document.createParagraph()
            infoPara.setAlignment(ParagraphAlignment.LEFT)
            val infoRun = infoPara.createRun()
            infoRun.setText("Дата: ${date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}")
            infoRun.addBreak()
            infoRun.setText("Поставщик: $supplierName")
            infoRun.addBreak()
            infoRun.setText("Код поставщика: $supplierCode")

            document.createParagraph()

            // Таблица
            val table = document.createTable(items.size + 1, 5)
            table.setWidth("100%")

            // Заголовки таблицы
            val headerRow = table.getRow(0)
            setCellText(headerRow.getCell(0), "№ п/п")
            setCellText(headerRow.getCell(1), "Артикул")
            setCellText(headerRow.getCell(2), "Наименование товара")
            setCellText(headerRow.getCell(3), "Количество в накладной")
            setCellText(headerRow.getCell(4), "Фактическое количество")

            // Заполняем данные
            var rowNum = 1
            var totalInWaybill = 0
            var totalActual = 0

            for ((index, item) in items.withIndex()) {
                val row = table.createRow()
                val actualQuantity = if (processedItems.contains(index)) {
                    enteredQuantities[index] ?: 0
                } else {
                    0
                }

                setCellText(row.getCell(0), rowNum.toString())
                setCellText(row.getCell(1), item.article)
                setCellText(row.getCell(2), item.productName)
                setCellText(row.getCell(3), item.quantity.toString())
                setCellText(row.getCell(4), actualQuantity.toString())

                totalInWaybill += item.quantity
                totalActual += actualQuantity
                rowNum++
            }

            // Добавляем строку с итогами
            val totalRow = table.createRow()
            setCellText(totalRow.getCell(0), "")
            setCellText(totalRow.getCell(1), "")
            setCellText(totalRow.getCell(2), "ИТОГО:")
            setCellText(totalRow.getCell(3), totalInWaybill.toString())
            setCellText(totalRow.getCell(4), totalActual.toString())

            document.createParagraph()

            // Подписи
            val signPara = document.createParagraph()
            signPara.setAlignment(ParagraphAlignment.LEFT)
            val signRun = signPara.createRun()
            signRun.setText("_________________________")
            signRun.addBreak()
            signRun.setText("(подпись кладовщика)")
            signRun.addBreak()
            signRun.addBreak()
            signRun.setText("_________________________")
            signRun.addBreak()
            signRun.setText("(подпись представителя поставщика)")

            // Сохраняем файл
            val fileName = "Акт_приёмки_${supplierCode}_${date.format(DateTimeFormatter.ofPattern("yyyyMMdd"))}.docx"
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)
            FileOutputStream(file).use { out ->
                document.write(out)
            }

            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun setCellText(cell: XWPFTableCell, text: String) {
        cell.setText(text)
        cell.setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER)
        val paragraph = cell.paragraphs[0]
        paragraph.setAlignment(ParagraphAlignment.LEFT)
        val run = paragraph.runs[0]
        run.setFontSize(12)
    }
}