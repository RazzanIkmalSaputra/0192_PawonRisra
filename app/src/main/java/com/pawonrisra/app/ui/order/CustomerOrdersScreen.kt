package com.pawonrisra.app.ui.order

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pawonrisra.app.R
import com.pawonrisra.app.data.remote.RetrofitClient
import com.pawonrisra.app.data.remote.dto.OrderDto
import com.pawonrisra.app.data.remote.dto.OrderStatus
import com.pawonrisra.app.data.remote.dto.toDisplayPairs
import com.pawonrisra.app.ui.util.UiText
import com.pawonrisra.app.ui.util.formatOrderDate
import com.pawonrisra.app.ui.util.formatRupiah

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerOrdersScreen(
    viewModel: OrderViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var searchInput by rememberSaveable { mutableStateOf(uiState.searchQuery) }
    var expandedOrderId by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingUploadOrderId by rememberSaveable { mutableStateOf<Int?>(null) }
    var orderToCancel by remember { mutableStateOf<OrderDto?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetOrderId = pendingUploadOrderId
        pendingUploadOrderId = null
        if (uri != null && targetOrderId != null) {
            viewModel.uploadPaymentProof(targetOrderId, uri)
        }
    }

    val feedbackMessage = uiState.errorMessage ?: uiState.successMessage
    val feedbackText = feedbackMessage?.asString()

    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null && feedbackText != null) {
            snackbarHostState.showSnackbar(feedbackText)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.orders) {
        if (expandedOrderId == null && uiState.orders.isNotEmpty()) {
            expandedOrderId = uiState.orders.first().id
        }
    }

    orderToCancel?.let { order ->
        AlertDialog(
            onDismissRequest = { orderToCancel = null },
            title = { Text(stringResource(R.string.dialog_cancel_order_title)) },
            text = { Text(stringResource(R.string.dialog_cancel_order_message, order.id)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        orderToCancel = null
                        viewModel.cancelOrder(order)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm_cancel),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToCancel = null }) {
                    Text(stringResource(R.string.action_dismiss))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.orders_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadMyOrders(search = searchInput) }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.action_refresh)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchInput,
                onValueChange = {
                    searchInput = it
                    viewModel.loadMyOrders(search = it)
                },
                placeholder = { Text(stringResource(R.string.search_order_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchInput.isNotEmpty()) {
                        IconButton(onClick = {
                            searchInput = ""
                            viewModel.loadMyOrders(search = "")
                        }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )

            if (uiState.isLoadingOrders && uiState.orders.isNotEmpty()) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(4.dp))
            }

            when {
                uiState.isLoadingOrders && uiState.orders.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                uiState.orders.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.orders_empty_message),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.orders, key = { it.id }) { order ->
                            OrderCard(
                                order = order,
                                isExpanded = expandedOrderId == order.id,
                                isUploading = uiState.uploadingOrderId == order.id,
                                isCancelling = uiState.cancellingOrderId == order.id,
                                onToggleExpand = {
                                    expandedOrderId = if (expandedOrderId == order.id) null else order.id
                                },
                                onUploadPaymentProof = {
                                    pendingUploadOrderId = order.id
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onCancelClick = { orderToCancel = order }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: OrderDto,
    isExpanded: Boolean,
    isUploading: Boolean,
    isCancelling: Boolean,
    onToggleExpand: () -> Unit,
    onUploadPaymentProof: () -> Unit,
    onCancelClick: () -> Unit
) {
    val isPending = order.status.equals(OrderStatus.PENDING_CONFIRMATION, ignoreCase = true)
    val hasPaymentProof = !order.paymentProofUrl.isNullOrBlank()
    val extraPairs = remember(order.extraAttributes) { order.extraAttributes.toDisplayPairs() }
    val formattedDate = remember(order.createdAt) { formatOrderDate(order.createdAt) }

    Card(
        onClick = onToggleExpand,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.order_number_format, order.id),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (formattedDate != null) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OrderStatusBadge(status = order.status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatRupiah(order.totalAmount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(
                            if (isExpanded) R.string.action_hide_detail else R.string.action_show_detail
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (isExpanded) {
                HorizontalDivider()

                if (order.items.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.order_items_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    order.items.forEach { item ->
                        val itemName = item.product?.name
                            ?: stringResource(R.string.order_product_fallback, item.productId)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = itemName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = stringResource(
                                        R.string.order_item_qty_price_format,
                                        item.quantity,
                                        formatRupiah(item.price)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatRupiah(item.price * item.quantity),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = stringResource(R.string.order_shipping_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = order.shippingAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (extraPairs.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.order_attributes_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    extraPairs.forEach { (key, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = stringResource(R.string.order_payment_proof_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (hasPaymentProof) {
                    val proofUrl = RetrofitClient.buildImageUrl(order.paymentProofUrl)
                    AsyncImage(
                        model = proofUrl,
                        contentDescription = stringResource(R.string.order_payment_proof_uploaded),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = stringResource(R.string.order_payment_proof_uploaded),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = stringResource(R.string.order_payment_proof_missing),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isPending) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onUploadPaymentProof,
                        enabled = !isUploading && !isCancelling,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isUploading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(
                                    if (hasPaymentProof) {
                                        R.string.action_reupload_payment_proof
                                    } else {
                                        R.string.action_upload_payment_proof
                                    }
                                )
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onCancelClick,
                        enabled = !isUploading && !isCancelling,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isCancelling) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.error,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(stringResource(R.string.action_cancel_order))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderStatusBadge(status: String) {
    val label = orderStatusUiText(status).asString()
    val containerColor = when {
        status.equals(OrderStatus.COMPLETED, ignoreCase = true) -> MaterialTheme.colorScheme.primaryContainer
        status.equals(OrderStatus.PROCESSING, ignoreCase = true) -> MaterialTheme.colorScheme.secondaryContainer
        status.equals(OrderStatus.CANCELLED, ignoreCase = true) -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val contentColor = when {
        status.equals(OrderStatus.COMPLETED, ignoreCase = true) -> MaterialTheme.colorScheme.onPrimaryContainer
        status.equals(OrderStatus.PROCESSING, ignoreCase = true) -> MaterialTheme.colorScheme.onSecondaryContainer
        status.equals(OrderStatus.CANCELLED, ignoreCase = true) -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun orderStatusUiText(status: String): UiText = when {
    status.equals(OrderStatus.PENDING_CONFIRMATION, ignoreCase = true) ->
        UiText.Resource(R.string.order_status_pending)
    status.equals(OrderStatus.PROCESSING, ignoreCase = true) ->
        UiText.Resource(R.string.order_status_processing)
    status.equals(OrderStatus.COMPLETED, ignoreCase = true) ->
        UiText.Resource(R.string.order_status_completed)
    status.equals(OrderStatus.CANCELLED, ignoreCase = true) ->
        UiText.Resource(R.string.order_status_cancelled)
    else -> UiText.Dynamic(status)
}