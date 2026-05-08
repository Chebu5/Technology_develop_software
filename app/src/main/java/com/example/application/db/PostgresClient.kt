// PostgresClient.kt - добавляем методы
package com.example.application.db

import com.example.application.data.Product
import com.example.application.data.StorageLocation
import com.example.application.data.Supplier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager

class PostgresClient {

    private val host = "192.168.0.105"
    private val port = 5432
    private val database = "TRPK"
    private val user = "postgres"
    private val password = "89246092949"

    private val url = "jdbc:postgresql://$host:$port/$database"

    private fun getConnection(): Connection {
        Class.forName("org.postgresql.Driver")
        return DriverManager.getConnection(url, user, password)
    }

    fun getAllSuppliers(): List<Supplier> {
        getConnection().use { conn ->
            val stmt = conn.createStatement()
            val rs = stmt.executeQuery(
                "SELECT supplier_id, name, contact_person, phone FROM supplier;"
            )

            val result = mutableListOf<Supplier>()
            while (rs.next()) {
                result.add(
                    Supplier(
                        id = rs.getLong("supplier_id"),
                        name = rs.getString("name"),
                        contactPerson = rs.getString("contact_person"),
                        phone = rs.getString("phone")
                    )
                )
            }
            return result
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

    // Получить товары по location_id (сектор)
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
                            supplierId = resultSet.getInt("supplier_id"),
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

    // Получить товары по floor_sector (напольный сектор)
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
                            supplierId = resultSet.getInt("supplier_id"),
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
    // PostgresClient.kt - добавляем методы
    suspend fun updateProductLocation(productId: Int, locationId: Int?, floorSector: String?): Boolean {
        return withContext(Dispatchers.IO) {
            val connection = getConnection()
            try {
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

    // Получить все доступные локации для перемещения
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
}