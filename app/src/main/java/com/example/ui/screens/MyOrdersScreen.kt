package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.ui.components.LiveOrdersMapCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.OrderStepTracker
import com.example.ui.components.formatOrderTimestamp
import com.example.ui.state.UiState
import com.example.ui.theme.BasilGreen
import com.example.ui.theme.BasilGreenContainer
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RichEspresso
import com.example.ui.theme.SaffronOrange
import com.example.ui.theme.SoftSand
import java.util.Locale

@Composable
fun MyOrdersScreen(
    ordersState: UiState<List<Order>>,
    isLiveTrackingActive: Boolean,
    hasDeviceLocationPermission: Boolean,
    onStopTracking: (String) -> Unit,
    onResumeTracking: (String) -> Unit,
    onPermissionGrantedForOrder: (String) -> Unit,
    onCancelOrder: (String) -> Unit,
    onBrowseMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingTrackingOrderId by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val targetOrderId = pendingTrackingOrderId
        pendingTrackingOrderId = null
        if (granted && targetOrderId != null) {
            onPermissionGrantedForOrder(targetOrderId)
        }
    }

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
            val orders = ordersState.data
            if (orders.isEmpty()) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = SaffronOrange,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "No orders placed yet",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Explore our ₹99 menu and place your first order!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(18.dp))
                        OutlinedButton(
                            onClick = onBrowseMenuClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Browse ₹99 Menu")
                        }
                    }
                }
            } else {
                val activeOrders = orders.filter { it.isActive }
                val activeLocatedOrder = activeOrders.firstOrNull { it.hasLocation }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = modifier.fillMaxSize()
                ) {
                    item {
                        Text(
                            text = "My Orders",
                            style = MaterialTheme.typography.headlineMedium,
                            color = RichEspresso
                        )
                        Text(
                            text = "Track preparation status and your live delivery location.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (activeLocatedOrder != null) {
                        item {
                            LiveOrdersMapCard(
                                orders = listOf(activeLocatedOrder),
                                selectedOrderId = activeLocatedOrder.id,
                                onMarkerClick = {},
                                title = "Your Delivery Location Pin",
                                mapHeight = 210.dp
                            )
                        }
                    }

                    items(orders, key = { it.id }) { order ->
                        CustomerOrderCard(
                            order = order,
                            isLiveTrackingActive = isLiveTrackingActive && order.isActive && order.trackingConsent,
                            onStopTracking = { onStopTracking(order.id) },
                            onEnableTracking = {
                                if (hasDeviceLocationPermission) {
                                    onResumeTracking(order.id)
                                } else {
                                    pendingTrackingOrderId = order.id
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            onCancelOrder = { onCancelOrder(order.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerOrderCard(
    order: Order,
    isLiveTrackingActive: Boolean,
    onStopTracking: () -> Unit,
    onEnableTracking: () -> Unit,
    onCancelOrder: () -> Unit
) {
    val shortId = order.id.take(6).uppercase(Locale.ROOT)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_order_card_${order.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Order #$shortId",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatOrderTimestamp(order.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusBadge(status = order.orderStatus)
            }

            OrderStepTracker(status = order.orderStatus)

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                order.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${item.quantity} × ${item.name}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "₹${item.unitPrice * item.quantity}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Paid",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "₹${order.totalAmount}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SaffronOrange
                )
            }

            Text(
                text = "Deliver to: ${order.deliveryAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (order.isActive) {
                Surface(
                    color = if (order.trackingConsent) BasilGreenContainer else SoftSand,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (order.trackingConsent) Icons.Default.GpsFixed else Icons.Default.GpsOff,
                                contentDescription = null,
                                tint = if (order.trackingConsent) BasilGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isLiveTrackingActive -> "Live GPS sharing active"
                                    order.trackingConsent -> "GPS sharing enabled"
                                    else -> "GPS sharing is off"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (order.trackingConsent) BasilGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (order.trackingConsent) {
                            TextButton(onClick = onStopTracking) {
                                Text("Stop", color = CrimsonRed)
                            }
                        } else {
                            TextButton(onClick = onEnableTracking) {
                                Text("Share GPS", color = SaffronOrange)
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "GPS tracking stopped (${order.orderStatus.label}).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (order.orderStatus == OrderStatus.NEW) {
                OutlinedButton(
                    onClick = onCancelOrder,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_order_${order.id}")
                ) {
                    Text("Cancel Order")
                }
            }
        }
    }
}
