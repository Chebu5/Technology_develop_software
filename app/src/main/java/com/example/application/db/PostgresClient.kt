package com.example.application.db

import android.util.Log
import com.example.application.data.Product
import com.example.application.data.StorageLocation
import com.example.application.data.StoragePlacement
import com.example.application.data.Supplier
import com.example.application.data.Waybill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager
import java.sql.Types
import java.time.LocalDate

class PostgresClient {

    private val host = "10.136.62.154"
    private val port = 5432
    private val database = "TRPK"
    private val user = "postgres"
    private val password = "89246092949"

    private val url = "jdbc:postgresql://$host:$port/$database"

    private fun getConnection(): Connection {
        Class.forName("org.postgresql.Driver")
        return DriverManager.getConnection(url, user, password)
    }

    suspend fun getSupplierByCode(supplierCode: String): Supplier? {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    "SELECT supplier_id, name, contact_person, supplier_code, phone FROM supplier WHERE supplier_code = ?"
                )
                statement.setString(1, supplierCode)
                val rs = statement.executeQuery()

                if (rs.next()) {
                    Supplier(
                        id = rs.getLong("supplier_id"),
                        name = rs.getString("name"),
                        contactPerson = rs.getString("contact_person"),
                        supplierCode = rs.getString("supplier_code"),
                        phone = rs.getString("phone")
                    )
                } else null
            } finally {
                connection.close()
            }
        }
    }

    // ==================== PRODUCT METHODS ====================

    suspend fun getProductByArticleCode(articleCode: String): Product? {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    "SELECT product_id, article_code, name, quantity, barcode, supplier_id, location_id, floor_sector FROM product WHERE article_code = ?"
                )
                statement.setString(1, articleCode)
                val rs = statement.executeQuery()

                if (rs.next()) {
                    val locationId = rs.getObject("location_id") as? Int
                    val floorSector = rs.getString("floor_sector")

                    Product(
                        productId = rs.getInt("product_id"),
                        articleCode = rs.getString("article_code"),
                        name = rs.getString("name"),
                        quantity = rs.getInt("quantity"),
                        barcode = rs.getString("barcode"),
                        supplierId = rs.getObject("supplier_id") as? Int,
                        locationId = locationId,
                        floorSector = floorSector
                    )
                } else null
            } catch (e: Exception) {
                e.printStackTrace()
                null
            } finally {
                connection.close()
            }
        }
    }

    suspend fun createProduct(product: Product) {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    """INSERT INTO product 
                       (article_code, name, quantity, barcode, supplier_id, location_id, floor_sector) 
                       VALUES (?, ?, ?, ?, ?, ?, ?)"""
                )
                statement.setString(1, product.articleCode)
                statement.setString(2, product.name)
                statement.setInt(3, product.quantity)
                statement.setString(4, product.barcode)
                statement.setObject(5, product.supplierId)
                statement.setObject(6, product.locationId)
                statement.setString(7, product.floorSector)
                statement.executeUpdate()
                // Обновление статуса ячейки теперь делает триггер в БД
            } finally {
                connection.close()
            }
        }
    }

    suspend fun updateProductLocation(productId: Int, locationId: Int?, floorSector: String?): Boolean {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                require(!(locationId != null && floorSector != null)) {
                    "Cannot set both locationId and floorSector"
                }

                val statement = connection.prepareStatement("""
                    UPDATE product 
                    SET location_id = ?, floor_sector = ?
                    WHERE product_id = ?
                """)
                statement.setObject(1, locationId)
                statement.setString(2, floorSector)
                statement.setInt(3, productId)

                val rowsUpdated = statement.executeUpdate()
                rowsUpdated > 0
            } catch (e: Exception) {
                e.printStackTrace()
                false
            } finally {
                connection.close()
            }
        }
    }

    suspend fun getProductsByLocationId(locationId: Int): List<Product> {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement("""
                    SELECT product_id, article_code, name, quantity, barcode, supplier_id, floor_sector, location_id
                    FROM product 
                    WHERE location_id = ?
                    ORDER BY name
                """)
                statement.setInt(1, locationId)
                val resultSet = statement.executeQuery()

                val products = mutableListOf<Product>()
                while (resultSet.next()) {
                    products.add(
                        Product(
                            productId = resultSet.getInt("product_id"),
                            articleCode = resultSet.getString("article_code"),
                            name = resultSet.getString("name"),
                            quantity = resultSet.getInt("quantity"),
                            barcode = resultSet.getString("barcode"),
                            supplierId = resultSet.getObject("supplier_id") as? Int,
                            floorSector = resultSet.getString("floor_sector"),
                            locationId = resultSet.getInt("location_id")
                        )
                    )
                }
                products
            } finally {
                connection.close()
            }
        }
    }

    suspend fun getProductsByFloorSector(floorSector: String): List<Product> {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement("""
                    SELECT product_id, article_code, name, quantity, barcode, supplier_id, floor_sector, location_id
                    FROM product 
                    WHERE floor_sector = ?
                    ORDER BY name
                """)
                statement.setString(1, floorSector)
                val resultSet = statement.executeQuery()

                val products = mutableListOf<Product>()
                while (resultSet.next()) {
                    products.add(
                        Product(
                            productId = resultSet.getInt("product_id"),
                            articleCode = resultSet.getString("article_code"),
                            name = resultSet.getString("name"),
                            quantity = resultSet.getInt("quantity"),
                            barcode = resultSet.getString("barcode"),
                            supplierId = resultSet.getObject("supplier_id") as? Int,
                            floorSector = resultSet.getString("floor_sector"),
                            locationId = resultSet.getObject("location_id") as? Int
                        )
                    )
                }
                products
            } finally {
                connection.close()
            }
        }
    }

    suspend fun getAllStorageLocations(): List<StorageLocation> {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement("""
                    SELECT location_id, row, floor, cell, sector, status 
                    FROM storage_location 
                    ORDER BY row, floor::int, cell::int, sector::int
                """)
                val resultSet = statement.executeQuery()

                val locations = mutableListOf<StorageLocation>()
                while (resultSet.next()) {
                    locations.add(
                        StorageLocation(
                            locationId = resultSet.getInt("location_id"),
                            row = resultSet.getString("row"),
                            floor = resultSet.getString("floor"),
                            cell = resultSet.getString("cell"),
                            sector = resultSet.getString("sector"),
                            status = resultSet.getString("status") ?: "0"
                        )
                    )
                }
                locations
            } finally {
                connection.close()
            }
        }
    }

    suspend fun getAllStorageLocationsSimple(): List<Pair<Int, String>> {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement("""
                    SELECT location_id, row, floor, cell, sector 
                    FROM storage_location 
                    ORDER BY row, floor::int, cell::int, sector::int
                """)
                val resultSet = statement.executeQuery()

                val locations = mutableListOf<Pair<Int, String>>()
                while (resultSet.next()) {
                    val id = resultSet.getInt("location_id")
                    val name = "Ряд: ${resultSet.getString("row")} | " +
                            "Этаж: ${resultSet.getString("floor")} | " +
                            "Стеллаж: ${resultSet.getString("cell")} | " +
                            "Сектор: ${resultSet.getString("sector")}"
                    locations.add(Pair(id, name))
                }
                locations
            } finally {
                connection.close()
            }
        }
    }

    suspend fun getStorageLocationInfo(row: String, floor: String, cell: String, sector: String): Pair<Int, String>? {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    "SELECT location_id, status FROM storage_location WHERE row = ? AND floor = ? AND cell = ? AND sector = ?"
                )
                statement.setString(1, row)
                statement.setString(2, floor)
                statement.setString(3, cell)
                statement.setString(4, sector)
                val rs = statement.executeQuery()

                if (rs.next()) {
                    Pair(rs.getInt("location_id"), rs.getString("status"))
                } else {
                    null
                }
            } finally {
                connection.close()
            }
        }
    }

    suspend fun updateStorageLocationStatus(locationId: Int, newStatus: String): Int? {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    "UPDATE storage_location SET status = ? WHERE location_id = ? RETURNING location_id"
                )
                statement.setString(1, newStatus)
                statement.setInt(2, locationId)
                val rs = statement.executeQuery()

                if (rs.next()) {
                    rs.getInt("location_id")
                } else {
                    null
                }
            } finally {
                connection.close()
            }
        }
    }

    suspend fun addWaybill(waybill: Waybill) {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    """INSERT INTO waybill 
                       (date, supplier_id, article, product_name, quantity) 
                       VALUES (?, ?, ?, ?, ?)"""
                )
                statement.setObject(1, waybill.date, Types.DATE)
                statement.setObject(2, waybill.supplierId)
                statement.setString(3, waybill.article)
                statement.setString(4, waybill.productName)
                statement.setInt(5, waybill.quantity)
                statement.executeUpdate()
            } finally {
                connection.close()
            }
        }
    }

    suspend fun updateWaybillItemQuantity(article: String, quantity: Int, date: LocalDate, supplierId: Int) {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    """
                    UPDATE waybill 
                    SET quantity = ? 
                    WHERE article = ? AND date = ? AND supplier_id = ?
                    """
                )
                statement.setInt(1, quantity)
                statement.setString(2, article)
                statement.setObject(3, date, Types.DATE)
                statement.setInt(4, supplierId)
                statement.executeUpdate()
            } finally {
                connection.close()
            }
        }
    }

    data class GroupedWaybill(
        val date: LocalDate,
        val supplierId: Int,
        val supplierName: String,
        val supplierCode: String,
        val items: List<WaybillItem>,
        val totalQuantity: Int
    )

    data class WaybillItem(
        val article: String,
        val productName: String,
        val quantity: Int
    )

    suspend fun getGroupedWaybills(): List<GroupedWaybill> {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    """
                    SELECT 
                        w.date,
                        w.article,
                        w.product_name,
                        w.quantity,
                        COALESCE(s.name, 'Неизвестный поставщик') AS supplier_name,
                        COALESCE(s.supplier_code, '---') AS supplier_code,
                        s.supplier_id
                    FROM waybill w
                    LEFT JOIN supplier s ON w.supplier_id = s.supplier_id
                    ORDER BY w.date DESC, supplier_name
                    """
                )
                val rs = statement.executeQuery()

                val grouped = mutableMapOf<Pair<LocalDate, Int>, MutableList<WaybillItem>>()
                val supplierInfo = mutableMapOf<Pair<LocalDate, Int>, Triple<String, String, Int>>()

                while (rs.next()) {
                    val sqlDate = rs.getDate("date")
                    val date = LocalDate.parse(sqlDate.toString())
                    val supplierId = rs.getInt("supplier_id")
                    val supplierName = rs.getString("supplier_name")
                    val supplierCode = rs.getString("supplier_code")

                    val key = Pair(date, supplierId)

                    supplierInfo[key] = Triple(supplierName, supplierCode, supplierId)

                    grouped.getOrPut(key) { mutableListOf() }.add(
                        WaybillItem(
                            article = rs.getString("article").replace("-", ""),
                            productName = rs.getString("product_name"),
                            quantity = rs.getInt("quantity")
                        )
                    )
                }

                grouped.map { (key, items) ->
                    val (date, supplierId) = key
                    val (supplierName, supplierCode, _) = supplierInfo[key] ?: Triple("Неизвестный", "---", 0)
                    GroupedWaybill(
                        date = date,
                        supplierId = supplierId,
                        supplierName = supplierName,
                        supplierCode = supplierCode,
                        items = items,
                        totalQuantity = items.sumOf { it.quantity }
                    )
                }.sortedWith(compareByDescending<GroupedWaybill> { it.date }.thenBy { it.supplierName })

            } catch (e: Exception) {
                e.printStackTrace()
                emptyList()
            } finally {
                connection.close()
            }
        }
    }

    // ==================== ADDITIONAL PRODUCT METHODS ====================

    suspend fun getProductByBarcode(barcode: String): Product? {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    "SELECT product_id, article_code, name, quantity, barcode, supplier_id, location_id, floor_sector FROM product WHERE barcode = ?"
                )
                statement.setString(1, barcode)
                val rs = statement.executeQuery()

                if (rs.next()) {
                    Product(
                        productId = rs.getInt("product_id"),
                        articleCode = rs.getString("article_code"),
                        name = rs.getString("name"),
                        quantity = rs.getInt("quantity"),
                        barcode = rs.getString("barcode"),
                        supplierId = rs.getObject("supplier_id") as? Int,
                        locationId = rs.getObject("location_id") as? Int,
                        floorSector = rs.getString("floor_sector")
                    )
                } else null
            } catch (e: Exception) {
                e.printStackTrace()
                null
            } finally {
                connection.close()
            }
        }
    }

    suspend fun updateProductQuantity(productId: Int, newQuantity: Int): Boolean {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    "UPDATE product SET quantity = ? WHERE product_id = ?"
                )
                statement.setInt(1, newQuantity)
                statement.setInt(2, productId)
                val rowsUpdated = statement.executeUpdate()
                rowsUpdated > 0
            } catch (e: Exception) {
                e.printStackTrace()
                false
            } finally {
                connection.close()
            }
        }
    }

    suspend fun updateWaybillProcessingStatus(
        article: String,
        date: LocalDate,
        supplierId: Int,
        isProcessed: Boolean,
        enteredQuantity: Int
    ): Boolean {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                Log.d("PostgresClient", "=== updateWaybillProcessingStatus ===")
                Log.d("PostgresClient", "article: $article")
                Log.d("PostgresClient", "date: $date")
                Log.d("PostgresClient", "supplierId: $supplierId")
                Log.d("PostgresClient", "isProcessed: $isProcessed")
                Log.d("PostgresClient", "enteredQuantity: $enteredQuantity")

                val statement = connection.prepareStatement(
                    """UPDATE waybill 
                       SET is_processed = ?, 
                           entered_quantity = ?
                       WHERE article = ? AND date = ? AND supplier_id = ?"""
                )
                statement.setBoolean(1, isProcessed)
                statement.setInt(2, enteredQuantity)
                statement.setString(3, article)
                statement.setObject(4, date, Types.DATE)
                statement.setInt(5, supplierId)

                val rowsUpdated = statement.executeUpdate()
                Log.d("PostgresClient", "Затронуто строк: $rowsUpdated")
                return@withContext rowsUpdated > 0
            } catch (e: Exception) {
                Log.e("PostgresClient", "Ошибка: ${e.message}")
                e.printStackTrace()
                return@withContext false
            } finally {
                connection.close()
            }
        }
    }

    suspend fun getProcessingStates(waybillDate: LocalDate, supplierId: Int): Map<String, Pair<Boolean, Int>> {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                Log.d("PostgresClient", "=== getProcessingStates ===")
                Log.d("PostgresClient", "waybillDate: $waybillDate")
                Log.d("PostgresClient", "supplierId: $supplierId")

                val statement = connection.prepareStatement(
                    "SELECT article, is_processed, entered_quantity FROM waybill WHERE date = ? AND supplier_id = ?"
                )
                statement.setObject(1, waybillDate, Types.DATE)
                statement.setInt(2, supplierId)

                val rs = statement.executeQuery()

                val result = mutableMapOf<String, Pair<Boolean, Int>>()
                while (rs.next()) {
                    val article = rs.getString("article")
                    val isProcessed = rs.getBoolean("is_processed")
                    val enteredQuantity = rs.getInt("entered_quantity")
                    result[article] = Pair(isProcessed, enteredQuantity)
                    Log.d("PostgresClient", "Загружено: article=$article, isProcessed=$isProcessed, enteredQuantity=$enteredQuantity")
                }
                return@withContext result
            } catch (e: Exception) {
                Log.e("PostgresClient", "Ошибка: ${e.message}")
                e.printStackTrace()
                return@withContext emptyMap()
            } finally {
                connection.close()
            }
        }
    }
    // Получить ячейку по ID
    suspend fun getStorageLocationById(locationId: Int): StorageLocation? {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
                val statement = connection.prepareStatement(
                    "SELECT location_id, row, floor, cell, sector, status FROM storage_location WHERE location_id = ?"
                )
                statement.setInt(1, locationId)
                val rs = statement.executeQuery()

                if (rs.next()) {
                    StorageLocation(
                        locationId = rs.getInt("location_id"),
                        row = rs.getString("row"),
                        floor = rs.getString("floor"),
                        cell = rs.getString("cell"),
                        sector = rs.getString("sector"),
                        status = rs.getString("status")
                    )
                } else null
            } finally {
                connection.close()
            }
        }
    }
}