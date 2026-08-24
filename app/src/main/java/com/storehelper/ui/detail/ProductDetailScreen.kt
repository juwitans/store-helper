package com.storehelper.ui.detail

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.storehelper.R
import com.storehelper.StoreHelperApp
import com.storehelper.ui.components.DeleteConfirmationDialog
import com.storehelper.ui.components.ScreenTopBar
import com.storehelper.ui.theme.LowStockOrange
import com.storehelper.ui.util.formatRupiah

private const val LOW_STOCK_THRESHOLD = 3

/**
 * Screen 4 — Product Details (ux.md §3 Screen 4). Info card + Edit + Delete.
 * Delete never happens immediately — always via the confirmation dialog.
 */
@Composable
fun ProductDetailScreen(
    productId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDeleted: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as StoreHelperApp
    val viewModel: ProductDetailViewModel = viewModel(
        key = "detail_$productId",
        factory = ProductDetailViewModel.factory(app.productRepository, productId),
    )
    val product by viewModel.product.collectAsState()
    val deleted by viewModel.deleted.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }

    // After a confirmed delete: toast "Produk dihapus" → back to the list.
    LaunchedEffect(deleted) {
        if (deleted) {
            Toast.makeText(context, context.getString(R.string.delete_done), Toast.LENGTH_SHORT).show()
            onDeleted()
        }
    }

    val current = product

    if (showDeleteDialog && current != null) {
        DeleteConfirmationDialog(
            productName = current.name,
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = current?.name ?: "",
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        if (current == null) {
            // Product was removed (or id invalid) — nothing to show; the list
            // behind us is the useful screen, so just render the empty body.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {}
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Info card — plain-word labels, large text.
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    InfoRow(
                        label = stringResource(R.string.detail_price),
                        value = formatRupiah(current.price),
                    )

                    // Stock row, with orange warning when low.
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.detail_stock),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = current.quantity.toString(),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        if (current.quantity <= LOW_STOCK_THRESHOLD) {
                            Text(
                                text = stringResource(R.string.detail_low_stock),
                                style = MaterialTheme.typography.bodyLarge,
                                color = LowStockOrange,
                                modifier = Modifier.align(androidx.compose.ui.Alignment.CenterVertically),
                            )
                        }
                    }

                    InfoRow(
                        label = stringResource(R.string.detail_barcode),
                        value = current.barcode ?: stringResource(R.string.detail_no_barcode),
                    )

                    // Category and notes appear only when present.
                    current.category?.let { category ->
                        InfoRow(
                            label = stringResource(R.string.detail_category),
                            value = category,
                        )
                    }
                    current.notes?.let { notes ->
                        InfoRow(
                            label = stringResource(R.string.detail_notes),
                            value = notes,
                        )
                    }
                }
            }

            // Edit — 56dp, icon + label.
            Button(
                onClick = { onEdit(current.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(R.string.detail_edit),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            // Delete — red, outlined, clearly separated from Edit.
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(top = 8.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.error,
                ),
            ) {
                Text(
                    text = stringResource(R.string.detail_delete),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
