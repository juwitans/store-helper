package com.storehelper.data

import kotlinx.coroutines.flow.Flow

/**
 * Thin pass-through repository over [ProductDao] — there is no network layer
 * at all (tech spec §4). Normalizes inputs before saving:
 *
 * - blank/empty barcode → `null` (so the unique index treats it as "no barcode";
 *   SQLite allows multiple NULLs in a unique column),
 * - name trimmed,
 * - blank category/notes → `null`,
 * - [Product.updatedAt] refreshed on every save; [Product.createdAt] set on insert.
 *
 * Duplicate-barcode saves surface as [android.database.sqlite.SQLiteConstraintException]
 * from Room — callers catch it and show a friendly message (decision D1).
 */
class ProductRepository(private val dao: ProductDao) {

    fun observeAll(): Flow<List<Product>> = dao.observeAll()

    fun search(query: String): Flow<List<Product>> = dao.search(query)

    /** One-shot snapshot of all products - used by the CSV backup export (M4). */
    suspend fun getAll(): List<Product> = dao.getAll()

    suspend fun findByBarcode(barcode: String): Product? = dao.findByBarcode(barcode)

    fun getById(id: Long): Flow<Product?> = dao.getById(id)

    fun count(): Flow<Int> = dao.count()

    fun observeCategories(): Flow<List<String>> = dao.observeCategories()

    /**
     * Inserts a new product. Ignores the incoming [Product.id]/timestamps and
     * assigns fresh ones. Returns the new row id.
     */
    suspend fun insert(product: Product): Long {
        val now = System.currentTimeMillis()
        return dao.insert(
            normalize(product).copy(
                id = 0L,
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    /** Updates an existing product, refreshing [Product.updatedAt]. */
    suspend fun update(product: Product) {
        dao.update(
            normalize(product).copy(updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun delete(product: Product) = dao.delete(product)

    private fun normalize(product: Product): Product = product.copy(
        name = product.name.trim(),
        barcode = product.barcode?.trim()?.takeIf { it.isNotEmpty() },
        category = product.category?.trim()?.takeIf { it.isNotEmpty() },
        notes = product.notes?.trim()?.takeIf { it.isNotEmpty() },
    )
}
