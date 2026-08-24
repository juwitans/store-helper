package com.storehelper.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.storehelper.data.Product
import com.storehelper.data.ProductRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Product Details state (tech spec §5, Screen 4). The product flow auto-refreshes
 * after edits; [deleted] fires once after a confirmed delete so the screen can
 * toast + navigate back to the list.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProductDetailViewModel(
    private val repository: ProductRepository,
    productId: Long,
) : ViewModel() {

    private val idFlow = MutableStateFlow(productId)

    val product: StateFlow<Product?> = idFlow
        .flatMapLatest { repository.getById(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    /** Deletes the currently loaded product (call after dialog confirmation). */
    fun delete() {
        val current = product.value ?: return
        viewModelScope.launch {
            repository.delete(current)
            _deleted.value = true
        }
    }

    companion object {
        fun factory(
            repository: ProductRepository,
            productId: Long,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ProductDetailViewModel(repository, productId) as T
        }
    }
}
