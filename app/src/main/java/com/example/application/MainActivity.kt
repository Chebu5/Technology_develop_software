package com.example.application

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.example.application.fragment.CellContentFragment
import com.example.application.fragment.ReceptionFragment

class MainActivity : AppCompatActivity() {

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
    }
}