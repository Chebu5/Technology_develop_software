package com.example.application

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.application.db.PostgresClient
import com.example.application.fragment.CellContentFragment
import com.example.application.fragment.ReceptionFragment
import com.example.application.fragment.SavedActsFragment
import com.example.application.ExcelWaybillParser
import com.example.application.ParsedWaybill
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val db = PostgresClient()
    private val excelParser = ExcelWaybillParser()

    // Открытие системного файлового менеджера для выбора .xlsx
    private val openExcelLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            importFromExcel(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Кнопка для приемки
        findViewById<Button>(R.id.btn_reception).setOnClickListener {
            val receptionFragment = ReceptionFragment()
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, receptionFragment)
                .addToBackStack(null)
                .commit()
        }

        // Кнопка для просмотра содержимого ячеек
        findViewById<Button>(R.id.btn_cell_content).setOnClickListener {
            val cellContentFragment = CellContentFragment()
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, cellContentFragment)
                .addToBackStack(null)
                .commit()
        }

        // Кнопка сохранённых актов
        findViewById<Button>(R.id.btn_saved_acts).setOnClickListener {
            val savedActsFragment = SavedActsFragment()
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, savedActsFragment)
                .addToBackStack(null)
                .commit()
        }

        // Кнопка импорта Excel
        findViewById<Button>(R.id.btn_import_excel).setOnClickListener {
            // Разрешаем выбрать xlsx/xls; некоторые файловые менеджеры
            // не понимают MIME, поэтому добавляем "*/*"
            openExcelLauncher.launch(
                arrayOf(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "application/vnd.ms-excel",
                    "*/*"
                )
            )
        }
    }

    // ==================== ИМПОРТ EXCEL ====================

    private fun importFromExcel(uri: Uri) {
        lifecycleScope.launch {
            Toast.makeText(this@MainActivity, "Читаем файл...", Toast.LENGTH_SHORT).show()

            val parsed: ParsedWaybill? = excelParser.parse(this@MainActivity, uri)
            if (parsed == null) {
                Toast.makeText(
                    this@MainActivity,
                    "Не удалось прочитать файл. Проверьте формат.",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }

            // Ищем поставщика по имени из Excel
            val supplier = db.getSupplierByName(parsed.supplierName)
            if (supplier == null || supplier.id == null) {
                Toast.makeText(
                    this@MainActivity,
                    "Поставщик «${parsed.supplierName}» не найден в базе",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }

            val supplierId = supplier.id.toInt()

            // Проверяем, нет ли уже такой накладной
            val exists = db.waybillExists(parsed.date, supplierId)
            if (exists) {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Накладная уже существует")
                    .setMessage(
                        "Накладная от ${parsed.date} от «${supplier.name}» уже есть в базе.\n\n" +
                                "Добавить ещё одну?"
                    )
                    .setPositiveButton("Добавить") { _, _ ->
                        showImportConfirmation(parsed, supplierId)
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            } else {
                showImportConfirmation(parsed, supplierId)
            }
        }
    }

    private fun showImportConfirmation(parsed: ParsedWaybill, supplierId: Int) {
        val preview = parsed.items.joinToString("\n") {
            "• ${it.article} — ${it.productName} — ${it.quantity} шт."
        }

        AlertDialog.Builder(this)
            .setTitle("Импорт накладной")
            .setMessage(
                "Дата: ${parsed.date}\n" +
                        "Поставщик: ${parsed.supplierName}\n" +
                        "Позиций: ${parsed.items.size}\n\n" +
                        preview
            )
            .setPositiveButton("Импортировать") { _, _ ->
                saveParsedWaybill(parsed, supplierId)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun saveParsedWaybill(parsed: ParsedWaybill, supplierId: Int) {
        lifecycleScope.launch {
            val items = parsed.items.map {
                PostgresClient.WaybillItem(
                    article = it.article,
                    productName = it.productName,
                    quantity = it.quantity
                )
            }

            val ok = db.addWaybillBatch(parsed.date, supplierId, items)
            if (ok) {
                Toast.makeText(
                    this@MainActivity,
                    "Импортировано ${items.size} позиций",
                    Toast.LENGTH_LONG
                ).show()
                Log.d("MainActivity", "Накладная импортирована успешно")
            } else {
                Toast.makeText(
                    this@MainActivity,
                    "Ошибка при сохранении накладной",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}