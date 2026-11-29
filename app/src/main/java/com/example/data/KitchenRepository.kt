package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CartItem
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class KitchenRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isBootstrappedOwner(email: String?, isEmailVerified: Boolean): Boolean {
        return isEmailVerified && email?.equals(OWNER_EMAIL, ignoreCase = true) == true
    }

    fun observeIsAdmin(userId: String, email: String?, isEmailVerified: Boolean): Flow<Boolean> = flow {
        if (userId.isBlank()) {
            emit(false)
            return@flow
        }
        if (isBootstrappedOwner(email, isEmailVerified)) {
            emit(true)
            return@flow
        }
        val docPath = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { snapshot -> snapshot.exists() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, docPath)
                    }
                    emit(false)
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docPath = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docPath)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(
        name: String,
        phone: String,
        defaultAddress: String,
        email: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanPhone = phone.trim()
            val cleanAddress = defaultAddress.trim()
            require(cleanName.length in 1..80) { "Please enter your name (1-80 characters)." }
            require(cleanPhone.length in 7..20) { "Please enter a valid mobile number (7-20 characters)." }
            require(cleanAddress.length in 5..300) { "Please enter your full delivery address (at least 5 characters)." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            val cleanEmail = email?.trim()?.takeIf { it.isNotEmpty() && it.length <= 120 }

            if (exists) {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "defaultAddress" to cleanAddress,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail != null) {
                    updates["email"] = cleanEmail
                }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "defaultAddress" to cleanAddress,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail != null) {
                    payload["email"] = cleanEmail
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeCustomerOrders(userId: String): Flow<List<Order>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllOrdersForAdmin(currentUserId: String): Flow<List<Order>> = flow {
        require(currentUserId.isNotBlank()) { "User ID must not be blank" }
        val path = "orders"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        instructions: String,
        cartItems: List<CartItem>,
        trackingConsent: Boolean,
        latitude: Double?,
        longitude: Double?
    ): Result<String> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            val cleanName = customerName.trim()
            val cleanPhone = customerPhone.trim()
            val cleanAddress = deliveryAddress.trim()
            val cleanInstructions = instructions.trim().take(250)

            require(cleanName.length in 1..80) { "Please enter your name (1-80 characters)." }
            require(cleanPhone.length in 7..20) { "Please enter a valid mobile number (7-20 characters)." }
            require(cleanAddress.length in 5..300) { "Please enter a complete delivery address." }
            require(cartItems.isNotEmpty() && cartItems.size <= 30) { "Your cart must contain between 1 and 30 items." }

            val totalItems = cartItems.sumOf { it.quantity.toLong() }
            require(totalItems in 1L..200L) { "Total quantity must be between 1 and 200." }
            val totalAmount = totalItems * MenuItem.FIXED_PRICE_INR.toLong()

            val itemsPayload = cartItems.map { cartItem ->
                mapOf(
                    "menuItemId" to cartItem.menuItem.id,
                    "name" to cartItem.menuItem.name,
                    "unitPrice" to MenuItem.FIXED_PRICE_INR.toLong(),
                    "quantity" to cartItem.quantity.toLong()
                )
            }

            val hasCoords = trackingConsent && latitude != null && longitude != null &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0

            val docRef = db.collection("orders").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "deliveryAddress" to cleanAddress,
                "instructions" to cleanInstructions,
                "items" to itemsPayload,
                "totalItems" to totalItems,
                "totalAmount" to totalAmount,
                "status" to OrderStatus.NEW.name,
                "trackingConsent" to trackingConsent,
                "hasLocation" to hasCoords,
                "latitude" to (if (hasCoords) latitude!! else 0.0),
                "longitude" to (if (hasCoords) longitude!! else 0.0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (hasCoords) {
                payload["locationUpdatedAt"] = FieldValue.serverTimestamp()
            }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderLocation(
        orderId: String,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID must not be blank" }
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "Invalid GPS coordinates" }

            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "trackingConsent" to true,
                        "hasLocation" to true,
                        "latitude" to latitude,
                        "longitude" to longitude,
                        "locationUpdatedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun disableOrderTracking(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID must not be blank" }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "trackingConsent" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelCustomerOrder(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID must not be blank" }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to OrderStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID must not be blank" }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val OWNER_EMAIL = "gk29857@gmail.com"
    }
}
