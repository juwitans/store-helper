package com.storehelper.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A product in the store's local inventory.
 *
 * - [price] is stored as whole Rupiah in a [Long] — no floating-point money bugs.
 * - [barcode] is stored as a string (leading zeros, EAN-13/UPC/QR lengths) with a
 *   unique index. `null` means "no barcode"; empty strings are normalized to `null`
 *   on save (see [com.storehelper.data.ProductRepository]).
 * - SQLite allows multiple NULLs in a unique column, so barcode-less products are
 *   unaffected by the unique index.
 */
@Entity(
    tableName = "products",
    indices = [Index(value = ["barcode"], unique = true)]
)
data class Product(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    /** Required. Trimmed and validated non-blank before save. */
    val name: String,

    /** Optional. `null` = "No barcode". */
    val barcode: String? = null,

    /** Whole Rupiah, integer. Display formatting ("Rp 5.000") is UI-only. */
    val price: Long = 0L,

    /** Drives the "⚠ Tinggal X" hint when ≤ 3. */
    val quantity: Int = 0,

    /** Optional free-text (v1: no separate category table). */
    val category: String? = null,

    /** Optional, max ~2 lines displayed. */
    val notes: String? = null,

    /** Epoch milliseconds. */
    val createdAt: Long,

    /** Epoch milliseconds. */
    val updatedAt: Long,
)
