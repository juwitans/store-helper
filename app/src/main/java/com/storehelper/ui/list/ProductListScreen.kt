package com.storehelper.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.storehelper.R
import com.storehelper.StoreHelperApp
import com.storehelper.data.Product
import com.storehelper.ui.components.ScreenTopBar
import com.storehelper.ui.theme.LowStockOrange
import com.storehelper.ui.util.formatRupiah

/** Quantity at or below this shows the "⚠ Tinggal X" hint (tech spec §2). */
private const val LOW_STOCK_THRESHOLD = 3

/**
 * Screen 2 — Product List ("Produk Saya"): live search, empty state,
 * no-match state, low-stock hints, and the Add FAB (ux.md §3 Screen 2).
 */
@Composable
fun ProductListScreen(
    onBack: () -> Unit,
    onProductClick: (Long) -> Unit,
    onAddProduct: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as StoreHelperApp
    val viewModel: ProductListViewModel = viewModel(
        factory = ProductListViewModel.factory(app.productRepository)
    )
    val query by viewModel.query.collectAsState()
    val products by viewModel.products.collectAsState()
    val backupResult by viewModel.backupResult.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // M4: react to a finished backup attempt - share the CSV or explain why not.
    val backupEmptyMessage = stringResource(R.string.backup_empty)
    val backupErrorMessage = stringResource(R.string.backup_error)
    LaunchedEffect(backupResult) {
        when (val result = backupResult) {
            is ProductListViewModel.BackupResult.Ready -> {
                try {
                    BackupShare.shareCsv(context, result.fileName, result.csvText)
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(backupErrorMessage)
                }
                viewModel.consumeBackupResult()
            }
            ProductListViewModel.BackupResult.Empty -> {
                snackbarHostState.showSnackbar(backupEmptyMessage)
                viewModel.consumeBackupResult()
            }
            ProductListViewModel.BackupResult.Error -> {
                snackbarHostState.showSnackbar(backupErrorMessage)
                viewModel.consumeBackupResult()
            }
            null -> Unit
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.list_title),
                onBack = onBack,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddProduct,
                modifier = Modifier.heightIn(min = 64.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_add_product),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Search box — 56dp, filters instantly, ✕ Kosongkan clears.
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .heightIn(min = 56.dp),
                placeholder = {
                    Text(
                        text = stringResource(R.string.list_search_hint),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        TextButton(onClick = viewModel::clearQuery) {
                            Text(
                                text = stringResource(R.string.list_clear),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                textStyle = MaterialTheme.typography.bodyLarge,
            )

            Box(modifier = Modifier.weight(1f)) {
                when {
                    products.isEmpty() && query.isBlank() ->
                        EmptyListState(onAddProduct = onAddProduct)

                    products.isEmpty() ->
                        NoMatchState(query = query, onAddProduct = onAddProduct)

                    else -> ProductRows(products = products, onProductClick = onProductClick)
                }
            }

            // M4: "💾 Cadangkan" - modest secondary button at the bottom so it
            // never steals focus from Add (FAB) or Search (spec section 10).
            // 56dp+ tap target, icon + text label (design principles, section 7).
            OutlinedButton(
                onClick = viewModel::exportBackup,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(R.string.list_backup),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun ProductRows(
    products: List<Product>,
    onProductClick: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(products, key = { it.id }) { product ->
            ProductRow(product = product, onClick = { onProductClick(product.id) })
            HorizontalDivider()
        }
    }
}

@Composable
private fun ProductRow(product: Product, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(
                R.string.list_stock_line,
                formatRupiah(product.price),
                product.quantity,
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (product.quantity <= LOW_STOCK_THRESHOLD) {
            Text(
                text = stringResource(R.string.list_low_stock, product.quantity),
                style = MaterialTheme.typography.bodyLarge,
                color = LowStockOrange,
            )
        }
    }
}

/** Empty state — no products at all yet (ux.md §3 Screen 2). */
@Composable
private fun EmptyListState(onAddProduct: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.list_empty_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.list_empty_hint),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onAddProduct,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_add_product),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** No-match state — search returned nothing (ux.md §3 Screen 2). */
@Composable
private fun NoMatchState(query: String, onAddProduct: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.list_no_match, query),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.list_no_match_hint),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onAddProduct,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_add_product),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
