package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KitchenRepository
import com.example.location.GpsCoordinate
import com.example.location.LiveLocationTracker
import com.example.model.CartItem
import com.example.model.MenuCatalog
import com.example.model.MenuCategory
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CheckoutFormState(
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val instructions: String = "",
    val trackingConsent: Boolean = false,
    val capturedLocation: GpsCoordinate? = null,
    val isCapturingLocation: Boolean = false,
    val isSubmittingOrder: Boolean = false,
    val errorMessage: String? = null,
    val lastPlacedOrderId: String? = null
)

class CustomerViewModel(
    private val repository: KitchenRepository,
    private val locationTracker: LiveLocationTracker,
    private val currentUserId: String,
    private val userDisplayName: String?,
    private val userEmail: String?
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(MenuCategory.ALL)
    val selectedCategory: StateFlow<MenuCategory> = _selectedCategory.asStateFlow()

    private val _cartQuantities = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cartQuantities: StateFlow<Map<String, Int>> = _cartQuantities.asStateFlow()

    private val _checkoutState = MutableStateFlow(
        CheckoutFormState(customerName = userDisplayName.orEmpty())
    )
    val checkoutState: StateFlow<CheckoutFormState> = _checkoutState.asStateFlow()

    private val _isLiveTrackingActive = MutableStateFlow(false)
    val isLiveTrackingActive: StateFlow<Boolean> = _isLiveTrackingActive.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    private var trackingJob: Job? = null
    private var trackedOrderId: String? = null
    private var profileLoadedOnce = false

    val filteredMenu: StateFlow<List<MenuItem>> = combine(
        _searchQuery,
        _selectedCategory
    ) { query, category ->
        val q = query.trim().lowercase()
        MenuCatalog.items.filter { item ->
            val matchesCategory = category == MenuCategory.ALL || item.category == category
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.category.label.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MenuCatalog.items
    )

    val cartItems: StateFlow<List<CartItem>> = _cartQuantities.map { qtyMap ->
        MenuCatalog.items.mapNotNull { item ->
            val qty = qtyMap[item.id] ?: 0
            if (qty > 0) CartItem(item, qty) else null
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val totalCartCount: StateFlow<Int> = _cartQuantities.map { qtyMap ->
        qtyMap.values.sum()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = 0
    )

    val totalCartAmountInr: StateFlow<Int> = totalCartCount.map { count ->
        count * MenuItem.FIXED_PRICE_INR
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = 0
    )

    val ordersState: StateFlow<UiState<List<Order>>> = repository.observeCustomerOrders(currentUserId)
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing customer orders", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load your orders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        observeSavedProfile()
        coordinateLiveGpsTracking()
    }

    private fun observeSavedProfile() {
        viewModelScope.launch {
            repository.observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Profile observation warning: ${(firestoreError ?: error).message}")
                }
                .collect { profile: UserProfile? ->
                    if (profile != null && !profileLoadedOnce) {
                        profileLoadedOnce = true
                        _checkoutState.update { current ->
                            current.copy(
                                customerName = current.customerName.ifBlank { profile.name },
                                customerPhone = current.customerPhone.ifBlank { profile.phone },
                                deliveryAddress = current.deliveryAddress.ifBlank { profile.defaultAddress }
                            )
                        }
                    }
                }
        }
    }

    private fun coordinateLiveGpsTracking() {
        viewModelScope.launch {
            ordersState.collect { state ->
                val orders = (state as? UiState.Success)?.data ?: emptyList()
                val activeConsentOrder = orders.firstOrNull { order ->
                    order.isActive && order.trackingConsent
                }

                if (activeConsentOrder != null && locationTracker.hasLocationPermission()) {
                    if (trackedOrderId != activeConsentOrder.id || trackingJob?.isActive != true) {
                        startTrackingForOrder(activeConsentOrder.id)
                    }
                } else {
                    stopLiveTracking()
                }
            }
        }
    }

    private fun startTrackingForOrder(orderId: String) {
        stopLiveTracking()
        trackedOrderId = orderId
        _isLiveTrackingActive.value = true
        trackingJob = viewModelScope.launch {
            // Send immediate fresh fix first, then continue periodic updates
            locationTracker.fetchCurrentLocation()?.let { coord ->
                repository.updateOrderLocation(orderId, coord.latitude, coord.longitude)
            }
            locationTracker.observeLocationUpdates()
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w(TAG, "Location stream ended: ${e.message}")
                }
                .collect { coord ->
                    repository.updateOrderLocation(orderId, coord.latitude, coord.longitude)
                }
        }
    }

    private fun stopLiveTracking() {
        trackingJob?.cancel()
        trackingJob = null
        trackedOrderId = null
        _isLiveTrackingActive.value = false
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: MenuCategory) {
        _selectedCategory.value = category
    }

    fun addItem(menuItemId: String) {
        _cartQuantities.update { current ->
            val updated = current.toMutableMap()
            updated[menuItemId] = ((updated[menuItemId] ?: 0) + 1).coerceAtMost(50)
            updated
        }
    }

    fun decrementItem(menuItemId: String) {
        _cartQuantities.update { current ->
            val updated = current.toMutableMap()
            val qty = (updated[menuItemId] ?: 0) - 1
            if (qty <= 0) updated.remove(menuItemId) else updated[menuItemId] = qty
            updated
        }
    }

    fun clearCart() {
        _cartQuantities.value = emptyMap()
    }

    fun updateCustomerName(value: String) {
        _checkoutState.update { it.copy(customerName = value, errorMessage = null) }
    }

    fun updateCustomerPhone(value: String) {
        _checkoutState.update { it.copy(customerPhone = value, errorMessage = null) }
    }

    fun updateDeliveryAddress(value: String) {
        _checkoutState.update { it.copy(deliveryAddress = value, errorMessage = null) }
    }

    fun updateInstructions(value: String) {
        _checkoutState.update { it.copy(instructions = value, errorMessage = null) }
    }

    fun setTrackingConsent(enabled: Boolean) {
        _checkoutState.update {
            it.copy(
                trackingConsent = enabled,
                capturedLocation = if (enabled) it.capturedLocation else null,
                errorMessage = null
            )
        }
        if (enabled && locationTracker.hasLocationPermission()) {
            captureLocationNow()
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            _checkoutState.update { it.copy(trackingConsent = true, errorMessage = null) }
            captureLocationNow()
        } else {
            _checkoutState.update {
                it.copy(
                    trackingConsent = false,
                    capturedLocation = null,
                    errorMessage = "GPS permission was declined. You can still order by entering your address."
                )
            }
        }
    }

    fun captureLocationNow() {
        if (!locationTracker.hasLocationPermission()) return
        viewModelScope.launch {
            _checkoutState.update { it.copy(isCapturingLocation = true, errorMessage = null) }
            val coord = locationTracker.fetchCurrentLocation()
            _checkoutState.update {
                it.copy(
                    isCapturingLocation = false,
                    capturedLocation = coord,
                    trackingConsent = if (coord != null) true else it.trackingConsent,
                    errorMessage = if (coord == null) {
                        "Could not read GPS fix yet. Make sure device location is enabled."
                    } else null
                )
            }
        }
    }

    fun placeOrder(onSuccess: (String) -> Unit) {
        val currentCart = cartItems.value
        val form = _checkoutState.value

        if (currentCart.isEmpty()) {
            _checkoutState.update { it.copy(errorMessage = "Add at least one ₹99 dish to your cart.") }
            return
        }
        if (form.customerName.trim().isEmpty()) {
            _checkoutState.update { it.copy(errorMessage = "Please enter your full name.") }
            return
        }
        if (form.customerPhone.trim().length < 7) {
            _checkoutState.update { it.copy(errorMessage = "Please enter a valid mobile number.") }
            return
        }
        if (form.deliveryAddress.trim().length < 5) {
            _checkoutState.update { it.copy(errorMessage = "Please enter your complete delivery address.") }
            return
        }

        viewModelScope.launch {
            _checkoutState.update { it.copy(isSubmittingOrder = true, errorMessage = null) }

            val liveCoord = if (form.trackingConsent && locationTracker.hasLocationPermission()) {
                form.capturedLocation ?: locationTracker.fetchCurrentLocation()
            } else {
                null
            }

            // Save customer registration profile for faster repeat checkouts
            repository.saveUserProfile(
                name = form.customerName,
                phone = form.customerPhone,
                defaultAddress = form.deliveryAddress,
                email = userEmail
            )

            val result = repository.placeOrder(
                customerName = form.customerName,
                customerPhone = form.customerPhone,
                deliveryAddress = form.deliveryAddress,
                instructions = form.instructions,
                cartItems = currentCart,
                trackingConsent = form.trackingConsent && locationTracker.hasLocationPermission(),
                latitude = liveCoord?.latitude,
                longitude = liveCoord?.longitude
            )

            result.fold(
                onSuccess = { orderId ->
                    clearCart()
                    _checkoutState.update {
                        it.copy(
                            isSubmittingOrder = false,
                            instructions = "",
                            capturedLocation = liveCoord,
                            lastPlacedOrderId = orderId
                        )
                    }
                    _actionFeedback.value = "Order placed! Total ₹${currentCart.sumOf { it.lineTotalInr }}"
                    onSuccess(orderId)
                },
                onFailure = { error ->
                    _checkoutState.update {
                        it.copy(
                            isSubmittingOrder = false,
                            errorMessage = error.localizedMessage ?: "Failed to place order. Please try again."
                        )
                    }
                }
            )
        }
    }

    fun stopTrackingForOrder(orderId: String) {
        viewModelScope.launch {
            repository.disableOrderTracking(orderId).fold(
                onSuccess = {
                    stopLiveTracking()
                    _actionFeedback.value = "Live GPS sharing turned off for this order."
                },
                onFailure = { e ->
                    _actionFeedback.value = e.localizedMessage ?: "Could not stop tracking."
                }
            )
        }
    }

    fun enableTrackingForActiveOrder(orderId: String) {
        if (!locationTracker.hasLocationPermission()) return
        viewModelScope.launch {
            val coord = locationTracker.fetchCurrentLocation()
            if (coord != null) {
                repository.updateOrderLocation(orderId, coord.latitude, coord.longitude).fold(
                    onSuccess = {
                        startTrackingForOrder(orderId)
                        _actionFeedback.value = "Live GPS location sharing resumed."
                    },
                    onFailure = { e ->
                        _actionFeedback.value = e.localizedMessage ?: "Could not update GPS location."
                    }
                )
            } else {
                _actionFeedback.value = "Unable to get GPS signal right now."
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            repository.cancelCustomerOrder(orderId).fold(
                onSuccess = {
                    stopLiveTracking()
                    _actionFeedback.value = "Order cancelled and GPS tracking stopped."
                },
                onFailure = { e ->
                    _actionFeedback.value = e.localizedMessage ?: "Only new orders can be cancelled."
                }
            )
        }
    }

    fun clearFeedback() {
        _actionFeedback.value = null
    }

    override fun onCleared() {
        super.onCleared()
        stopLiveTracking()
    }

    private companion object {
        const val TAG = "CustomerViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
