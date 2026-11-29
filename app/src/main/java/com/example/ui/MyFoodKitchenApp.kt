package com.example.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.KitchenRepository
import com.example.location.LiveLocationTracker
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CheckoutBottomSheet
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.MyOrdersScreen
import com.example.ui.state.AdminViewModel
import com.example.ui.state.CustomerViewModel
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RichEspresso
import com.example.ui.theme.SaffronOrange
import com.example.ui.theme.SoftApricot
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(val label: String) {
    MENU("Menu"),
    ORDERS("My Orders"),
    ADMIN("Owner Admin")
}

@Composable
fun MyFoodKitchenApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedKitchenShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                isEmailVerified = user.isEmailVerified
            )
        }
    }
}

@Composable
private fun AuthenticatedKitchenShell(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    isEmailVerified: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val repository = remember(context) {
        val app = context.applicationContext as Application
        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
        KitchenRepository(db)
    }
    val locationTracker = remember(context) { LiveLocationTracker(context) }

    val isAdmin by repository.observeIsAdmin(currentUserId, userEmail, isEmailVerified)
        .collectAsStateWithLifecycle(
            initialValue = repository.isBootstrappedOwner(userEmail, isEmailVerified)
        )

    val customerViewModel: CustomerViewModel = viewModel(
        key = "customer_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                CustomerViewModel(
                    repository = KitchenRepository(db),
                    locationTracker = LiveLocationTracker(app),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail
                )
            }
        }
    )

    var selectedTab by remember { mutableStateOf(AppTab.MENU) }
    var showCheckoutSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedTab != AppTab.MENU) {
        selectedTab = AppTab.MENU
    }

    val filteredMenu by customerViewModel.filteredMenu.collectAsStateWithLifecycle()
    val searchQuery by customerViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by customerViewModel.selectedCategory.collectAsStateWithLifecycle()
    val cartQuantities by customerViewModel.cartQuantities.collectAsStateWithLifecycle()
    val cartItems by customerViewModel.cartItems.collectAsStateWithLifecycle()
    val totalCartCount by customerViewModel.totalCartCount.collectAsStateWithLifecycle()
    val totalCartAmountInr by customerViewModel.totalCartAmountInr.collectAsStateWithLifecycle()
    val checkoutState by customerViewModel.checkoutState.collectAsStateWithLifecycle()
    val customerOrdersState by customerViewModel.ordersState.collectAsStateWithLifecycle()
    val isLiveTrackingActive by customerViewModel.isLiveTrackingActive.collectAsStateWithLifecycle()
    val customerFeedback by customerViewModel.actionFeedback.collectAsStateWithLifecycle()

    LaunchedEffect(customerFeedback) {
        val msg = customerFeedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            customerViewModel.clearFeedback()
        }
    }

    LaunchedEffect(isAdmin) {
        if (!isAdmin && selectedTab == AppTab.ADMIN) {
            selectedTab = AppTab.MENU
        }
    }

    val visibleTabs = remember(isAdmin) {
        if (isAdmin) listOf(AppTab.MENU, AppTab.ORDERS, AppTab.ADMIN)
        else listOf(AppTab.MENU, AppTab.ORDERS)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = PureWhite,
                        tonalElevation = 4.dp
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SaffronOrange,
                                    selectedTextColor = SaffronOrange,
                                    indicatorColor = SoftApricot,
                                    unselectedIconColor = RichEspresso.copy(alpha = 0.6f),
                                    unselectedTextColor = RichEspresso.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(containerColor = PureWhite) {
                        visibleTabs.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SaffronOrange,
                                    selectedTextColor = SaffronOrange,
                                    indicatorColor = SoftApricot
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.name}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        AppTab.MENU -> {
                            CustomerHomeScreen(
                                menuItems = filteredMenu,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                cartQuantities = cartQuantities,
                                totalCartCount = totalCartCount,
                                totalCartAmountInr = totalCartAmountInr,
                                onSearchQueryChange = customerViewModel::onSearchQueryChange,
                                onCategorySelect = customerViewModel::onCategorySelected,
                                onAddItem = customerViewModel::addItem,
                                onDecrementItem = customerViewModel::decrementItem,
                                onOpenCart = { showCheckoutSheet = true },
                                onSignOutClick = {
                                    signOut(credentialManager, scope)
                                }
                            )
                        }

                        AppTab.ORDERS -> {
                            MyOrdersScreen(
                                ordersState = customerOrdersState,
                                isLiveTrackingActive = isLiveTrackingActive,
                                hasDeviceLocationPermission = locationTracker.hasLocationPermission(),
                                onStopTracking = customerViewModel::stopTrackingForOrder,
                                onResumeTracking = customerViewModel::enableTrackingForActiveOrder,
                                onPermissionGrantedForOrder = customerViewModel::enableTrackingForActiveOrder,
                                onCancelOrder = customerViewModel::cancelOrder,
                                onBrowseMenuClick = { selectedTab = AppTab.MENU }
                            )
                        }

                        AppTab.ADMIN -> {
                            if (isAdmin) {
                                AdminTabHost(
                                    currentUserId = currentUserId,
                                    snackbarHostState = snackbarHostState
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCheckoutSheet) {
        CheckoutBottomSheet(
            cartItems = cartItems,
            totalAmountInr = totalCartAmountInr,
            formState = checkoutState,
            hasDeviceLocationPermission = locationTracker.hasLocationPermission(),
            onDismiss = { showCheckoutSheet = false },
            onAddItem = customerViewModel::addItem,
            onDecrementItem = customerViewModel::decrementItem,
            onClearCart = customerViewModel::clearCart,
            onNameChange = customerViewModel::updateCustomerName,
            onPhoneChange = customerViewModel::updateCustomerPhone,
            onAddressChange = customerViewModel::updateDeliveryAddress,
            onInstructionsChange = customerViewModel::updateInstructions,
            onTrackingConsentChange = customerViewModel::setTrackingConsent,
            onLocationPermissionResult = customerViewModel::onLocationPermissionResult,
            onRefreshLocation = customerViewModel::captureLocationNow,
            onPlaceOrder = {
                customerViewModel.placeOrder {
                    showCheckoutSheet = false
                    selectedTab = AppTab.ORDERS
                }
            }
        )
    }
}

@Composable
private fun AdminTabHost(
    currentUserId: String,
    snackbarHostState: SnackbarHostState
) {
    val adminViewModel: AdminViewModel = viewModel(
        key = "admin_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AdminViewModel(
                    repository = KitchenRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val ordersState by adminViewModel.ordersState.collectAsStateWithLifecycle()
    val metrics by adminViewModel.metrics.collectAsStateWithLifecycle()
    val activeLiveOrders by adminViewModel.activeLiveOrders.collectAsStateWithLifecycle()
    val filteredOrders by adminViewModel.filteredOrders.collectAsStateWithLifecycle()
    val selectedFilter by adminViewModel.selectedFilter.collectAsStateWithLifecycle()
    val selectedOrder by adminViewModel.selectedOrder.collectAsStateWithLifecycle()
    val isUpdatingOrder by adminViewModel.isUpdatingOrder.collectAsStateWithLifecycle()
    val statusFeedback by adminViewModel.statusFeedback.collectAsStateWithLifecycle()

    LaunchedEffect(statusFeedback) {
        val msg = statusFeedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            adminViewModel.clearFeedback()
        }
    }

    AdminDashboardScreen(
        ordersState = ordersState,
        metrics = metrics,
        activeLiveOrders = activeLiveOrders,
        filteredOrders = filteredOrders,
        selectedFilter = selectedFilter,
        selectedOrder = selectedOrder,
        isUpdatingOrder = isUpdatingOrder,
        onSelectFilter = adminViewModel::selectFilter,
        onSelectOrder = adminViewModel::selectOrder,
        onUpdateStatus = adminViewModel::updateOrderStatus
    )
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.MENU -> if (selected) Icons.Filled.RestaurantMenu else Icons.Outlined.RestaurantMenu
    AppTab.ORDERS -> if (selected) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong
    AppTab.ADMIN -> if (selected) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
}
