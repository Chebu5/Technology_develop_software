package com.example.application.fragment

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.application.R
import com.example.application.adapter.AcceptanceActAdapter
import com.example.application.data.AcceptanceAct
import com.example.application.db.PostgresClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SavedActsFragment : Fragment() {

    private val TAG = "SavedActsFragment"
    private val db = PostgresClient()
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyText: TextView
    private lateinit var adapter: AcceptanceActAdapter
    private var acts: MutableList<AcceptanceAct> = mutableListOf()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_saved_acts, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerSavedActs)
        progressBar = view.findViewById(R.id.progressBar)
        emptyText = view.findViewById(R.id.tvEmpty)

        adapter = AcceptanceActAdapter(acts) { act -> openAct(act) }
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        loadActs()
    }

    private fun loadActs() {
        progressBar.visibility = View.VISIBLE
        emptyText.visibility = View.GONE

        lifecycleScope.launch {
            val loaded = db.getAcceptanceActs()
            acts.clear()
            acts.addAll(loaded)
            adapter.notifyDataSetChanged()

            progressBar.visibility = View.GONE
            emptyText.visibility = if (acts.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun openAct(act: AcceptanceAct) {
        progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            val result = db.getAcceptanceActFile(act.id)
            progressBar.visibility = View.GONE

            if (result == null) {
                Toast.makeText(requireContext(), "Не удалось загрузить файл", Toast.LENGTH_LONG).show()
                return@launch
            }

            val (fileName, fileData) = result

            try {
                // Сохраняем во временный кэш
                val cacheDir = File(requireContext().cacheDir, "acts")
                if (!cacheDir.exists()) cacheDir.mkdirs()
                val file = File(cacheDir, fileName)
                withContext(Dispatchers.IO) {
                    file.writeBytes(fileData)
                }

                val uri = FileProvider.getUriForFile(
                    requireContext(),
                    "${requireContext().packageName}.provider",
                    file
                )

                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, act.mimeType)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                startActivity(Intent.createChooser(intent, "Открыть акт"))
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка открытия акта: ${e.message}")
                Toast.makeText(requireContext(),
                    "Не найдено приложение для открытия .docx", Toast.LENGTH_LONG).show()
            }
        }
    }
}