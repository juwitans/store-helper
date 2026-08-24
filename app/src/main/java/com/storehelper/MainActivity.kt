package com.storehelper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.storehelper.ui.detail.ProductDetailScreen
import com.storehelper.ui.form.ProductFormScreen
import com.storehelper.ui.home.HomeScreen
import com.storehelper.ui.list.ProductListScreen
import com.storehelper.ui.notfound.NotFoundScreen
import com.storehelper.ui.scanner.ScannerMode
import com.storehelper.ui.scanner.ScannerScreen
import com.storehelper.ui.theme.StoreHelperTheme

/**
 * Single activity hosting the Navigation-Compose NavHost (tech spec §4).
 * Plain back stack — no tabs, no drawer, no deep links.
 *
 * Routes: home, products, product/{id}, productForm?id={id}&barcode={barcode},
 * scanner?mode={LOOKUP|FILL}, notFound/{barcode}. M4 adds backup.
 *
 * Scanner result passing (tech spec §4):
 * - FILL mode: the scanner sets "scannedBarcode" on the *previous* back-stack
 *   entry's SavedStateHandle, then pops back — the form observes it.
 * - LOOKUP mode: the scanner navigates FORWARD to product/{id} (found) or
 *   notFound/{barcode} (unknown), replacing itself on the stack.
 */
object Routes {
    const val HOME = "home"
    const val PRODUCTS = "products"
    const val PRODUCT_DETAIL = "product/{id}"
    const val PRODUCT_FORM = "productForm?id={id}&barcode={barcode}"
    const val SCANNER = "scanner?mode={mode}"
    const val NOT_FOUND = "notFound/{barcode}"

    /** SavedStateHandle key used for FILL-mode scan results. */
    const val SCANNED_BARCODE_KEY = "scannedBarcode"

    fun productDetail(id: Long) = "product/$id"
    fun productForm(id: Long? = null, barcode: String? = null): String {
        val params = buildList {
            if (id != null) add("id=$id")
            if (!barcode.isNullOrBlank()) add("barcode=$barcode")
        }
        return if (params.isEmpty()) "productForm" else "productForm?" + params.joinToString("&")
    }

    fun scanner(mode: ScannerMode) = "scanner?mode=${mode.name}"
    fun notFound(barcode: String) = "notFound/$barcode"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StoreHelperTheme {
                val navController = rememberNavController()

                NavHost(navController = navController, startDestination = Routes.HOME) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            onMyProducts = { navController.navigate(Routes.PRODUCTS) },
                            onAddProduct = { navController.navigate(Routes.productForm()) },
                            onScanBarcode = {
                                navController.navigate(Routes.scanner(ScannerMode.LOOKUP))
                            },
                        )
                    }

                    composable(Routes.PRODUCTS) {
                        ProductListScreen(
                            onBack = { navController.popBackStack() },
                            onProductClick = { id ->
                                navController.navigate(Routes.productDetail(id))
                            },
                            onAddProduct = { navController.navigate(Routes.productForm()) },
                        )
                    }

                    composable(
                        route = Routes.PRODUCT_DETAIL,
                        arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    ) { entry ->
                        val id = entry.arguments?.getLong("id") ?: return@composable
                        ProductDetailScreen(
                            productId = id,
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate(Routes.productForm(id = it)) },
                            onDeleted = {
                                // Back to the Product List (details is gone too).
                                navController.popBackStack(Routes.PRODUCTS, inclusive = false)
                            },
                        )
                    }

                    composable(
                        route = Routes.PRODUCT_FORM,
                        arguments = listOf(
                            navArgument("id") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                            navArgument("barcode") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                        ),
                    ) { entry ->
                        val id = entry.arguments?.getString("id")?.toLongOrNull()
                        val barcode = entry.arguments?.getString("barcode")
                        ProductFormScreen(
                            productId = id,
                            initialBarcode = barcode,
                            // FILL-mode scan results land on this entry's SavedStateHandle.
                            scannedBarcodeHandle = entry.savedStateHandle,
                            onScanBarcode = {
                                navController.navigate(Routes.scanner(ScannerMode.FILL))
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = Routes.SCANNER,
                        arguments = listOf(
                            navArgument("mode") {
                                type = NavType.StringType
                                defaultValue = ScannerMode.LOOKUP.name
                            },
                        ),
                    ) { entry ->
                        val mode = entry.arguments?.getString("mode")
                            ?.let { runCatching { ScannerMode.valueOf(it) }.getOrNull() }
                            ?: ScannerMode.LOOKUP
                        ScannerScreen(
                            mode = mode,
                            onBack = { navController.popBackStack() },
                            onFillResult = { scanned ->
                                // FILL mode: hand the code to the form below us, then pop.
                                navController.previousBackStackEntry
                                    ?.savedStateHandle
                                    ?.set(Routes.SCANNED_BARCODE_KEY, scanned)
                                navController.popBackStack()
                            },
                            onLookupFound = { productId ->
                                // LOOKUP, found: replace the scanner with Product Details
                                // so Back from details returns to the caller, not the camera.
                                navController.navigate(Routes.productDetail(productId)) {
                                    popUpTo(Routes.SCANNER) { inclusive = true }
                                }
                            },
                            onLookupNotFound = { scanned ->
                                // LOOKUP, unknown: replace scanner with the not-found screen.
                                navController.navigate(Routes.notFound(scanned)) {
                                    popUpTo(Routes.SCANNER) { inclusive = true }
                                }
                            },
                        )
                    }

                    composable(
                        route = Routes.NOT_FOUND,
                        arguments = listOf(navArgument("barcode") { type = NavType.StringType }),
                    ) { entry ->
                        val barcode = entry.arguments?.getString("barcode").orEmpty()
                        NotFoundScreen(
                            barcode = barcode,
                            // Back arrow → Home (spec: back arrow → Home).
                            onBack = { navController.popBackStack(Routes.HOME, inclusive = false) },
                            onAddNow = { code ->
                                navController.navigate(Routes.productForm(barcode = code))
                            },
                            onScanAgain = {
                                // Back to a fresh LOOKUP scanner, replacing this screen.
                                navController.navigate(Routes.scanner(ScannerMode.LOOKUP)) {
                                    popUpTo(Routes.NOT_FOUND) { inclusive = true }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
