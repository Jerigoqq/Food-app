package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KitchenRepository
import com.example.model.AdminMetrics
import com.example.model.Order
import com.example.model.OrderStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AdminOrderFilter(val label: String) {
    ACTIVE("Active"),
    ALL("All"),
    NEW("New"),
    ACCEPTED("Accepted"),
    PREPARING("Preparing"),
    OUT_FOR_DELIVERY("On Way"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled")
}

class AdminViewModel(
    private val repository: KitchenRepository,
    currentUserId: String
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(AdminOrderFilter.ACTIVE)
    val selectedFilter: StateFlow<AdminOrderFilter> = _selectedFilter.asStateFlow()

    private val _selectedOrderId = MutableStateFlow<String?>(null)
    val selectedOrderId: StateFlow<String?> = _selectedOrderId.asStateFlow()

    private val _statusFeedback = MutableStateFlow<String?>(null)
    val statusFeedback: StateFlow<String?> = _statusFeedback.asStateFlow()

    private val _isUpdatingOrder = MutableStateFlow(false)
    val isUpdatingOrder: StateFlow<Boolean> = _isUpdatingOrder.asStateFlow()

    val ordersState: StateFlow<UiState<List<Order>>> = repository.observeAllOrdersForAdmin(currentUserId)
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing admin orders", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load orders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val metrics: StateFlow<AdminMetrics> = ordersState.map { state ->
        val orders = (state as? UiState.Success)?.data ?: emptyList()
        AdminMetrics(
            totalOrders = orders.size,
            newOrders = orders.count { it.orderStatus == OrderStatus.NEW },
            acceptedOrders = orders.count { it.orderStatus == OrderStatus.ACCEPTED },
            preparingOrders = orders.count { it.orderStatus == OrderStatus.PREPARING },
            outForDeliveryOrders = orders.count { it.orderStatus == OrderStatus.OUT_FOR_DELIVERY },
            deliveredOrders = orders.count { it.orderStatus == OrderStatus.DELIVERED },
            cancelledOrders = orders.count { it.orderStatus == OrderStatus.CANCELLED },
            totalSalesInr = orders
                .filter { it.orderStatus != OrderStatus.CANCELLED }
                .sumOf { it.totalAmount }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AdminMetrics()
    )

    val activeLiveOrders: StateFlow<List<Order>> = ordersState.map { state ->
        val orders = (state as? UiState.Success)?.data ?: emptyList()
        orders.filter { it.isActive }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val filteredOrders: StateFlow<List<Order>> = combine(
        ordersState,
        _selectedFilter
    ) { state, filter ->
        val orders = (state as? UiState.Success)?.data ?: emptyList()
        when (filter) {
            AdminOrderFilter.ACTIVE -> orders.filter { it.isActive }
            AdminOrderFilter.ALL -> orders
            AdminOrderFilter.NEW -> orders.filter { it.orderStatus == OrderStatus.NEW }
            AdminOrderFilter.ACCEPTED -> orders.filter { it.orderStatus == OrderStatus.ACCEPTED }
            AdminOrderFilter.PREPARING -> orders.filter { it.orderStatus == OrderStatus.PREPARING }
            AdminOrderFilter.OUT_FOR_DELIVERY -> orders.filter { it.orderStatus == OrderStatus.OUT_FOR_DELIVERY }
            AdminOrderFilter.DELIVERED -> orders.filter { it.orderStatus == OrderStatus.DELIVERED }
            AdminOrderFilter.CANCELLED -> orders.filter { it.orderStatus == OrderStatus.CANCELLED }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val selectedOrder: StateFlow<Order?> = combine(
        ordersState,
        _selectedOrderId
    ) { state, selectedId ->
        val orders = (state as? UiState.Success)?.data ?: emptyList()
        if (selectedId == null) null else orders.firstOrNull { it.id == selectedId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    fun selectFilter(filter: AdminOrderFilter) {
        _selectedFilter.value = filter
    }

    fun selectOrder(orderId: String?) {
        _selectedOrderId.value = orderId
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
        viewModelScope.launch {
            _isUpdatingOrder.value = true
            repository.updateOrderStatus(orderId, newStatus).fold(
                onSuccess = {
                    _statusFeedback.value = "Order updated to ${newStatus.label}"
                },
                onFailure = { error ->
                    _statusFeedback.value = error.localizedMessage ?: "Failed to update order status"
                }
            )
            _isUpdatingOrder.value = false
        }
    }

    fun clearFeedback() {
        _statusFeedback.value = null
    }

    private companion object {
        const val TAG = "AdminViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
