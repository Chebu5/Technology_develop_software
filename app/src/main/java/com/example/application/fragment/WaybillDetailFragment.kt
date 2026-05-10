package com.example.application.fragment

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.application.utils.WordGenerator
import java.io.File
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.application.R
import com.example.application.adapter.WaybillDetailAdapter
import com.example.application.data.Product
import com.example.application.data.StorageLocation
import com.example.application.db.PostgresClient
import com.example.application.db.PostgresClient.WaybillItem
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.Executors

class WaybillDetailFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: WaybillDetailAdapter
    private lateinit var saveButton: Button
    private lateinit var scanBarcodeButton: Button
    private lateinit var titleTextView: TextView
    private val db = PostgresClient()
    private var isScanning = false
    private var previewView: PreviewView? = null
    private var supplierCode: String? = null
    private var date: LocalDate? = null
    private var supplierName: String? = null
    private var supplierId: Int? = null
    private var items: MutableList<WaybillItem> = mutableListOf()

    private var processedItems = mutableSetOf<Int>()
    private var enteredQuantities = mutableMapOf<Int, Int>()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) startCamera() else Toast.makeText(context, "Нужен доступ к камере!", Toast.LENGTH_SHORT).show()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_waybill_detail, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        arguments?.let {
            date = (it.getSerializable("date") as? LocalDate) ?: LocalDate.now()
            supplierName = it.getString("supplier_name")
            supplierCode = it.getString("supplier_code")  // Получаем код поставщика
            supplierId = it.getInt("supplier_id")
            @Suppress("UNCHECKED_CAST")
            items = (it.getSerializable("items") as? List<WaybillItem> ?: emptyList()).toMutableList()
        }

        initViews(view)
        setupRecyclerView()
        loadSavedState()

        scanBarcodeButton.setOnClickListener {
            checkCameraPermissionAndStart()
        }

        saveButton.setOnClickListener {
            saveQuantities()
        }
    }
    private val TAG = "WaybillDetail"

    // В методе saveProcessingState:
    private fun saveProcessingState(article: String, isProcessed: Boolean, enteredQuantity: Int) {
        val cleanArticle = article.replace("-", "")
        Log.d(TAG, "=== saveProcessingState ===")
        Log.d(TAG, "Оригинальный артикул: $article")
        Log.d(TAG, "Очищенный артикул: $cleanArticle")
        Log.d(TAG, "isProcessed: $isProcessed")
        Log.d(TAG, "enteredQuantity: $enteredQuantity")
        Log.d(TAG, "date: $date")
        Log.d(TAG, "supplierId: $supplierId")

        lifecycleScope.launch {
            try {
                val result = db.updateWaybillProcessingStatus(
                    article = cleanArticle,
                    date = date ?: LocalDate.now(),
                    supplierId = supplierId ?: 0,
                    isProcessed = isProcessed,
                    enteredQuantity = enteredQuantity
                )
                Log.d(TAG, "Результат сохранения: $result")
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка сохранения: ${e.message}")
                e.printStackTrace()
            }
        }
    }
    private fun loadSavedState() {
        lifecycleScope.launch {
            try {
                val savedStates = db.getProcessingStates(date ?: LocalDate.now(), supplierId ?: 0)
                Log.d(TAG, "Загружено состояний из БД: ${savedStates.size}")

                for ((index, item) in items.withIndex()) {
                    // Пробуем найти как с дефисом, так и без
                    var state = savedStates[item.article]  // сначала ищем без дефиса (ART001)
                    if (state == null) {
                        // Если не нашли, ищем с дефисом (ART-001)
                        val articleWithDash = item.article.replace(Regex("(\\d+)$"), "-$1")
                        state = savedStates[articleWithDash]
                        Log.d(TAG, "Пробуем найти с дефисом: $articleWithDash -> ${state != null}")
                    }

                    // Также пробуем найти оригинальные артикулы из БД
                    if (state == null) {
                        for ((dbArticle, dbState) in savedStates) {
                            val cleanDbArticle = dbArticle.replace("-", "")
                            if (cleanDbArticle == item.article) {
                                state = dbState
                                Log.d(TAG, "Найдено совпадение через очистку: $dbArticle -> $cleanDbArticle")
                                break
                            }
                        }
                    }

                    if (state != null) {
                        val (isProcessed, enteredQuantity) = state
                        Log.d(TAG, "Найдено состояние для ${item.article}: isProcessed=$isProcessed, enteredQuantity=$enteredQuantity")

                        if (isProcessed && enteredQuantity > 0) {
                            processedItems.add(index)
                            enteredQuantities[index] = enteredQuantity
                            val updatedItem = item.copy(quantity = item.quantity + enteredQuantity)
                            items[index] = updatedItem
                            adapter.updateItem(index, updatedItem, enteredQuantity)
                            adapter.markAsProcessed(index, enteredQuantity, enteredQuantity)
                            Log.d(TAG, "Обновлен товар: ${item.article}, новое количество: ${updatedItem.quantity}")
                        }
                    } else {
                        Log.d(TAG, "Состояние не найдено для артикула ${item.article}")
                    }
                }

                adapter.submitList(items, processedItems, enteredQuantities)
                adapter.notifyDataSetChanged()

            } catch (e: Exception) {
                Log.e(TAG, "Ошибка загрузки: ${e.message}")
                e.printStackTrace()
            }
        }
    }
    private fun initViews(view: View) {
        recyclerView = view.findViewById(R.id.recyclerWaybillItems)
        saveButton = view.findViewById(R.id.btnSaveQuantities)
        scanBarcodeButton = view.findViewById(R.id.btnScanBarcode)  // Удалить эту строку
        titleTextView = view.findViewById(R.id.tvTitle)
        previewView = view.findViewById(R.id.previewView)

        titleTextView.text = "Накладная от $date\nПоставщик: $supplierName"
    }

    private fun setupRecyclerView() {
        adapter = WaybillDetailAdapter(items)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter
    }

    private fun checkCameraPermissionAndStart() {
        when {
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                startCamera()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun startCamera() {
        isScanning = true
        previewView?.visibility = View.VISIBLE

        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView?.surfaceProvider)
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                        if (isScanning) {
                            processBarcode(imageProxy)
                        } else {
                            imageProxy.close()
                        }
                    }
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun processBarcode(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null && isScanning) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            val scanner = BarcodeScanning.getClient()

            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        val rawValue = barcode.rawValue

                        if (rawValue != null && rawValue.contains("-") && isScanning) {
                            val parts = rawValue.split("-")
                            if (parts.size >= 2) {
                                val scannedArticle = parts[0]
                                val supplierCode = parts[1]

                                isScanning = false

                                activity?.runOnUiThread {
                                    stopCamera()
                                    processScannedBarcode(scannedArticle, supplierCode, rawValue)
                                }
                            }
                        }
                    }
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    private fun stopCamera() {
        previewView?.visibility = View.GONE
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            cameraProvider.unbindAll()
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun processScannedBarcode(scannedArticle: String, supplierCode: String, fullBarcode: String) {
        val index = items.indexOfFirst { it.article == scannedArticle }

        if (index != -1) {
            if (processedItems.contains(index)) {
                Toast.makeText(requireContext(),
                    "Товар ${items[index].productName} уже был обработан!",
                    Toast.LENGTH_LONG).show()
                isScanning = true
                startCamera()
                return
            }

            lifecycleScope.launch {
                val existingProduct = db.getProductByBarcode(fullBarcode)
                showDialogForProduct(index, items[index], supplierCode, fullBarcode, existingProduct)
            }
        } else {
            Toast.makeText(requireContext(),
                "Артикул $scannedArticle не найден в текущей накладной",
                Toast.LENGTH_LONG).show()
            isScanning = true
            startCamera()
        }
    }

    private fun showDialogForProduct(position: Int, item: WaybillItem, supplierCode: String, fullBarcode: String, existingProduct: Product?) {
        val quantityInput = EditText(requireContext()).apply {
            hint = "Введите количество для размещения"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        val savedQuantity = enteredQuantities[position] ?: 0
        if (savedQuantity > 0) {
            quantityInput.setText(savedQuantity.toString())
        }

        if (existingProduct != null) {
            android.app.AlertDialog.Builder(requireContext())
                .setTitle("Добавление товара на склад")
                .setMessage("Товар уже существует на складе!\n" +
                        "Товар: ${item.productName}\n" +
                        "Артикул: ${item.article}\n" +
                        "Текущее количество на складе: ${existingProduct.quantity} шт.\n\n" +
                        "Введите добавляемое количество:")
                .setView(quantityInput)
                .setPositiveButton("Добавить") { _, _ ->
                    val quantity = quantityInput.text.toString().toIntOrNull()
                    if (quantity != null && quantity > 0) {
                        lifecycleScope.launch {
                            try {
                                val supplier = db.getSupplierByCode(supplierCode)
                                if (supplier != null) {
                                    val newQuantity = existingProduct.quantity + quantity
                                    db.updateProductQuantity(existingProduct.productId!!, newQuantity)

                                    val updatedItem = item.copy(quantity = item.quantity + quantity)
                                    items[position] = updatedItem

                                    // ============ ЭТОТ БЛОК КОДА ============
                                    // Сохраняем в БД
                                    saveProcessingState(item.article, true, quantity)

                                    // И сразу обновляем локальное состояние
                                    processedItems.add(position)
                                    enteredQuantities[position] = quantity

                                    // Обновляем адаптер
                                    adapter.updateItem(position, updatedItem, quantity)
                                    adapter.markAsProcessed(position, quantity, quantity)
                                    // =====================================

                                    Toast.makeText(requireContext(),
                                        "Добавлено $quantity шт.\nОбщее количество на складе: $newQuantity",
                                        Toast.LENGTH_LONG).show()

                                    isScanning = true
                                    startCamera()
                                } else {
                                    Toast.makeText(requireContext(), "Поставщик не найден", Toast.LENGTH_LONG).show()
                                    isScanning = true
                                    startCamera()
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                                Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                                isScanning = true
                                startCamera()
                            }
                        }
                    } else {
                        Toast.makeText(requireContext(), "Введите корректное количество", Toast.LENGTH_SHORT).show()
                        isScanning = true
                        startCamera()
                    }
                }
                .setNegativeButton("Отмена") { _, _ ->
                    isScanning = true
                    startCamera()
                }
                .show()
        } else {
            showFullAddProductDialog(position, item, supplierCode, fullBarcode)
        }
    }
    private fun showFullAddProductDialog(position: Int, item: WaybillItem, supplierCode: String, fullBarcode: String) {
        val quantityInput = EditText(requireContext()).apply {
            hint = "Введите количество для размещения"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        val radioGroup = android.widget.RadioGroup(requireContext()).apply {
            orientation = android.widget.RadioGroup.HORIZONTAL
        }

        val radioCell = android.widget.RadioButton(requireContext()).apply {
            text = "Ячейка (стеллаж)"
            id = View.generateViewId()
        }

        val radioFloor = android.widget.RadioButton(requireContext()).apply {
            text = "Напольный сектор"
            id = View.generateViewId()
        }

        radioGroup.addView(radioCell)
        radioGroup.addView(radioFloor)
        radioCell.isChecked = true

        val cellLayout = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            visibility = View.VISIBLE
        }

        val rowInput = EditText(requireContext()).apply {
            hint = "Буква ряда (А, Б, В, Г, Д)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            filters = arrayOf(android.text.InputFilter.LengthFilter(1))
        }

        val floorInput = EditText(requireContext()).apply {
            hint = "Номер стеллажа (цифра)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        val cellInput = EditText(requireContext()).apply {
            hint = "Номер этажа (цифра)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        val sectorInput = EditText(requireContext()).apply {
            hint = "Номер сектора (цифра)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        cellLayout.addView(rowInput)
        cellLayout.addView(floorInput)
        cellLayout.addView(cellInput)
        cellLayout.addView(sectorInput)

        val floorSectorInput = EditText(requireContext()).apply {
            hint = "Напольный сектор (А, Б, В, Г, Д)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            filters = arrayOf(android.text.InputFilter.LengthFilter(1))
            visibility = View.GONE
        }

        radioCell.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                cellLayout.visibility = View.VISIBLE
                floorSectorInput.visibility = View.GONE
                floorSectorInput.text.clear()
            }
        }

        radioFloor.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                cellLayout.visibility = View.GONE
                floorSectorInput.visibility = View.VISIBLE
                rowInput.text.clear()
                floorInput.text.clear()
                cellInput.text.clear()
                sectorInput.text.clear()
            }
        }

        val mainLayout = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(50, 20, 50, 20)
            addView(quantityInput)
            addView(radioGroup)
            addView(cellLayout)
            addView(floorSectorInput)
        }

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Добавление нового товара на склад")
            .setMessage("Товар: ${item.productName}\nАртикул: ${item.article}\nШтрихкод: $fullBarcode")
            .setView(mainLayout)
            .setPositiveButton("Добавить") { _, _ ->
                val quantity = quantityInput.text.toString().toIntOrNull()

                if (quantity == null || quantity <= 0) {
                    Toast.makeText(requireContext(), "Введите корректное количество (больше 0)", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                lifecycleScope.launch {
                    try {
                        val supplier = db.getSupplierByCode(supplierCode)

                        if (supplier == null) {
                            Toast.makeText(requireContext(), "Поставщик с кодом $supplierCode не найден", Toast.LENGTH_LONG).show()
                            isScanning = true
                            startCamera()
                            return@launch
                        }

                        var locationId: Int? = null
                        var floorSector: String? = null

                        if (radioCell.isChecked) {
                            // Валидация для ячейки (стеллаж)
                            val row = rowInput.text.toString().uppercase().trim()
                            val floor = floorInput.text.toString().trim()
                            val cell = cellInput.text.toString().trim()
                            val sector = sectorInput.text.toString().trim()

                            // Проверка на пустые поля
                            if (row.isEmpty() || floor.isEmpty() || cell.isEmpty() || sector.isEmpty()) {
                                Toast.makeText(requireContext(), "Заполните все поля ячейки", Toast.LENGTH_SHORT).show()
                                isScanning = true
                                startCamera()
                                return@launch
                            }

                            // Проверка, что row - буква от А до Д
                            if (row.length != 1 || row !in "АБВГД") {
                                Toast.makeText(requireContext(), "Ряд должен быть одной буквой: А, Б, В, Г или Д", Toast.LENGTH_SHORT).show()
                                isScanning = true
                                startCamera()
                                return@launch
                            }

                            // Проверка, что floor, cell, sector - это цифры (как строка, но должны состоять только из цифр)
                            val floorPattern = floor.matches(Regex("^\\d+$"))
                            val cellPattern = cell.matches(Regex("^\\d+$"))
                            val sectorPattern = sector.matches(Regex("^\\d+$"))

                            if (!floorPattern || !cellPattern || !sectorPattern) {
                                Toast.makeText(requireContext(), "Номер стеллажа, этажа и сектора должны содержать только цифры", Toast.LENGTH_SHORT).show()
                                isScanning = true
                                startCamera()
                                return@launch
                            }

                            // Проверка, что числа больше 0
                            val floorNum = floor.toIntOrNull()
                            val cellNum = cell.toIntOrNull()
                            val sectorNum = sector.toIntOrNull()

                            if (floorNum == null || cellNum == null || sectorNum == null) {
                                Toast.makeText(requireContext(), "Номер стеллажа, этажа и сектора должны быть числами", Toast.LENGTH_SHORT).show()
                                isScanning = true
                                startCamera()
                                return@launch
                            }

                            if (floorNum <= 0 || cellNum <= 0 || sectorNum <= 0) {
                                Toast.makeText(requireContext(), "Номера стеллажа, этажа и сектора должны быть больше 0", Toast.LENGTH_SHORT).show()
                                isScanning = true
                                startCamera()
                                return@launch
                            }

                            val storageLocation = StorageLocation(
                                row = row,
                                floor = floor,      // Сохраняем как строку, но она состоит из цифр
                                cell = cell,        // Сохраняем как строку, но она состоит из цифр
                                sector = sector,    // Сохраняем как строку, но она состоит из цифр
                                status = "1"
                            )
                            locationId = db.createOrGetStorageLocation(storageLocation)

                        } else {
                            // Валидация для напольного сектора
                            floorSector = floorSectorInput.text.toString().uppercase().trim()

                            if (floorSector.isEmpty()) {
                                Toast.makeText(requireContext(), "Введите напольный сектор", Toast.LENGTH_SHORT).show()
                                isScanning = true
                                startCamera()
                                return@launch
                            }

                            if (floorSector.length != 1 || floorSector !in "АБВГД") {
                                Toast.makeText(requireContext(), "Напольный сектор должен быть одной буквой: А, Б, В, Г или Д", Toast.LENGTH_SHORT).show()
                                isScanning = true
                                startCamera()
                                return@launch
                            }
                        }

                        val articleCode = item.article.replace("-", "")

                        val newProduct = Product(
                            articleCode = articleCode,
                            name = item.productName,
                            quantity = quantity,
                            barcode = fullBarcode,
                            supplierId = supplier.id?.toInt(),
                            locationId = locationId,
                            floorSector = floorSector
                        )
                        db.createProduct(newProduct)

                        val updatedItem = item.copy(quantity = item.quantity + quantity)
                        items[position] = updatedItem

                        // Сохраняем в БД
                        saveProcessingState(item.article, true, quantity)

                        // Обновляем локальное состояние
                        processedItems.add(position)
                        enteredQuantities[position] = quantity

                        // Обновляем адаптер
                        adapter.updateItem(position, updatedItem, quantity)
                        adapter.markAsProcessed(position, quantity, quantity)

                        val locationText = if (locationId != null) {
                            "Ячейка: ряд ${rowInput.text}, стеллаж ${floorInput.text}, этаж ${cellInput.text}, сектор ${sectorInput.text}"
                        } else {
                            "Сектор: $floorSector"
                        }
                        Toast.makeText(requireContext(),
                            "Новый товар добавлен на склад!\n$locationText\nКоличество: $quantity",
                            Toast.LENGTH_LONG).show()

                        isScanning = true
                        startCamera()

                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                        isScanning = true
                        startCamera()
                    }
                }
            }
            .setNegativeButton("Отмена") { _, _ ->
                isScanning = true
                startCamera()
            }
            .show()
    }

    private fun saveQuantities() {
        // Сохраняем количества из адаптера
        val quantities = adapter.getQuantities()
        var hasChanges = false

        for ((index, quantityStr) in quantities.withIndex()) {
            if (quantityStr.isNotEmpty() && !processedItems.contains(index)) {
                val item = items[index]
                val quantity = quantityStr.toIntOrNull()
                if (quantity != null && quantity > 0) {
                    updateWaybillItemQuantity(item.article, quantity, date ?: LocalDate.now(), supplierId ?: 0)
                    hasChanges = true
                }
            }
        }

        if (hasChanges) {
            Toast.makeText(requireContext(), "Количество сохранено", Toast.LENGTH_SHORT).show()
        }

        // Генерируем акт приёмки
        generateAcceptanceReport()
    }

    private fun generateAcceptanceReport() {
        try {
            // Получаем все отсканированные количества
            val actualQuantities = mutableMapOf<Int, Int>()
            for ((index, item) in items.withIndex()) {
                if (processedItems.contains(index)) {
                    actualQuantities[index] = enteredQuantities[index] ?: 0
                } else {
                    val quantityStr = adapter.getQuantities().getOrNull(index) ?: ""
                    val quantity = quantityStr.toIntOrNull() ?: 0
                    if (quantity > 0) {
                        actualQuantities[index] = quantity
                    }
                }
            }

            val wordGenerator = WordGenerator(requireContext())
            val file = wordGenerator.generateAcceptanceReport(
                date = date ?: LocalDate.now(),
                supplierName = supplierName ?: "Неизвестный",
                supplierCode = supplierCode ?: "---",  // Используем supplierCode из аргументов
                items = items,
                enteredQuantities = enteredQuantities,
                processedItems = processedItems
            )

            if (file != null) {
                showFileOpenDialog(file)
            } else {
                Toast.makeText(requireContext(), "Ошибка при создании акта приёмки", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun showFileOpenDialog(file: File) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Акт приёмки создан")
            .setMessage("Файл сохранен: ${file.name}\n\nОткрыть файл?")
            .setPositiveButton("Открыть") { _, _ ->
                openWordFile(file)
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun openWordFile(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.provider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(Intent.createChooser(intent, "Выберите приложение для открытия"))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Не найдено приложение для открытия .docx файлов", Toast.LENGTH_LONG).show()
        }
    }

    private fun updateWaybillItemQuantity(article: String, quantity: Int, date: LocalDate, supplierId: Int) {
        lifecycleScope.launch {
            db.updateWaybillItemQuantity(article, quantity, date, supplierId)
        }
    }
}