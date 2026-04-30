package com.example.application

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException

class MainActivity : Activity() {

    private val url = "jdbc:postgresql://Your_ip:5432/your_database"
    private val user = "your_user"
    private val password = "your_password"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val textView = TextView(this).apply {
            text = "Creating tables...\nPlease wait"
            textSize = 14f
            gravity = android.view.Gravity.CENTER
            setPadding(32, 32, 32, 32)
        }
        setContentView(textView)

        Thread {
            val result = createTables()
            runOnUiThread {
                textView.text = result
                Toast.makeText(this, if (result.contains("")) "Success!" else "Failed", Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun createTables(): String {
        val queries = listOf(
            "CREATE TABLE IF NOT EXISTS supplier (id SERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL, phone VARCHAR(50), contact_person VARCHAR(255))",
            "CREATE TABLE IF NOT EXISTS product (id SERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL, stock INTEGER DEFAULT 0, barcode VARCHAR(100) UNIQUE, article VARCHAR(100) UNIQUE, supplier_id INTEGER REFERENCES supplier(id) ON DELETE SET NULL)",
            "CREATE TABLE IF NOT EXISTS cell (id SERIAL PRIMARY KEY, status VARCHAR(100), sector VARCHAR(100))",
            "CREATE TABLE IF NOT EXISTS product_cell (product_id INTEGER REFERENCES product(id) ON DELETE CASCADE, cell_id INTEGER REFERENCES cell(id) ON DELETE CASCADE, PRIMARY KEY (product_id, cell_id))",
            "CREATE TABLE IF NOT EXISTS client (id SERIAL PRIMARY KEY, full_name VARCHAR(255) NOT NULL, passport VARCHAR(50) UNIQUE, phone VARCHAR(50), email VARCHAR(255))",
            "CREATE TABLE IF NOT EXISTS collector (id SERIAL PRIMARY KEY, full_name VARCHAR(255) NOT NULL, login VARCHAR(100) UNIQUE NOT NULL, password VARCHAR(255) NOT NULL, phone VARCHAR(50))",
            "CREATE TABLE IF NOT EXISTS orders (id SERIAL PRIMARY KEY, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, completion_date TIMESTAMP, client_id INTEGER REFERENCES client(id) ON DELETE CASCADE, collector_id INTEGER REFERENCES collector(id) ON DELETE SET NULL, status VARCHAR(50) DEFAULT 'NEW')",
            "CREATE TABLE IF NOT EXISTS order_product (order_id INTEGER REFERENCES orders(id) ON DELETE CASCADE, product_id INTEGER REFERENCES product(id) ON DELETE CASCADE, quantity INTEGER NOT NULL DEFAULT 1, PRIMARY KEY (order_id, product_id))"
        )

        var connection: Connection? = null
        return try {
            Class.forName("org.postgresql.Driver")
            connection = DriverManager.getConnection(url, user, password)

            queries.forEach { query ->
                connection.prepareStatement(query).execute()
            }

            """
            SUCCESS!
            
            All 8 tables created:
            • supplier
            • product
            • cell
            • product_cell
            • client
            • collector
            • orders
            • order_product
            """.trimIndent()

        } catch (e: ClassNotFoundException) {
            " Driver not found!\n\nAdd PostgreSQL dependency to build.gradle"
        } catch (e: SQLException) {
            """
             DATABASE ERROR
            
            ${e.message}
            
            Check:
            1️ Phone and PC in same Wi-Fi
            2️ PostgreSQL IP is correct: 192.168.0.104
            3 PostgreSQL accepts connections
            4 Firewall allows port 5432
            """.trimIndent()
        } catch (e: Exception) {
            "ERROR: ${e.message}"
        } finally {
            connection?.close()
        }
    }
}