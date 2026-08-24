package com.storehelper.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.storehelper.data.ProductRepository
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the scanner is being used for (ux.md Screen 5; tech spec §3).
 * The mode only changes what happens *after* a successful scan.
 */
enum class ScannerMode {
    /** From Home "Pindai Barcode": find the product and show it (or not-found). */
    LOOKUP,

    /** From the Add/Edit form: return the code to the form via SavedStateHandle. */
    FILL,
}

/** One-shot events emitted after a scan (collected once by the screen). */
sealed interface ScannerEvent {
    /** FILL mode — hand the code back to the form. */
    data class FillResult(val barcode: String) : ScannerEvent

    /** LOOKUP mode — barcode exists locally; open Product Details. */
    data class LookupFound(val productId: Long) : ScannerEvent

    /** LOOKUP mode — barcode unknown; open the "not found" screen. */
    data class LookupNotFound(val barcode: String) : ScannerEvent
}

/**
 * Scanner state (tech spec §5, Screen 5): torch on/off + the one-shot scan
 * result. [tryAccept] is the single entry point for BOTH the camera analyzer
 * and the "Ketik barcode saja" dialog — the typed value flows through the exact
 * same pipeline as a camera scan, per spec.
 */
class ScannerViewModel(
    private val repository: ProductRepository,
    val mode: ScannerMode,
) : ViewModel() {

    private val _torchOn = MutableStateFlow(false)
    val torchOn = _torchOn.asStateFlow()

    private val _event = MutableStateFlow<ScannerEvent?>(null)
    val event = _event.asStateFlow()

    /** Debounce: one physical scan = one event, no matter how many frames match. */
    private val accepted = AtomicBoolean(false)

    /**
     * Accepts a detected/typed barcode. Returns true only for the FIRST
     * non-blank code so the caller knows when to give feedback (vibrate + beep)
     * and stop the analyzer; later frames are ignored.
     */
    fun tryAccept(rawCode: String): Boolean {
        val code = rawCode.trim()
        if (code.isEmpty() || !accepted.compareAndSet(false, true)) return false
        when (mode) {
            ScannerMode.FILL -> _event.value = ScannerEvent.FillResult(code)
            ScannerMode.LOOKUP -> viewModelScope.launch {
                val product = repository.findByBarcode(code)
                _event.value = product?.let { ScannerEvent.LookupFound(it.id) }
                    ?: ScannerEvent.LookupNotFound(code)
            }
        }
        return true
    }

    fun toggleTorch() = _torchOn.update { !it }

    /** Consumes the current one-shot event so it isn't re-delivered. */
    fun consumeEvent() {
        _event.value = null
    }

    companion object {
        fun factory(
            repository: ProductRepository,
            mode: ScannerMode,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ScannerViewModel(repository, mode) as T
        }
    }
}
