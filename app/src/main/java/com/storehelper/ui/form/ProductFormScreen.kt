package com.storehelper.ui.form

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.storehelper.R
import com.storehelper.StoreHelperApp
import com.storehelper.ui.components.ScreenTopBar
import com.storehelper.ui.components.UnsavedChangesDialog

/**
 * Screen 3 — Add Product / Edit Product (one screen, two modes; ux.md §3 Screen 3).
 *
 * [productId] null = Add mode; non-null = Edit mode (pre-filled).
 * [initialBarcode] pre-fills the barcode field (from "Add it now" in M3).
 * [scannedBarcodeHandle] is this form entry's SavedStateHandle — the FILL-mode
 * scanner writes "scannedBarcode" into it before popping back, and we observe
 * it here to fill the barcode field (tech spec §4).
 */
@Composable
fun ProductFormScreen(
    productId: Long?,
    initialBarcode: String?,
    scannedBarcodeHandle: SavedStateHandle?,
    onScanBarcode: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as StoreHelperApp
    val viewModel: ProductFormViewModel = viewModel(
        key = "form_${productId ?: "new"}",
        factory = ProductFormViewModel.factory(app.productRepository, productId, initialBarcode),
    )
    val state by viewModel.uiState.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val event by viewModel.events.collectAsState()

    var showDiscardDialog by remember { mutableStateOf(false) }
    val nameFocus = remember { FocusRequester() }

    // One-shot events: saved → toast + back; duplicate barcode → toast, stay.
    LaunchedEffect(event) {
        when (event) {
            FormEvent.Saved -> {
                Toast.makeText(context, context.getString(R.string.form_saved), Toast.LENGTH_SHORT).show()
                viewModel.consumeEvent()
                onBack()
            }
            FormEvent.DuplicateBarcode -> {
                Toast.makeText(context, context.getString(R.string.form_error_barcode_duplicate), Toast.LENGTH_LONG).show()
                viewModel.consumeEvent()
            }
            null -> Unit
        }
    }

    // Focus the invalid name field so the user can type immediately.
    LaunchedEffect(state.nameError) {
        if (state.nameError) nameFocus.requestFocus()
    }

    // Observe the FILL-mode scanner result: the scanner sets "scannedBarcode"
    // on this entry's SavedStateHandle and pops back — we fill the field and
    // clear the key so recomposition/process death doesn't re-apply it.
    val scannedBarcode by scannedBarcodeHandle
        ?.getStateFlow(com.storehelper.Routes.SCANNED_BARCODE_KEY, "")
        ?.collectAsState()
        ?: remember { mutableStateOf("") }
    LaunchedEffect(scannedBarcode) {
        if (scannedBarcode.isNotEmpty()) {
            viewModel.onScannedBarcode(scannedBarcode)
            scannedBarcodeHandle?.set(com.storehelper.Routes.SCANNED_BARCODE_KEY, "")
        }
    }

    // Unsaved-changes guard: intercept system back when the form is dirty.
    BackHandler(enabled = state.isDirty && !state.isSaving) {
        showDiscardDialog = true
    }

    if (showDiscardDialog) {
        UnsavedChangesDialog(
            onKeepEditing = { showDiscardDialog = false },
            onLeave = {
                showDiscardDialog = false
                onBack()
            },
        )
    }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(
                    if (state.isEditMode) R.string.form_title_edit else R.string.form_title_add
                ),
                onBack = {
                    if (state.isDirty && !state.isSaving) showDiscardDialog = true else onBack()
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Scan-to-fill → scanner?mode=FILL; result returns via SavedStateHandle.
            OutlinedButton(
                onClick = onScanBarcode,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(R.string.form_scan_to_fill),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            // Name (required).
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .focusRequester(nameFocus),
                label = {
                    Text(
                        text = stringResource(R.string.form_name_label),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.form_name_hint),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                isError = state.nameError,
                supportingText = {
                    if (state.nameError) {
                        Text(
                            text = stringResource(R.string.form_error_name_required),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                textStyle = MaterialTheme.typography.bodyLarge,
            )

            // Barcode (optional) — numeric; ✕ Hapus clears it.
            OutlinedTextField(
                value = state.barcode,
                onValueChange = viewModel::onBarcodeChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                label = {
                    Text(
                        text = stringResource(R.string.form_barcode_label),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                trailingIcon = {
                    if (state.barcode.isNotEmpty()) {
                        TextButton(onClick = viewModel::onBarcodeRemove) {
                            Text(
                                text = stringResource(R.string.form_barcode_remove),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
                textStyle = MaterialTheme.typography.bodyLarge,
            )

            // Price (whole Rupiah, numeric).
            OutlinedTextField(
                value = state.price,
                onValueChange = viewModel::onPriceChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                label = {
                    Text(
                        text = stringResource(R.string.form_price_label),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.form_price_hint),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
                textStyle = MaterialTheme.typography.bodyLarge,
            )

            // Quantity with − / + steppers (56dp each) so typing is optional.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { viewModel.onQuantityStep(-1) },
                    modifier = Modifier
                        .width(64.dp)
                        .heightIn(min = 56.dp),
                ) {
                    Text(text = "−", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = state.quantity,
                    onValueChange = viewModel::onQuantityChange,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                    label = {
                        Text(
                            text = stringResource(R.string.form_quantity_label),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { viewModel.onQuantityStep(+1) },
                    modifier = Modifier
                        .width(64.dp)
                        .heightIn(min = 56.dp),
                ) {
                    Text(text = "+", style = MaterialTheme.typography.titleLarge)
                }
            }

            // Category (optional): dropdown of existing + "➕ Kategori baru…".
            CategoryDropdown(
                value = state.category,
                categories = categories,
                onCategoryChange = viewModel::onCategoryChange,
            )

            // Notes (optional, ~2 lines).
            OutlinedTextField(
                value = state.notes,
                onValueChange = viewModel::onNotesChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                label = {
                    Text(
                        text = stringResource(R.string.form_notes_label),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                minLines = 2,
                maxLines = 2,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                textStyle = MaterialTheme.typography.bodyLarge,
            )

            // Save — 64dp primary button.
            Button(
                onClick = viewModel::save,
                enabled = !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp),
            ) {
                Text(
                    text = stringResource(R.string.form_save),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Category field: an editable dropdown fed by DISTINCT existing categories,
 * with a "➕ Kategori baru…" entry that just lets the user type (tech spec §2,
 * decision D2 — no separate category table).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDropdown(
    value: String,
    categories: List<String>,
    onCategoryChange: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onCategoryChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .menuAnchor(),
            label = {
                Text(
                    text = stringResource(R.string.form_category_label),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            textStyle = MaterialTheme.typography.bodyLarge,
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            categories.forEach { category ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    onClick = {
                        onCategoryChange(category)
                        expanded = false
                    },
                    modifier = Modifier.heightIn(min = 56.dp),
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.form_category_new),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = {
                    // "New category" = clear the field and let the user type
                    // into the same box (no separate table — decision D2).
                    onCategoryChange("")
                    expanded = false
                },
                modifier = Modifier.heightIn(min = 56.dp),
            )
        }
    }
}
