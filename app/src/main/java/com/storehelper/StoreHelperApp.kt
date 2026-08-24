package com.storehelper

import android.app.Application
import com.storehelper.data.AppDatabase
import com.storehelper.data.ProductRepository

/**
 * Application entry point. Holds the manually-wired singletons (no DI framework —
 * tech spec §1) so ViewModels can obtain them via a simple factory.
 */
class StoreHelperApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val productRepository: ProductRepository by lazy {
        ProductRepository(database.productDao())
    }
}
