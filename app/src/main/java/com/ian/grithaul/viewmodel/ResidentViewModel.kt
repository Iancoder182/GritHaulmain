package com.ian.grithaul.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ian.grithaul.data.local.entities.NotificationEntity
import com.ian.grithaul.data.local.entities.OnDemandRequestEntity
import com.ian.grithaul.data.local.entities.PickupEntity
import com.ian.grithaul.data.remote.FirebaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class ResidentViewModel : ViewModel() {

    private val firebaseRepository = FirebaseRepository()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage

    private val _successMessage = MutableStateFlow("")
    val successMessage: StateFlow<String> = _successMessage

    private val _pickups = MutableStateFlow<List<PickupEntity>>(emptyList())
    val pickups: StateFlow<List<PickupEntity>> = _pickups

    private val _notifications =
        MutableStateFlow<List<NotificationEntity>>(emptyList())
    val notifications: StateFlow<List<NotificationEntity>> = _notifications

    fun fetchResidentPickups(residentId: String) {

        viewModelScope.launch {

            _isLoading.value = true

            val result =
                firebaseRepository.getPickupsByResident(residentId)

            if (result.isSuccess) {

                _pickups.value =
                    result.getOrNull() ?: emptyList()

            } else {

                _errorMessage.value =
                    result.exceptionOrNull()?.message
                        ?: "Failed to fetch pickups"
            }

            _isLoading.value = false
        }
    }

    fun requestOnDemandPickup(
        residentId: String,
        zoneId: String,
        wasteType: String,
        notes: String
    ) {

        viewModelScope.launch {

            _isLoading.value = true
            _errorMessage.value = ""

            val request = OnDemandRequestEntity(
                id = UUID.randomUUID().toString(),
                residentId = residentId,
                zoneId = zoneId,
                wasteType = wasteType,
                notes = notes,
                status = "pending"
            )

            val result =
                firebaseRepository.submitOnDemandRequest(request)

            if (result.isSuccess) {

                _successMessage.value =
                    "On-demand pickup requested successfully"

                val notification = NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = residentId,
                    title = "Pickup Request Submitted",
                    message = "Your on-demand pickup request has been submitted.",
                    type = "pickup_request",
                    isRead = false
                )

                firebaseRepository.sendNotification(notification)

            } else {

                _errorMessage.value =
                    result.exceptionOrNull()?.message
                        ?: "Failed to request pickup"
            }

            _isLoading.value = false
        }
    }

    fun fetchNotifications(userId: String) {

        viewModelScope.launch {

            _isLoading.value = true

            val result =
                firebaseRepository.getNotificationsByUser(userId)

            if (result.isSuccess) {
                _notifications.value =
                    result.getOrNull() ?: emptyList()
            }

            _isLoading.value = false
        }
    }

    // Mark a single notification as read — updates Firestore and local state
    fun markNotificationRead(notificationId: String, userId: String) {

        viewModelScope.launch {

            firebaseRepository.markNotificationAsRead(notificationId)

            // Update local state immediately so the UI reflects it without a re-fetch
            _notifications.value = _notifications.value.map { notification ->
                if (notification.id == notificationId) {
                    notification.copy(isRead = true)
                } else {
                    notification
                }
            }
        }
    }

    fun clearError() {
        _errorMessage.value = ""
    }

    fun clearSuccess() {
        _successMessage.value = ""
    }
}