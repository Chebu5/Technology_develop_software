package com.example.application

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.example.application.fragment.ReceptionFragment

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Пример перехода на фрагмент по кнопке
        findViewById<Button>(R.id.btn_reception).setOnClickListener {
            val receptionFragment = ReceptionFragment() // Убедитесь, что класс создан
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, receptionFragment)
                .addToBackStack(null)
                .commit()
        }
    }
}