package com.storehelper.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.storehelper.R
import com.storehelper.StoreHelperApp

/**
 * Screen 1 — Home ("My Store"). Launchpad with the three main actions
 * (ux.md §3 Screen 1). The "Scan Barcode" button is a no-op stub until the
 * scanner screen lands in M3.
 */
@Composable
fun HomeScreen(
    onMyProducts: () -> Unit,
    onAddProduct: () -> Unit,
    onScanBarcode: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as StoreHelperApp
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(app.productRepository)
    )
    val count by viewModel.productCount.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 8.dp),
            )

            // "N produk di toko Anda" — reassuring informational line.
            Text(
                text = stringResource(R.string.home_product_count, count),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))

            // Big button 1 — My Products (72dp, icon + label).
            OutlinedButton(
                onClick = onMyProducts,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_my_products),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            // Big button 2 — Add Product (primary accent).
            Button(
                onClick = onAddProduct,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_add_product),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            // Big button 3 — Scan Barcode (stub until M3 scanner screen).
            OutlinedButton(
                onClick = onScanBarcode,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_scan_barcode),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
