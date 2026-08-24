package com.storehelper.ui.notfound

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.storehelper.R
import com.storehelper.ui.components.ScreenTopBar

/**
 * Screen 6 — Product Not Found (lookup mode only; ux.md Screen 6).
 *
 * A dead-end that isn't a dead end: shows the scanned code large, offers
 * "➕ Tambahkan sekarang" (→ Add Product with the barcode pre-filled) and
 * "🔍 Pindai lagi" (→ back to the scanner). No ViewModel — the barcode
 * arrives via nav args.
 */
@Composable
fun NotFoundScreen(
    barcode: String,
    onBack: () -> Unit,
    onAddNow: (barcode: String) -> Unit,
    onScanAgain: () -> Unit,
) {
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.scanner_title),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Large friendly message.
            Text(
                text = stringResource(R.string.notfound_message),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
            )

            // The scanned code, large, so she can read it back.
            Text(
                text = barcode,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            // Primary — "➕ Tambahkan sekarang" (64dp) → Add Product pre-filled.
            Button(
                onClick = { onAddNow(barcode) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp),
            ) {
                Text(
                    text = stringResource(R.string.notfound_add_now),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            // Secondary — "🔍 Pindai lagi" (56dp) → back to the scanner.
            OutlinedButton(
                onClick = onScanAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(R.string.notfound_scan_again),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
