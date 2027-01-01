package com.pawonrisra.app.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pawonrisra.app.R
import com.pawonrisra.app.data.remote.dto.StockMovementDto
import com.pawonrisra.app.data.remote.dto.StockMovementType
import com.pawonrisra.app.data.remote.dto.StockProductSummaryDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStockScreen(
    viewModel: AdminStockViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val feedbackText = (uiState.errorMessage ?: uiState.successMessage)?.asString()
    LaunchedEffect(feedbackText) {
        if (feedbackText != null) {
            snackbarHostState.showSnackbar(feedbackText)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.stock_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadStockData() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.action_refresh)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.openAddDialog() }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.action_add_stock_movement)
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            AdminSearchBar(
                query = uiState.searchQuery,
                placeholder = stringResource(R.string.search_stock_placeholder),
                onQueryChange = { viewModel.loadStockData(it) },
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (uiState.isLoading && uiState.products.isEmpty() && uiState.movements.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.stock_products_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (uiState.products.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.stock_products_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(uiState.products, key = { "prod_${it.id}" }) { product ->
                            StockProductCard(product = product)
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.stock_movements_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (uiState.movements.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.stock_movements_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(uiState.movements, key = { "mov_${it.id}" }) { movement ->
                            val fallbackName = uiState.allProducts
                                .find { it.id == movement.productId }
                                ?.name
                            StockMovementCard(
                                movement = movement,
                                fallbackProductName = fallbackName,
                                isDeleting = uiState.deletingMovementId == movement.id,
                                onEdit = { viewModel.openEditDialog(movement) },
                                onDelete = { viewModel.requestDeleteMovement(movement) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showAddDialog) {
        AddStockMovementDialog(
            uiState = uiState,
            onDismiss = { viewModel.dismissAddDialog() },
            onSelectProduct = { viewModel.selectProduct(it) },
            onSelectType = { viewModel.selectMovementType(it) },
            onQuantityChange = { viewModel.updateQuantity(it) },
            onNotesChange = { viewModel.updateNotes(it) },
            onAddAttribute = { viewModel.addAttributeRow() },
            onUpdateAttribute = { id, k, v -> viewModel.updateAttributeRow(id, k, v) },
            onRemoveAttribute = { viewModel.removeAttributeRow(it) },
            onSave = { viewModel.saveNewMovement() }
        )
    }

    uiState.editingMovement?.let { target ->
        EditStockMovementDialog(
            movement = target,
            notesInput = uiState.editNotesInput,
            minStockInput = uiState.editMinStockInput,
            errorText = uiState.formErrorMessage?.asString(),
            isSaving = uiState.isSaving,
            onNotesChange = { viewModel.updateEditNotes(it) },
            onMinStockChange = { viewModel.updateEditMinStock(it) },
            onDismiss = { viewModel.dismissEditDialog() },
            onSave = { viewModel.saveEditedMovement() }
        )
    }

    uiState.deletingMovement?.let { target ->
        val prodName = target.productName
            ?: uiState.allProducts.find { it.id == target.productId }?.name
            ?: stringResource(R.string.order_product_fallback, target.productId)
        AlertDialog(
            onDismissRequest = { viewModel.dismissDeleteDialog() },
            title = { Text(stringResource(R.string.dialog_delete_stock_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.dialog_delete_stock_message,
                        stockMovementTypeLabel(target.type),
                        target.quantity,
                        prodName
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmDeleteMovement() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.action_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDeleteDialog() }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun StockProductCard(product: StockProductSummaryDto) {
    val isLowStock = product.stock <= product.minStock
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLowStock) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLowStock) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                product.categoryName?.takeIf { it.isNotBlank() }?.let { cat ->
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLowStock) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(
                        R.string.product_stock_summary_format,
                        product.stock,
                        product.minStock
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isLowStock) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                if (isLowStock) {
                    Text(
                        text = stringResource(R.string.badge_low_stock),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun StockMovementCard(
    movement: StockMovementDto,
    fallbackProductName: String?,
    isDeleting: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isIn = movement.type.equals(StockMovementType.IN, ignoreCase = true)
    val badgeBg = if (isIn) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val badgeTextColor = if (isIn) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    val title = movement.productName
        ?: fallbackProductName
        ?: stringResource(R.string.order_product_fallback, movement.productId)
    val dateShort = formatIsoDateShort(movement.createdAt)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = stockMovementTypeLabel(movement.type),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeTextColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = stringResource(
                                if (isIn) {
                                    R.string.stock_movement_qty_in_format
                                } else {
                                    R.string.stock_movement_qty_out_format
                                },
                                movement.quantity
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isIn) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!movement.notes.isNullOrBlank()) {
                        Text(
                            text = movement.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (dateShort != null) {
                        Text(
                            text = dateShort,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onEdit, enabled = !isDeleting) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.action_edit)
                    )
                }
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(12.dp)
                            .size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            val attrs = movement.extraAttributes
            if (!attrs.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(6.dp))
                attrs.forEach { (key, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = key,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddStockMovementDialog(
    uiState: AdminStockUiState,
    onDismiss: () -> Unit,
    onSelectProduct: (Int) -> Unit,
    onSelectType: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onAddAttribute: () -> Unit,
    onUpdateAttribute: (Long, String, String) -> Unit,
    onRemoveAttribute: (Long) -> Unit,
    onSave: () -> Unit
) {
    var productExpanded by remember { mutableStateOf(false) }
    val selectedProduct = uiState.allProducts.find { it.id == uiState.selectedProductId }
    val selectedProductLabel = if (selectedProduct != null) {
        stringResource(
            R.string.stock_product_option_format,
            selectedProduct.name,
            stringResource(
                R.string.product_stock_summary_format,
                selectedProduct.stock,
                selectedProduct.minStock
            )
        )
    } else {
        ""
    }

    Dialog(
        onDismissRequest = { if (!uiState.isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.dialog_add_stock_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                val formError = uiState.formErrorMessage?.asString()
                if (formError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Pilih Produk (tanpa API eksperimental MenuAnchorType)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedProductLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.stock_product_label)) },
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(enabled = uiState.allProducts.isNotEmpty()) {
                                productExpanded = true
                            }
                    )
                    DropdownMenu(
                        expanded = productExpanded,
                        onDismissRequest = { productExpanded = false }
                    ) {
                        uiState.allProducts.forEach { product ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            R.string.stock_product_option_format,
                                            product.name,
                                            stringResource(
                                                R.string.product_stock_summary_format,
                                                product.stock,
                                                product.minStock
                                            )
                                        )
                                    )
                                },
                                onClick = {
                                    onSelectProduct(product.id)
                                    productExpanded = false
                                }
                            )
                        }
                    }
                }

                // Jenis Mutasi: MASUK / KELUAR
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.stock_type_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = uiState.selectedType == StockMovementType.IN,
                            onClick = { onSelectType(StockMovementType.IN) },
                            label = { Text(stringResource(R.string.stock_type_in)) }
                        )
                        FilterChip(
                            selected = uiState.selectedType == StockMovementType.OUT,
                            onClick = { onSelectType(StockMovementType.OUT) },
                            label = { Text(stringResource(R.string.stock_type_out)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.quantityInput,
                    onValueChange = onQuantityChange,
                    label = { Text(stringResource(R.string.stock_qty_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.notesInput,
                    onValueChange = onNotesChange,
                    label = { Text(stringResource(R.string.stock_notes_label)) },
                    placeholder = { Text(stringResource(R.string.stock_notes_placeholder)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                KeyValueInputSection(
                    title = stringResource(R.string.stock_movement_attributes_label),
                    addButtonLabel = stringResource(R.string.action_add_attribute),
                    keyLabel = stringResource(R.string.attribute_key_label),
                    valueLabel = stringResource(R.string.attribute_value_label),
                    rows = uiState.extraAttributes,
                    onAddRow = onAddAttribute,
                    onUpdateRow = onUpdateAttribute,
                    onRemoveRow = onRemoveAttribute
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, enabled = !uiState.isSaving) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(onClick = onSave, enabled = !uiState.isSaving) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditStockMovementDialog(
    movement: StockMovementDto,
    notesInput: String,
    minStockInput: String,
    errorText: String?,
    isSaving: Boolean,
    onNotesChange: (String) -> Unit,
    onMinStockChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(stringResource(R.string.dialog_edit_stock_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${stockMovementTypeLabel(movement.type)} • ${movement.quantity}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                if (errorText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorText,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = notesInput,
                    onValueChange = onNotesChange,
                    label = { Text(stringResource(R.string.stock_notes_label)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = minStockInput,
                    onValueChange = onMinStockChange,
                    label = { Text(stringResource(R.string.product_min_stock_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = onSave, enabled = !isSaving) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(stringResource(R.string.action_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun stockMovementTypeLabel(type: String): String = when {
    type.equals(StockMovementType.IN, ignoreCase = true) -> stringResource(R.string.stock_type_in)
    type.equals(StockMovementType.OUT, ignoreCase = true) -> stringResource(R.string.stock_type_out)
    else -> type
}