package com.example.application.data
import java.time.LocalDate
import java.time.LocalDateTime

// Clients table
data class Client(
    val clientId: Int? = null,
    val clientType: String? = null,
    val name: String? = null,
    val phone: String? = null
)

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

// Collectors table
data class Collector(
    val collectorId: Int? = null,
    val fullName: String,
    val login: String,
    val password: String
)

// Orders table
data class CustomerOrder(
    val orderId: Int? = null,
    val createdDate: LocalDateTime = LocalDateTime.now(),
    val completionDate: LocalDate? = null,
    val clientId: Int,
    val collectorId: Int? = null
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

// Order contents
data class OrderContent(
    val orderId: Int,
    val productId: Int,
    val quantity: Int
) {
    init {
        require(quantity > 0) { "Quantity must be positive" }
    }
}

// Article placement in storage
data class StoragePlacement(
    val placementId: Int? = null,
    val productId: Int,
    val locationId: Int? = null,
    val quantity: Int
)

