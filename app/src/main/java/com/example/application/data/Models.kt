package com.example.application.data
import java.time.LocalDate
import java.time.LocalDateTime

// Suppliers table
data class Supplier(
    val id: Long? = null,
    val name: String,
    val contactPerson: String? = null,
    val supplierCode: String,
    val phone: String? = null
)

// Products (articles) table
data class Product(
    val productId: Int? = null,
    val articleCode: String,
    val name: String,
    val quantity: Int = 0,
    val barcode: String? = null,
    val supplierId: Int? = null,
    val locationId: Int? = null,
    val floorSector: String? = null // CHAR(1): 'А', 'Б', 'В', 'Г', 'Д'
) {
    init {
        // Валидация значения (только если не null)
        floorSector?.let { sector ->
            require(sector.length == 1 && sector in "АБВГД") {
                "floorSector must be one of: А, Б, В, Г, Д (single character)"
            }
        }
    }
}

// Storage locations table
data class StorageLocation(
    val locationId: Int? = null,
    val row: String? = null,
    val floor: String? = null,
    val cell: String? = null,
    val sector: String? = null,
    val status: String = "0"
) {
    init {
        require(status in listOf("0", "1", "2")) {
            "Status must be '0', '1', or '2', got: $status"
        }
    }
}
data class AcceptanceAct(
    val id: Long,
    val fileName: String,
    val mimeType: String,
    val fileSize: Long,
    val actDate: LocalDate?,
    val description: String?,
    val createdAt: String
)
// Waybill table
data class Waybill(
    val waybillId: Int? = null,
    val date: LocalDate = LocalDate.now(),
    val supplierId: Int? = null,
    val article: String,
    val productName: String,
    val quantity: Int,
    val isProcessed: Boolean = false,
    val enteredQuantity: Int = 0
) {
    init {
        require(quantity > 0) { "Количество должно быть положительным" }
    }
}
