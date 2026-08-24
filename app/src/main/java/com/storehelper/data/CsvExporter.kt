package com.storehelper.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * CSV backup export (spec section 10 - F3, decision D4).
 *
 * Produces RFC-4180-style CSV:
 * - Header row with the plain field names: name,barcode,price,quantity,category,notes
 * - Fields containing a quote, comma, CR or LF are wrapped in double quotes,
 *   with embedded quotes doubled.
 * - null barcode/category/notes export as empty fields.
 * - [Product.price] is the raw whole-Rupiah integer (no Rp formatting).
 * - Rows are separated by CRLF so Excel and Sheets both open it cleanly.
 */
object CsvExporter {

    private const val HEADER = "name,barcode,price,quantity,category,notes"

    private val fileDateFormat = SimpleDateFormat("yyyyMMdd", Locale.US)

    /** Today backup file name, e.g. produk-backup-20260824.csv. */
    fun fileName(now: Date = Date()): String =
        "produk-backup-" + fileDateFormat.format(now) + ".csv"

    /** Serializes [products] (all of them) to CSV text. */
    fun toCsv(products: List<Product>): String = buildString {
        append(HEADER).append(13.toChar()).append(10.toChar())
        for (p in products) {
            append(escape(p.name)).append(',')
            append(escape(p.barcode)).append(',')
            append(p.price).append(',')
            append(p.quantity).append(',')
            append(escape(p.category)).append(',')
            append(escape(p.notes)).append(13.toChar()).append(10.toChar())
        }
    }

    /** RFC 4180 escaping: quote when the value contains a quote, comma, CR or LF. */
    private fun escape(value: String?): String {
        if (value.isNullOrEmpty()) return ""
        val needsQuoting = value.indexOf('"') >= 0 || value.indexOf(',') >= 0 ||
            value.indexOf(10.toChar()) >= 0 || value.indexOf(13.toChar()) >= 0
        return if (needsQuoting) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }
}
