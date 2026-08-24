package com.storehelper.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.storehelper.data.CsvExporter
import com.storehelper.data.Product
import com.storehelper.data.ProductRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/**
 * Product List state: the search query plus the filtered product list
 * (tech spec §5, Screen 2). Search switches between observeAll() and search()
 * with a short debounce so filtering feels instant per keystroke.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class ProductListViewModel(private val repository: ProductRepository) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    val products: StateFlow<List<Product>> = _query
        .debounce(150)
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.isBlank()) repository.observeAll() else repository.search(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun clearQuery() {
        _query.value = ""
    }

    // ---- M4: backup / export (spec section 10) ----

    /**
     * One-shot result of a backup attempt, consumed by the screen:
     * - [BackupResult.Ready] -> share the CSV via the share sheet,
     * - [BackupResult.Empty] -> friendly "no products yet" message,
     * - [BackupResult.Error] -> friendly failure message.
     */
    sealed interface BackupResult {
        data class Ready(val fileName: String, val csvText: String) : BackupResult
        data object Empty : BackupResult
        data object Error : BackupResult
    }

    private val _backupResult = MutableStateFlow<BackupResult?>(null)
    val backupResult: StateFlow<BackupResult?> = _backupResult

    /**
     * Exports ALL products (not just the current search filter) to CSV.
     * Runs the one-shot DB read and CSV serialization off the main thread.
     */
    fun exportBackup() {
        viewModelScope.launch {
            _backupResult.value = withContext(Dispatchers.IO) {
                try {
                    val all = repository.getAll()
                    if (all.isEmpty()) {
                        BackupResult.Empty
                    } else {
                        BackupResult.Ready(
                            fileName = CsvExporter.fileName(),
                            csvText = CsvExporter.toCsv(all),
                        )
                    }
                } catch (e: Exception) {
                    BackupResult.Error
                }
            }
        }
    }

    /** Called by the screen after it has handled the pending result. */
    fun consumeBackupResult() {
        _backupResult.value = null
    }

    companion object {
        fun factory(repository: ProductRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ProductListViewModel(repository) as T
            }
    }
}
