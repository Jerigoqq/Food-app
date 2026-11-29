package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdminMetrics
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.ui.components.ContactCustomerRow
import com.example.ui.components.LiveOrdersMapCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.OrderStepTracker
import com.example.ui.components.formatOrderTimestamp
import com.example.ui.state.AdminOrderFilter
import com.example.ui.state.UiState
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.BasilGreen
import com.example.ui.theme.BasilGreenContainer
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CobaltBlueContainer
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedContainer
import com.example.ui.theme.GoldenTurmeric
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RichEspresso
import com.example.ui.theme.SaffronOrange
import com.example.ui.theme.SoftApricot
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    ordersState: UiState<List<Order>>,
    metrics: AdminMetrics,
    activeLiveOrders: List<Order>,
    filteredOrders: List<Order>,
    selectedFilter: AdminOrderFilter,
    selectedOrder: Order?,
    isUpdatingOrder: Boolean,
    onSelectFilter: (AdminOrderFilter) -> Unit,
    onSelectOrder: (String?) -> Unit,
    onUpdateStatus: (String, OrderStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    when (ordersState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SaffronOrange)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(
                        text = ordersState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        }

        is UiState.Success -> {
            BoxWithConstraints(modifier = modifier.fillMaxSize()) {
                val isWideLayout = maxWidth >= 840.dp

                if (isWideLayout) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AdminMainFeed(
                            metrics = metrics,
                            activeLiveOrders = activeLiveOrders,
                            filteredOrders = filteredOrders,
                            selectedFilter = selectedFilter,
                            selectedOrderId = selectedOrder?.id,
                            onSelectFilter = onSelectFilter,
                            onSelectOrder = { onSelectOrder(it) },
                            modifier = Modifier.weight(1.15f)
                        )

                        Surface(
                            color = PureWhite,
                            shape = RoundedCornerShape(22.dp),
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .weight(0.85f)
                                .padding(vertical = 12.dp)
                        ) {
                            if (selectedOrder != null) {
                                OrderDetailContent(
                                    order = selectedOrder,
                                    isUpdating = isUpdatingOrder,
                                    onUpdateStatus = { newStatus ->
                                        onUpdateStatus(selectedOrder.id, newStatus)
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(18.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Select any order or map pin to view customer details & live GPS.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    AdminMainFeed(
                        metrics = metrics,
                        activeLiveOrders = activeLiveOrders,
                        filteredOrders = filteredOrders,
                        selectedFilter = selectedFilter,
                        selectedOrderId = selectedOrder?.id,
                        onSelectFilter = onSelectFilter,
                        onSelectOrder = { onSelectOrder(it) },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (selectedOrder != null) {
                        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                        ModalBottomSheet(
                            onDismissRequest = { onSelectOrder(null) },
                            sheetState = sheetState,
                            containerColor = PureWhite
                        ) {
                            OrderDetailContent(
                                order = selectedOrder,
                                isUpdating = isUpdatingOrder,
                                onUpdateStatus = { newStatus ->
                                    onUpdateStatus(selectedOrder.id, newStatus)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp)
                                    .navigationBarsPadding()
                                    .padding(bottom = 24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminMainFeed(
    metrics: AdminMetrics,
    activeLiveOrders: List<Order>,
    filteredOrders: List<Order>,
    selectedFilter: AdminOrderFilter,
    selectedOrderId: String?,
    onSelectFilter: (AdminOrderFilter) -> Unit,
    onSelectOrder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
    ) {
        // 1. Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = "Owner verified",
                            tint = SaffronOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Owner Dashboard",
                            style = MaterialTheme.typography.headlineMedium,
                            color = RichEspresso
                        )
                    }
                    Text(
                        text = "Real-time kitchen orders & live customer GPS pins",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = BasilGreenContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(BasilGreen)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Live",
                            style = MaterialTheme.typography.labelMedium,
                            color = BasilGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 2. All 8 Dashboard Metrics (including Total Sales)
        item {
            FlowRow(
                maxItemsInEachRow = 4,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricTile("Total Sales", "₹${metrics.totalSalesInr}", SaffronOrange, SoftApricot, Modifier.weight(1f))
                MetricTile("Total Orders", "${metrics.totalOrders}", RichEspresso, PureWhite, Modifier.weight(1f))
                MetricTile("New", "${metrics.newOrders}", SaffronOrange, PureWhite, Modifier.weight(1f))
                MetricTile("Accepted", "${metrics.acceptedOrders}", AmberGoldDark, GoldenTurmeric.copy(alpha = 0.55f), Modifier.weight(1f))
                MetricTile("Preparing", "${metrics.preparingOrders}", CobaltBlue, CobaltBlueContainer, Modifier.weight(1f))
                MetricTile("Out Delivery", "${metrics.outForDeliveryOrders}", BasilGreen, BasilGreenContainer, Modifier.weight(1f))
                MetricTile("Delivered", "${metrics.deliveredOrders}", BasilGreen, PureWhite, Modifier.weight(1f))
                MetricTile("Cancelled", "${metrics.cancelledOrders}", CrimsonRed, CrimsonRedContainer, Modifier.weight(1f))
            }
        }

        // 3. Multi-Customer Live GPS Map
        item {
            val activeLocatedCount = activeLiveOrders.count { it.hasLocation }
            LiveOrdersMapCard(
                orders = activeLiveOrders,
                selectedOrderId = selectedOrderId,
                onMarkerClick = { order -> onSelectOrder(order.id) },
                title = "Live Customer Locations ($activeLocatedCount active)",
                mapHeight = 250.dp
            )
        }

        // 4. Filter Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(AdminOrderFilter.entries) { filter ->
                    val isSelected = filter == selectedFilter
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SaffronOrange,
                            selectedLabelColor = PureWhite,
                            containerColor = PureWhite
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("admin_filter_${filter.name}")
                    )
                }
            }
        }

        // 5. Orders List
        if (filteredOrders.isEmpty()) {
            item {
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No orders in '${selectedFilter.label}' right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                AdminOrderSummaryCard(
                    order = order,
                    isSelected = order.id == selectedOrderId,
                    onClick = { onSelectOrder(order.id) }
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = RichEspresso.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminOrderSummaryCard(
    order: Order,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val shortId = order.id.take(6).uppercase(Locale.ROOT)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, SaffronOrange, RoundedCornerShape(18.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .testTag("admin_order_card_${order.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "#$shortId • ${order.customerName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                OrderStatusBadge(status = order.orderStatus)
            }

            Text(
                text = order.items.joinToString(", ") { "${it.quantity}× ${it.name}" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (order.hasLocation) Icons.Default.GpsFixed else Icons.Default.LocationOff,
                        contentDescription = null,
                        tint = if (order.hasLocation) BasilGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (order.hasLocation) "GPS Active" else "Address Only",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (order.hasLocation) BasilGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "₹${order.totalAmount} (${order.totalItems} items)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SaffronOrange
                )
            }
        }
    }
}

@Composable
private fun OrderDetailContent(
    order: Order,
    isUpdating: Boolean,
    onUpdateStatus: (OrderStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val shortId = order.id.take(6).uppercase(Locale.ROOT)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Order #$shortId",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Placed ${formatOrderTimestamp(order.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OrderStatusBadge(status = order.orderStatus)
        }

        OrderStepTracker(status = order.orderStatus)

        // Customer Contact & Address
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = SaffronOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = SaffronOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = order.customerPhone,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = SaffronOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = order.deliveryAddress,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (order.instructions.isNotBlank()) {
                    Text(
                        text = "Note: ${order.instructions}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SaffronOrange,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Call & WhatsApp buttons
        ContactCustomerRow(
            phoneNumber = order.customerPhone,
            orderId = order.id,
            customerName = order.customerName
        )

        // Live GPS Map for this customer
        if (order.hasLocation) {
            LiveOrdersMapCard(
                orders = listOf(order),
                selectedOrderId = order.id,
                onMarkerClick = {},
                title = "Customer Live GPS Pin",
                mapHeight = 190.dp
            )
        }

        // Order Items & Total
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Order Items",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                order.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${item.quantity} × ${item.name}", style = MaterialTheme.typography.bodyMedium)
                        Text("₹${item.unitPrice * item.quantity}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Amount", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "₹${order.totalAmount}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SaffronOrange
                    )
                }
            }
        }

        // Order Management Status Actions
        Text(
            text = "Manage Order Status",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        if (isUpdating) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Updating order status…", style = MaterialTheme.typography.bodySmall)
            }
        }

        when (order.orderStatus) {
            OrderStatus.NEW -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onUpdateStatus(OrderStatus.ACCEPTED) },
                        enabled = !isUpdating,
                        colors = ButtonDefaults.buttonColors(containerColor = BasilGreen, contentColor = PureWhite),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_accept_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Accept")
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                        enabled = !isUpdating,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_reject_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reject")
                    }
                }
            }

            OrderStatus.ACCEPTED -> {
                Button(
                    onClick = { onUpdateStatus(OrderStatus.PREPARING) },
                    enabled = !isUpdating,
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltBlue, contentColor = PureWhite),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_preparing_button")
                ) {
                    Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Mark as Preparing")
                }
            }

            OrderStatus.PREPARING -> {
                Button(
                    onClick = { onUpdateStatus(OrderStatus.OUT_FOR_DELIVERY) },
                    enabled = !isUpdating,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronOrange, contentColor = PureWhite),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_out_for_delivery_button")
                ) {
                    Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Mark Out for Delivery")
                }
            }

            OrderStatus.OUT_FOR_DELIVERY -> {
                Button(
                    onClick = { onUpdateStatus(OrderStatus.DELIVERED) },
                    enabled = !isUpdating,
                    colors = ButtonDefaults.buttonColors(containerColor = BasilGreen, contentColor = PureWhite),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_delivered_button")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Mark Delivered")
                }
            }

            OrderStatus.DELIVERED, OrderStatus.CANCELLED -> {
                Text(
                    text = "This order is ${order.orderStatus.label.lowercase(Locale.ROOT)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
