package com.storehelper.ui.form

import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.storehelper.data.Product
import com.storehelper.data.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One-shot UI events emitted by the form (collected once by the screen). */
sealed interface FormEvent {
    /** Save succeeded — show the "Produk tersimpan ✓" toast and navigate back. */
    data object Saved : FormEvent

    /** Duplicate barcode — show the friendly error message, stay on the form. */
    data object DuplicateBarcode : FormEvent
}

/**
 * Add/Edit Product form state (tech spec §5, Screen 3).
 *
 * - Add mode: [productId] null — blank fields (or barcode pre-filled from a scan).
 * - Edit mode: fields pre-filled from the product; [isDirty] only turns true when
 *   the user actually changes something, so the unsaved-changes guard doesn't fire
 *   merely from pre-filling.
 */
data class FormUiState(
    val productId: Long? = null,
    val name: String = "",
    val barcode: String = "",
    val price: String = "",
    val quantity: String = "",
    val category: String = "",
    val notes: String = "",
    val nameError: Boolean = false,
    val isDirty: Boolean = false,
    val loaded: Boolean = false,
    val isSaving: Boolean = false,
) {
    val isEditMode: Boolean get() = productId != null
}

class ProductFormViewModel(
    private val repository: ProductRepository,
    private val productId: Long?,
    initialBarcode: String?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FormUiState(
            productId = productId,
            barcode = initialBarcode.orEmpty(),
            isDirty = !initialBarcode.isNullOrBlank(),
            // In Add mode there is nothing to load; mark loaded immediately.
            loaded = productId == null,
        )
    )
    val uiState: StateFlow<FormUiState> = _uiState.asStateFlow()

    private val _events = MutableStateFlow<FormEvent?>(null)
    val events: StateFlow<FormEvent?> = _events.asStateFlow()

    /** Existing categories for the dropdown (tech spec §2, decision D2). */
    val categories: StateFlow<List<String>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Snapshot of the loaded product so edits keep immutable fields (timestamps).
    private var loadedProduct: Product? = null

    init {
        if (productId != null) {
            viewModelScope.launch {
                repository.getById(productId).collect { product ->
                    // Only pre-fill once; afterwards the user owns the fields.
                    if (product != null && loadedProduct == null) {
                        loadedProduct = product
                        _uiState.update {
                            it.copy(
                                name = product.name,
                                barcode = product.barcode.orEmpty(),
                                price = if (product.price == 0L) "" else product.price.toString(),
                                quantity = if (product.quantity == 0) "" else product.quantity.toString(),
                                category = product.category.orEmpty(),
                                notes = product.notes.orEmpty(),
                                loaded = true,
                            )
                        }
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update {
        it.copy(name = value, nameError = false, isDirty = true)
    }

    fun onBarcodeChange(value: String) = _uiState.update {
        it.copy(barcode = value.filter(Char::isDigit), isDirty = true)
    }

    fun onBarcodeRemove() = _uiState.update { it.copy(barcode = "", isDirty = true) }

    /**
     * Applies a barcode that came back from the FILL-mode scanner via the
     * SavedStateHandle (tech spec §4). Same as the user typing it: digits only,
     * marks the form dirty so the unsaved-changes guard still works.
     */
    fun onScannedBarcode(code: String) = _uiState.update {
        it.copy(barcode = code.filter(Char::isDigit), isDirty = true)
    }

    fun onPriceChange(value: String) = _uiState.update {
        it.copy(price = value.filter(Char::isDigit).take(12), isDirty = true)
    }

    fun onQuantityChange(value: String) = _uiState.update {
        it.copy(quantity = value.filter(Char::isDigit).take(6), isDirty = true)
    }

    fun onQuantityStep(delta: Int) {
        val current = _uiState.value.quantity.toIntOrNull() ?: 0
        val next = (current + delta).coerceAtLeast(0)
        _uiState.update { it.copy(quantity = next.toString(), isDirty = true) }
    }

    fun onCategoryChange(value: String) = _uiState.update {
        it.copy(category = value, isDirty = true)
    }

    fun onNotesChange(value: String) = _uiState.update {
        it.copy(notes = value.take(200), isDirty = true)
    }

    /** Consumes the current one-shot event so it isn't re-delivered. */
    fun consumeEvent() {
        _events.value = null
    }

    /**
     * Validates and saves. Blank name → red field + error, nothing lost.
     * Duplicate barcode (unique index) → friendly message, stay on form.
     */
    fun save() {
        val state = _uiState.value
        if (state.name.isBlank()) {
            _uiState.update { it.copy(nameError = true) }
            return
        }
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }

        val now = System.currentTimeMillis()
        val base = loadedProduct
        val product = Product(
            id = base?.id ?: 0L,
            name = state.name,
            barcode = state.barcode.ifBlank { null },
            price = state.price.toLongOrNull() ?: 0L,
            quantity = state.quantity.toIntOrNull() ?: 0,
            category = state.category.ifBlank { null },
            notes = state.notes.ifBlank { null },
            createdAt = base?.createdAt ?: now,
            updatedAt = now,
        )

        viewModelScope.launch {
            try {
                if (state.isEditMode) repository.update(product) else repository.insert(product)
                _events.value = FormEvent.Saved
            } catch (e: SQLiteConstraintException) {
                // Unique-barcode violation (decision D1) — friendly message.
                _events.value = FormEvent.DuplicateBarcode
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    companion object {
        fun factory(
            repository: ProductRepository,
            productId: Long?,
            initialBarcode: String?,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ProductFormViewModel(repository, productId, initialBarcode) as T
        }
    }
}
