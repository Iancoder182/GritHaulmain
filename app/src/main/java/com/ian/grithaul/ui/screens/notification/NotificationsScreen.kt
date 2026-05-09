package com.ian.grithaul.ui.screens.notification

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.ian.grithaul.data.local.entities.NotificationEntity
import com.ian.grithaul.ui.theme.*
import com.ian.grithaul.ui.viewmodels.ResidentViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    navController: NavController,
    residentViewModel: ResidentViewModel = viewModel()
) {
    val notifications by residentViewModel.notifications.collectAsState()
    val isLoading by residentViewModel.isLoading.collectAsState()

    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    // Fetch notifications when screen opens
    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            residentViewModel.fetchNotifications(userId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Notifications",
                        color = TextPrimary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface
                )
            )
        },
        containerColor = BackgroundLight
    ) { padding ->

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PrimaryGreen)
                }
            }

            notifications.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "🔔", fontSize = androidx.compose.ui.unit.TextUnit.Unspecified)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No notifications yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "You're all caught up!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = notifications.sortedByDescending { it.createdAt },
                        key = { it.id }
                    ) { notification ->
                        NotificationCard(
                            notification = notification,
                            onRead = {
                                residentViewModel.markNotificationRead(notification.id, userId)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationCard(
    notification: NotificationEntity,
    onRead: () -> Unit = {}
) {
    val statusColor = when (notification.type) {
        "success", "pickup_collected"  -> StatusSuccess
        "warning", "truck_capacity"    -> StatusWarning
        "error", "missed_pickup"       -> StatusError
        else                           -> StatusInfo
    }

    val backgroundColor = if (!notification.isRead) SurfaceVariant else Surface

    // Format the timestamp into a readable relative time
    val timeLabel = remember(notification.createdAt) {
        val now = System.currentTimeMillis()
        val diff = now - notification.createdAt
        when {
            diff < 60_000L              -> "Just now"
            diff < 3_600_000L           -> "${diff / 60_000}m ago"
            diff < 86_400_000L          -> "${diff / 3_600_000}h ago"
            diff < 172_800_000L         -> "Yesterday"
            else                        -> SimpleDateFormat(
                "d MMM", Locale.getDefault()
            ).format(Date(notification.createdAt))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(BorderLight)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        onClick = { if (!notification.isRead) onRead() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Status bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(60.dp)
                    .background(statusColor)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    if (!notification.isRead) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    color = PrimaryGreen,
                                    shape = androidx.compose.foundation.shape.CircleShape
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NotificationsScreenPreview() {
    NotificationsScreen(rememberNavController())
}