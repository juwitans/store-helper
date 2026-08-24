package com.storehelper.ui.util

import java.text.NumberFormat
import java.util.Locale

private val indonesianLocale = Locale("id", "ID")

/**
 * Formats a whole-Rupiah amount for display, e.g. 5000 -> "Rp 5.000"
 * (period thousands separator, no decimals — tech spec §2/§5).
 */
fun formatRupiah(amount: Long): String =
    "Rp " + NumberFormat.getNumberInstance(indonesianLocale).format(amount)
