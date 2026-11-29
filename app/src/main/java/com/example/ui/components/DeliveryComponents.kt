package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.OrderStatus
import com.example.ui.theme.AmberGoldDark
import com.example.ui.theme.BasilGreen
import com.example.ui.theme.BasilGreenContainer
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CobaltBlueContainer
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedContainer
import com.example.ui.theme.GoldenTurmeric
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SaffronOrange
import com.example.ui.theme.SoftApricot
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun Price99Badge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = SaffronOrange,
        contentColor = PureWhite,
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 2.dp
    ) {
        Text(
            text = "₹99",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OrderStatusBadge(
    status: OrderStatus,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when (status) {
        OrderStatus.NEW -> SoftApricot to SaffronOrange
        OrderStatus.ACCEPTED -> GoldenTurmeric to AmberGoldDark
        OrderStatus.PREPARING -> CobaltBlueContainer to CobaltBlue
        OrderStatus.OUT_FOR_DELIVERY -> Color(0xFFE8F5E9) to BasilGreen
        OrderStatus.DELIVERED -> BasilGreenContainer to BasilGreen
        OrderStatus.CANCELLED -> CrimsonRedContainer to CrimsonRed
    }

    Surface(
        modifier = modifier,
        color = bgColor,
        contentColor = textColor,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun OrderStepTracker(
    status: OrderStatus,
    modifier: Modifier = Modifier
) {
    if (status == OrderStatus.CANCELLED) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = CrimsonRedContainer,
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancelled",
                    tint = CrimsonRed
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Order was cancelled. Live GPS tracking has been stopped.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonRed,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    val steps = listOf(
        "New",
        "Accepted",
        "Preparing",
        "On Way",
        "Delivered"
    )
    val currentStep = status.stepIndex

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { index, label ->
                val isCompleted = index <= currentStep
                val isCurrent = index == currentStep
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCurrent -> SaffronOrange
                                    isCompleted -> BasilGreen
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            index == 2 && isCurrent -> Icon(
                                Icons.Default.Restaurant,
                                contentDescription = label,
                                tint = PureWhite,
                                modifier = Modifier.size(15.dp)
                            )
                            index == 3 && isCurrent -> Icon(
                                Icons.Default.LocalShipping,
                                contentDescription = label,
                                tint = PureWhite,
                                modifier = Modifier.size(15.dp)
                            )
                            isCompleted -> Icon(
                                Icons.Default.Check,
                                contentDescription = label,
                                tint = PureWhite,
                                modifier = Modifier.size(15.dp)
                            )
                            else -> Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCompleted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ContactCustomerRow(
    phoneNumber: String,
    orderId: String,
    customerName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FilledTonalButton(
            onClick = { launchPhoneDialer(context, phoneNumber) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("call_customer_button"),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = CobaltBlueContainer,
                contentColor = CobaltBlue
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Call, contentDescription = "Call customer", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Call", maxLines = 1)
        }

        FilledTonalButton(
            onClick = { launchWhatsAppChat(context, phoneNumber, orderId, customerName) },
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("whatsapp_customer_button"),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = BasilGreenContainer,
                contentColor = BasilGreen
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "WhatsApp customer", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("WhatsApp", maxLines = 1)
        }
    }
}

fun launchPhoneDialer(context: Context, rawPhone: String) {
    val sanitized = rawPhone.filter { it.isDigit() || it == '+' }
    if (sanitized.length < 7) {
        Toast.makeText(context, "Invalid phone number", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No phone dialer app found", Toast.LENGTH_SHORT).show()
    }
}

fun launchWhatsAppChat(
    context: Context,
    rawPhone: String,
    orderId: String,
    customerName: String
) {
    val digitsOnly = rawPhone.filter { it.isDigit() }
    if (digitsOnly.length < 7) {
        Toast.makeText(context, "Invalid phone number for WhatsApp", Toast.LENGTH_SHORT).show()
        return
    }
    // Prepend India country code 91 for standard 10-digit Indian mobile numbers
    val internationalDigits = if (digitsOnly.length == 10) "91$digitsOnly" else digitsOnly
    val shortOrder = orderId.take(6).uppercase(Locale.ROOT)
    val message = Uri.encode("Hello $customerName, update regarding your My Food Kitchen order #$shortOrder.")
    val uri = Uri.parse("https://wa.me/$internationalDigits?text=$message")
    val intent = Intent(Intent.ACTION_VIEW, uri)
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open WhatsApp", Toast.LENGTH_SHORT).show()
    }
}

fun launchExternalGoogleMaps(
    context: Context,
    latitude: Double,
    longitude: Double,
    label: String
) {
    val encodedLabel = Uri.encode(label)
    val uri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
    val intent = Intent(Intent.ACTION_VIEW, uri)
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        val webUri = Uri.parse("https://maps.google.com/?q=$latitude,$longitude")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        } catch (_: Exception) {
            Toast.makeText(context, "No map app available", Toast.LENGTH_SHORT).show()
        }
    }
}

fun formatOrderTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale("en", "IN"))
    return formatter.format(timestamp.toDate())
}
