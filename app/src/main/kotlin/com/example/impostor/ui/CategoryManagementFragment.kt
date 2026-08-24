package com.example.impostor.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.impostor.data.GameRepository
import com.example.impostor.databinding.FragmentCategoryManagementBinding

class CategoryManagementFragment : Fragment() {

    private lateinit var binding: FragmentCategoryManagementBinding
    private lateinit var gameRepository: GameRepository
    private lateinit var adapter: CategoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentCategoryManagementBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        gameRepository = GameRepository(requireContext())
        setupUI()
        loadCategories()
    }

    private fun setupUI() {
        adapter = CategoryAdapter(emptyList(), onEdit = { category ->
            showAddEditCategoryDialog(category)
        }, onDelete = { category ->
            showDeleteConfirmation(category)
        })
        binding.categoriesRecyclerView.adapter = adapter

        binding.backBtn.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        binding.addCategoryBtn.setOnClickListener {
            showAddEditCategoryDialog()
        }
    }

    private fun loadCategories() {
        val categories = gameRepository.getCategories().sorted()
        adapter.updateCategories(categories)
    }

    private fun showAddEditCategoryDialog(existingCategory: String? = null) {
        val input = EditText(requireContext()).apply {
            hint = "Kategoriename"
            setText(existingCategory ?: "")
        }
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 20, 50, 10)
            addView(input)
        }

        AlertDialog.Builder(requireContext())
            .setTitle(if (existingCategory == null) "Neue Kategorie" else "Kategorie bearbeiten")
            .setView(layout)
            .setPositiveButton("Speichern") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    if (existingCategory != null) {
                        // Rename logic: rename in list and update words
                        val categories = gameRepository.getCategories().toMutableList()
                        val index = categories.indexOf(existingCategory)
                        if (index != -1) {
                            categories[index] = newName
                            gameRepository.saveCategories(categories)
                            
                            // Update words
                            val words = gameRepository.getWordList().map {
                                if (it.category == existingCategory) it.copy(category = newName) else it
                            }
                            gameRepository.saveWordList(words)
                        }
                    } else {
                        gameRepository.addCategory(newName)
                    }
                    loadCategories()
                }
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    private fun showDeleteConfirmation(category: String) {
        AlertDialog.Builder(requireContext())
            .setTitle("Kategorie löschen?")
            .setMessage("Möchtest du '$category' wirklich löschen? Zugeordnete Wörter verlieren ihre Kategorie.")
            .setPositiveButton("Löschen") { _, _ ->
                gameRepository.deleteCategory(category)
                loadCategories()
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }
}
