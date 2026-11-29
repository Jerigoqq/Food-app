package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.ui.theme.BasilGreen
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SaffronOrange
import com.example.ui.theme.WarmAmber
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale
import kotlin.math.roundToInt

private fun hasConfiguredMapsApiKey(): Boolean {
    val key = BuildConfig.GOOGLE_MAPS_API_KEY.trim()
    return key.isNotEmpty() &&
        key != "YOUR_GOOGLE_MAPS_API_KEY" &&
        !key.startsWith("MY_")
}

@Composable
fun LiveOrdersMapCard(
    orders: List<Order>,
    selectedOrderId: String?,
    onMarkerClick: (Order) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    mapHeight: Dp = 250.dp
) {
    val context = LocalContext.current
    val locatedOrders = remember(orders) {
        orders.filter { it.hasLocation && (it.latitude != 0.0 || it.longitude != 0.0) }
    }
    val focusedOrder = remember(locatedOrders, selectedOrderId) {
        locatedOrders.firstOrNull { it.id == selectedOrderId } ?: locatedOrders.firstOrNull()
    }
    val mapsConfigured = remember { hasConfiguredMapsApiKey() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (locatedOrders.isNotEmpty()) BasilGreen else MaterialTheme.colorScheme.outline)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (focusedOrder != null) {
                    TextButton(
                        onClick = {
                            launchExternalGoogleMaps(
                                context,
                                focusedOrder.latitude,
                                focusedOrder.longitude,
                                "${focusedOrder.customerName} (#${focusedOrder.id.take(6)})"
                            )
                        },
                        modifier = Modifier.testTag("open_external_maps_button")
                    ) {
                        Text("Open Maps", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.OpenInNew,
                            contentDescription = "Open in Google Maps",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (locatedOrders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Waiting for GPS",
                            tint = SaffronOrange,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No live customer GPS pins active yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pins appear here automatically when a customer grants GPS permission.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (mapsConfigured) {
                GoogleMapSection(
                    locatedOrders = locatedOrders,
                    selectedOrderId = selectedOrderId,
                    onMarkerClick = onMarkerClick,
                    mapHeight = mapHeight
                )
            } else {
                LiveCoordinateRadarFallback(
                    locatedOrders = locatedOrders,
                    selectedOrderId = selectedOrderId,
                    onMarkerClick = onMarkerClick,
                    mapHeight = mapHeight
                )
            }

            if (focusedOrder != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = SaffronOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${focusedOrder.customerName} • ${
                                    String.format(
                                        Locale.US,
                                        "%.4f, %.4f",
                                        focusedOrder.latitude,
                                        focusedOrder.longitude
                                    )
                                }",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = formatOrderTimestamp(focusedOrder.locationUpdatedAt ?: focusedOrder.updatedAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleMapSection(
    locatedOrders: List<Order>,
    selectedOrderId: String?,
    onMarkerClick: (Order) -> Unit,
    mapHeight: Dp
) {
    val first = locatedOrders.first()
    val defaultLatLng = LatLng(first.latitude, first.longitude)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultLatLng, 14f)
    }

    LaunchedEffect(locatedOrders, selectedOrderId) {
        val selected = locatedOrders.firstOrNull { it.id == selectedOrderId }
        if (selected != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(selected.latitude, selected.longitude),
                    15f
                )
            )
        } else if (locatedOrders.size == 1) {
            val single = locatedOrders.first()
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(single.latitude, single.longitude),
                    14.5f
                )
            )
        } else if (locatedOrders.size > 1) {
            val builder = LatLngBounds.Builder()
            locatedOrders.forEach { builder.include(LatLng(it.latitude, it.longitude)) }
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngBounds(builder.build(), 96)
            )
        }
    }

    GoogleMap(
        modifier = Modifier
            .fillMaxWidth()
            .height(mapHeight)
            .clip(RoundedCornerShape(16.dp))
            .testTag("google_map_view"),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(isMyLocationEnabled = false),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = true,
            compassEnabled = true,
            mapToolbarEnabled = true
        )
    ) {
        locatedOrders.forEach { order ->
            val hue = when (order.orderStatus) {
                OrderStatus.NEW -> BitmapDescriptorFactory.HUE_ORANGE
                OrderStatus.ACCEPTED -> BitmapDescriptorFactory.HUE_YELLOW
                OrderStatus.PREPARING -> BitmapDescriptorFactory.HUE_AZURE
                OrderStatus.OUT_FOR_DELIVERY -> BitmapDescriptorFactory.HUE_GREEN
                OrderStatus.DELIVERED -> BitmapDescriptorFactory.HUE_GREEN
                OrderStatus.CANCELLED -> BitmapDescriptorFactory.HUE_RED
            }
            val markerState = remember(order.id, order.latitude, order.longitude) {
                MarkerState(position = LatLng(order.latitude, order.longitude))
            }
            Marker(
                state = markerState,
                title = "${order.customerName} (₹${order.totalAmount})",
                snippet = "${order.orderStatus.label} • ${order.deliveryAddress}",
                icon = BitmapDescriptorFactory.defaultMarker(hue),
                onClick = {
                    onMarkerClick(order)
                    false
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveCoordinateRadarFallback(
    locatedOrders: List<Order>,
    selectedOrderId: String?,
    onMarkerClick: (Order) -> Unit,
    mapHeight: Dp
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(mapHeight)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFFFF6EB))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .testTag("gps_radar_fallback_map")
        ) {
            val minLat = locatedOrders.minOf { it.latitude }
            val maxLat = locatedOrders.maxOf { it.latitude }
            val minLng = locatedOrders.minOf { it.longitude }
            val maxLng = locatedOrders.maxOf { it.longitude }
            val latSpan = (maxLat - minLat).coerceAtLeast(0.004)
            val lngSpan = (maxLng - minLng).coerceAtLeast(0.004)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridColor = Color(0xFFEAD9C7)
                val stepX = size.width / 4f
                val stepY = size.height / 4f
                for (i in 1..3) {
                    drawLine(gridColor, Offset(stepX * i, 0f), Offset(stepX * i, size.height), strokeWidth = 2f)
                    drawLine(gridColor, Offset(0f, stepY * i), Offset(size.width, stepY * i), strokeWidth = 2f)
                }
                drawCircle(
                    color = SaffronOrange.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.36f,
                    center = Offset(size.width / 2f, size.height / 2f)
                )
            }

            Surface(
                color = PureWhite.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "Live GPS Map • Add Google Maps API key in Secrets for street tiles",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()
            val padPx = 64f

            locatedOrders.forEach { order ->
                val normX = if (locatedOrders.size == 1) 0.5f else ((order.longitude - minLng) / lngSpan).toFloat()
                val normY = if (locatedOrders.size == 1) 0.5f else (1f - ((order.latitude - minLat) / latSpan).toFloat())
                val xOffset = (padPx + normX * (widthPx - padPx * 2)).roundToInt() - 48
                val yOffset = (padPx + normY * (heightPx - padPx * 2)).roundToInt() - 24
                val isSelected = order.id == selectedOrderId
                val pinColor = markerColorForStatus(order.orderStatus)

                Surface(
                    color = if (isSelected) pinColor else PureWhite,
                    contentColor = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(50),
                    shadowElevation = if (isSelected) 6.dp else 3.dp,
                    modifier = Modifier
                        .offset { IntOffset(xOffset.coerceAtLeast(12), yOffset.coerceAtLeast(44)) }
                        .border(2.dp, pinColor, RoundedCornerShape(50))
                        .clickable { onMarkerClick(order) }
                        .testTag("map_marker_${order.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = order.customerName,
                            tint = if (isSelected) PureWhite else pinColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = order.customerName.substringBefore(" "),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (locatedOrders.size > 1) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                locatedOrders.forEach { order ->
                    val pinColor = markerColorForStatus(order.orderStatus)
                    Surface(
                        color = if (order.id == selectedOrderId) pinColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { onMarkerClick(order) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(pinColor)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${order.customerName} (${order.orderStatus.label})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun markerColorForStatus(status: OrderStatus): Color = when (status) {
    OrderStatus.NEW -> SaffronOrange
    OrderStatus.ACCEPTED -> WarmAmber
    OrderStatus.PREPARING -> CobaltBlue
    OrderStatus.OUT_FOR_DELIVERY -> BasilGreen
    OrderStatus.DELIVERED -> BasilGreen
    OrderStatus.CANCELLED -> Color.Gray
}
