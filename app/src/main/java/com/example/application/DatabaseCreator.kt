package com.example.application

import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException

class DatabaseCreator {
    private val url = "jdbc:postgresql://localhost:5432/TRPK"
    private val user = "postgres"
    private val password = "89246092949"

    fun createTables() {
        val createTableQueries = listOf(
            """
            CREATE TABLE IF NOT EXISTS supplier (
                id SERIAL PRIMARY KEY,
                name VARCHAR(255) NOT NULL,
                phone VARCHAR(50),
                contact_person VARCHAR(255)
            )
            """,

            """
            CREATE TABLE IF NOT EXISTS product (
                id SERIAL PRIMARY KEY,
                name VARCHAR(255) NOT NULL,
                stock INTEGER DEFAULT 0,
                barcode VARCHAR(100) UNIQUE,
                article VARCHAR(100) UNIQUE,
                supplier_id INTEGER REFERENCES supplier(id) ON DELETE SET NULL
            )
            """,

            """
            CREATE TABLE IF NOT EXISTS cell (
                id SERIAL PRIMARY KEY,
                status VARCHAR(100),
                sector VARCHAR(100)
            )
            """,

            """
            CREATE TABLE IF NOT EXISTS product_cell (
                product_id INTEGER REFERENCES product(id) ON DELETE CASCADE,
                cell_id INTEGER REFERENCES cell(id) ON DELETE CASCADE,
                PRIMARY KEY (product_id, cell_id)
            )
            """,

            """
            CREATE TABLE IF NOT EXISTS client (
                id SERIAL PRIMARY KEY,
                full_name VARCHAR(255) NOT NULL,
                passport VARCHAR(50) UNIQUE,
                phone VARCHAR(50),
                email VARCHAR(255)
            )
            """,

            """
            CREATE TABLE IF NOT EXISTS collector (
                id SERIAL PRIMARY KEY,
                full_name VARCHAR(255) NOT NULL,
                login VARCHAR(100) UNIQUE NOT NULL,
                password VARCHAR(255) NOT NULL,
                phone VARCHAR(50)
            )
            """,

            """
            CREATE TABLE IF NOT EXISTS orders (
                id SERIAL PRIMARY KEY,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                completion_date TIMESTAMP,
                client_id INTEGER REFERENCES client(id) ON DELETE CASCADE,
                collector_id INTEGER REFERENCES collector(id) ON DELETE SET NULL,
                status VARCHAR(50) DEFAULT 'NEW'
            )
            """,

            """
            CREATE TABLE IF NOT EXISTS order_product (
                order_id INTEGER REFERENCES orders(id) ON DELETE CASCADE,
                product_id INTEGER REFERENCES product(id) ON DELETE CASCADE,
                quantity INTEGER NOT NULL DEFAULT 1,
                PRIMARY KEY (order_id, product_id)
            )
            """
        )

        var connection: Connection? = null
        try {
            Class.forName("org.postgresql.Driver")
            connection = DriverManager.getConnection(url, user, password)
            println("Connected to database")

            createTableQueries.forEach { query ->
                connection.prepareStatement(query).execute()
                println("Table created successfully")
            }

            println("All tables have been created")

        } catch (e: ClassNotFoundException) {
            println("PostgreSQL driver not found: ${e.message}")
        } catch (e: SQLException) {
            println("Database error: ${e.message}")
        } finally {
            connection?.close()
        }
    }
}

fun main() {
    val dbCreator = DatabaseCreator()
    dbCreator.createTables()
}