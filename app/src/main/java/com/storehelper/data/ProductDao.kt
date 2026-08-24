package com.storehelper.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data-access surface the app actually calls (tech spec §2).
 *
 * Insert/update may throw [android.database.sqlite.SQLiteConstraintException]
 * when a barcode would duplicate an existing product's unique barcode — callers
 * should catch it and show the friendly "barcode already exists" message.
 */
@Dao
interface ProductDao {

    /** Product list screen — all products, sorted by name. */
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<Product>>

    /** Instant name filter (case-insensitive substring match). */
    @Query("SELECT * FROM products WHERE name LIKE '%' || :query || '%' COLLATE NOCASE ORDER BY name COLLATE NOCASE ASC")
    fun search(query: String): Flow<List<Product>>

    /** One-shot snapshot of all products - used by the CSV backup export (M4). */
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<Product>

    /** One-shot barcode lookup (scan flow). */
    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): Product?

    /** Details/edit pre-fill — auto-refreshes after edits. */
    @Query("SELECT * FROM products WHERE id = :id")
    fun getById(id: Long): Flow<Product?>

    /** Home's "N produk di toko Anda" line. */
    @Query("SELECT COUNT(*) FROM products")
    fun count(): Flow<Int>

    /** Category dropdown: distinct existing categories (tech spec §2, decision D2). */
    @Query("SELECT DISTINCT category FROM products WHERE category IS NOT NULL AND category != '' ORDER BY category COLLATE NOCASE ASC")
    fun observeCategories(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: Product): Long

    @Update
    suspend fun update(product: Product)

    @Delete
    suspend fun delete(product: Product)
}
