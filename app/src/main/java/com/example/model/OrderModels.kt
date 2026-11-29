package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OrderStatus(val label: String, val stepIndex: Int) {
    NEW("New Order", 0),
    ACCEPTED("Accepted", 1),
    PREPARING("Preparing", 2),
    OUT_FOR_DELIVERY("Out for Delivery", 3),
    DELIVERED("Delivered", 4),
    CANCELLED("Cancelled", -1);

    val isActive: Boolean
        get() = this == NEW || this == ACCEPTED || this == PREPARING || this == OUT_FOR_DELIVERY

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            enumValues<OrderStatus>().firstOrNull { it.name == raw } ?: NEW
    }
}

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val menuItemId: String = "",
    val name: String = "",
    val unitPrice: Long = MenuItem.FIXED_PRICE_INR.toLong(),
    val quantity: Long = 1L
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val instructions: String = "",
    val items: List<OrderItem> = emptyList(),
    val totalItems: Long = 0L,
    val totalAmount: Long = 0L,
    val status: String = OrderStatus.NEW.name,
    val trackingConsent: Boolean = false,
    val hasLocation: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val locationUpdatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val orderStatus: OrderStatus
        get() = OrderStatus.fromRaw(status)

    val isActive: Boolean
        get() = orderStatus.isActive
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val defaultAddress: String = "",
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminMetrics(
    val totalOrders: Int = 0,
    val newOrders: Int = 0,
    val acceptedOrders: Int = 0,
    val preparingOrders: Int = 0,
    val outForDeliveryOrders: Int = 0,
    val deliveredOrders: Int = 0,
    val cancelledOrders: Int = 0,
    val totalSalesInr: Long = 0L
)
