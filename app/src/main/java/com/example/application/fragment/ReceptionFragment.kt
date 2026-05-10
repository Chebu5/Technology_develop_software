package com.example.application.fragment

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.application.R
import com.example.application.adapter.WaybillAdapter
import com.example.application.db.PostgresClient
import kotlinx.coroutines.launch

class ReceptionFragment : Fragment(R.layout.fragment_reception) {

    private val db = PostgresClient()
    private lateinit var adapter: WaybillAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerWaybills)

        adapter = WaybillAdapter(emptyList(), requireActivity())
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        loadWaybills()
    }

    private fun loadWaybills() {
        lifecycleScope.launch {
            try {
                val waybills = db.getGroupedWaybills()
                adapter.submitList(waybills)
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), "Ошибка загрузки: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}