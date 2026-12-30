package com.pawonrisra.app.ui.admin

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.pawonrisra.app.R
import com.pawonrisra.app.data.remote.RetrofitClient
import com.pawonrisra.app.data.remote.dto.OrderDto
import com.pawonrisra.app.data.remote.dto.OrderStatus
import com.pawonrisra.app.data.remote.dto.toDisplayPairs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrdersScreen(
    viewModel: AdminOrderViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var expandedOrderIds by remember { mutableStateOf(setOf<Int>()) }
    var hasAutoExpanded by remember { mutableStateOf(false) }
    var pendingStatusChange by remember { mutableStateOf<Pair<OrderDto, String>?>(null) }
    var pendingDeleteOrder by remember { mutableStateOf<OrderDto?>(null) }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }

    val statusFilters = remember {
        listOf(
            null,
            OrderStatus.PENDING_CONFIRMATION,
            OrderStatus.PROCESSING,
            OrderStatus.COMPLETED,
            OrderStatus.CANCELLED
        )
    }

    LaunchedEffect(uiState.orders) {
        if (!hasAutoExpanded && uiState.orders.isNotEmpty()) {
            expandedOrderIds = setOf(uiState.orders.first().id)
            hasAutoExpanded = true
        }
    }

    val errorText = uiState.errorMessage?.asString()
    LaunchedEffect(errorText) {
        if (errorText != null) {
            snackbarHostState.showSnackbar(errorText)
            viewModel.clearMessages()
        }
    }

    val feedbackText = uiState.feedbackMessage?.resolve()
    LaunchedEffect(feedbackText) {
        if (feedbackText != null) {
            snackbarHostState.showSnackbar(feedbackText)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.admin_orders_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.loadOrders() },
                        enabled = !uiState.isLoading && !uiState.isSubmitting
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.action_refresh)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isLoading || uiState.isSubmitting) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminSearchBar(
                    query = uiState.searchQuery,
                    placeholder = stringResource(R.string.admin_orders_search_placeholder),
                    onQueryChange = viewModel::onSearchQueryChange
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(statusFilters) { status ->
                        val label = if (status == null) {
                            stringResource(R.string.admin_orders_filter_all)
                        } else {
                            orderStatusLabel(status)
                        }
                        FilterChip(
                            selected = uiState.selectedStatus == status,
                            onClick = { viewModel.onSelectStatusFilter(status) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (!uiState.isLoading && uiState.orders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.admin_orders_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.orders, key = { it.id }) { order ->
                        AdminOrderCard(
                            order = order,
                            expanded = order.id in expandedOrderIds,
                            isSubmitting = uiState.isSubmitting,
                            onToggleExpand = {
                                expandedOrderIds = if (order.id in expandedOrderIds) {
                                    expandedOrderIds - order.id
                                } else {
                                    expandedOrderIds + order.id
                                }
                            },
                            onPreviewProof = { url -> previewImageUrl = url },
                            onRequestStatusChange = { targetStatus ->
                                pendingStatusChange = order to targetStatus
                            },
                            onRequestDelete = { pendingDeleteOrder = order }
                        )
                    }
                }
            }
        }
    }

    pendingStatusChange?.let { (order, targetStatus) ->
        AlertDialog(
            onDismissRequest = { pendingStatusChange = null },
            title = { Text(stringResource(R.string.admin_orders_status_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.admin_orders_status_confirm_message,
                        order.id,
                        orderStatusLabel(targetStatus)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingStatusChange = null
                        viewModel.updateOrderStatus(order, targetStatus)
                    }
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingStatusChange = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    pendingDeleteOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { pendingDeleteOrder = null },
            title = { Text(stringResource(R.string.admin_orders_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.admin_orders_delete_confirm_message,
                        order.id
                    )
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        pendingDeleteOrder = null
                        viewModel.deleteOrder(order)
                    }
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteOrder = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    previewImageUrl?.let { imageUrl ->
        Dialog(
            onDismissRequest = { previewImageUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.admin_orders_payment_proof_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(onClick = { previewImageUrl = null }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_dismiss)
                            )
                        }
                    }
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = stringResource(R.string.admin_orders_payment_proof_label),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: OrderDto,
    expanded: Boolean,
    isSubmitting: Boolean,
    onToggleExpand: () -> Unit,
    onPreviewProof: (String) -> Unit,
    onRequestStatusChange: (String) -> Unit,
    onRequestDelete: () -> Unit
) {
    val customerDisplay = order.user?.name?.takeIf { it.isNotBlank() }
        ?: stringResource(
            R.string.admin_orders_customer_fallback,
            order.userId?.toString() ?: stringResource(R.string.empty_value_dash)
        )
    val formattedDate = formatIsoDateShort(order.createdAt)
    val extraPairs = remember(order.extraAttributes) { order.extraAttributes.toDisplayPairs() }
    val proofUrl = remember(order.paymentProofUrl) {
        order.paymentProofUrl
            ?.takeIf { it.isNotBlank() }
            ?.let { RetrofitClient.buildImageUrl(it) }
            ?.takeIf { it.isNotBlank() }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.order_number_format, order.id),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OrderStatusBadge(status = order.status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.admin_orders_customer_label, customerDisplay),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatRupiahIdr(order.totalAmount),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (formattedDate != null) {
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.action_hide_detail else R.string.action_show_detail
                    )
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider()

                    // Alamat Pengiriman
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.admin_orders_address_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = order.shippingAddress,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    // Atribut Pengiriman Dinamis
                    if (extraPairs.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.admin_orders_extra_attributes_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            extraPairs.forEach { (k, v) ->
                                Text(
                                    text = stringResource(R.string.key_value_format, k, v),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Rincian Item
                    if (order.items.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.admin_orders_items_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            order.items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.product?.name?.takeIf { it.isNotBlank() }
                                            ?: stringResource(
                                                R.string.order_product_fallback,
                                                item.productId
                                            ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.admin_orders_item_qty_price,
                                            item.quantity,
                                            formatRupiahIdr(item.price)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Total
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.admin_orders_total_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatRupiahIdr(order.totalAmount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Bukti Pembayaran
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.admin_orders_payment_proof_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (proofUrl != null) {
                            AsyncImage(
                                model = proofUrl,
                                contentDescription = stringResource(R.string.admin_orders_payment_proof_label),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onPreviewProof(proofUrl) }
                            )
                            Text(
                                text = stringResource(R.string.admin_orders_tap_to_zoom),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_orders_no_payment_proof),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    // Aksi sesuai status SRS
                    when {
                        order.status.equals(OrderStatus.PENDING_CONFIRMATION, ignoreCase = true) -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onRequestStatusChange(OrderStatus.PROCESSING) },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.admin_orders_action_process))
                                }
                                OutlinedButton(
                                    onClick = { onRequestStatusChange(OrderStatus.CANCELLED) },
                                    enabled = !isSubmitting,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.admin_orders_action_cancel))
                                }
                            }
                        }
                        order.status.equals(OrderStatus.PROCESSING, ignoreCase = true) -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onRequestStatusChange(OrderStatus.COMPLETED) },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.admin_orders_action_complete))
                                }
                                OutlinedButton(
                                    onClick = { onRequestStatusChange(OrderStatus.CANCELLED) },
                                    enabled = !isSubmitting,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.admin_orders_action_cancel))
                                }
                            }
                        }
                        order.status.equals(OrderStatus.CANCELLED, ignoreCase = true) -> {
                            OutlinedButton(
                                onClick = onRequestDelete,
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.admin_orders_action_delete))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderStatusBadge(status: String) {
    val (container, content) = when {
        status.equals(OrderStatus.PENDING_CONFIRMATION, ignoreCase = true) ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        status.equals(OrderStatus.PROCESSING, ignoreCase = true) ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        status.equals(OrderStatus.COMPLETED, ignoreCase = true) ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        status.equals(OrderStatus.CANCELLED, ignoreCase = true) ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        else ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = container
    ) {
        Text(
            text = orderStatusLabel(status),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun orderStatusLabel(status: String): String = when {
    status.equals(OrderStatus.PENDING_CONFIRMATION, ignoreCase = true) ->
        stringResource(R.string.order_status_pending)
    status.equals(OrderStatus.PROCESSING, ignoreCase = true) ->
        stringResource(R.string.order_status_processing)
    status.equals(OrderStatus.COMPLETED, ignoreCase = true) ->
        stringResource(R.string.order_status_completed)
    status.equals(OrderStatus.CANCELLED, ignoreCase = true) ->
        stringResource(R.string.order_status_cancelled)
    else -> status
}

@Composable
private fun AdminOrderMessage.resolve(): String = when (this) {
    is AdminOrderMessage.Text -> value
    is AdminOrderMessage.Res -> if (args.isEmpty()) {
        stringResource(resId)
    } else {
        stringResource(resId, *args.toTypedArray())
    }
}