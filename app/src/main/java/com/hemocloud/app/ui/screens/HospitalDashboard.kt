package com.hemocloud.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hemocloud.app.R

@Composable
fun HospitalDashboard(
    onCreateRequest: () -> Unit,
    onViewRequests: () -> Unit,
    onOpenMap: () -> Unit,
    onProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onLogout: () -> Unit
) {
    val bg = Brush.verticalGradient(
        listOf(Color(0xFF4A0D3A), Color(0xFF102A43), Color(0xFF071A2D))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.hemocloud_logo),
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
            )
            Text(
                "Hospital Hub",
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = 12.dp)
            )
        }

        FeatureActionCard(
            title = "Create Blood Request",
            subtitle = "Request blood units for patients",
            icon = Icons.Default.Create,
            onClick = onCreateRequest
        )

        FeatureActionCard(
            title = "My Requests",
            subtitle = "Track request status",
            icon = Icons.AutoMirrored.Filled.ListAlt,
            onClick = onViewRequests
        )

        FeatureActionCard(
            title = "Map",
            subtitle = "View nearby donors and patients",
            icon = Icons.Default.LocationOn,
            onClick = onOpenMap
        )

        FeatureActionCard(
            title = "Profile",
            subtitle = "View and manage your profile",
            icon = Icons.Default.Person,
            onClick = onProfile
        )

        FeatureActionCard(
            title = "Notifications",
            subtitle = "View your notifications",
            icon = Icons.Default.Notifications,
            onClick = onOpenNotifications
        )

        FeatureActionCard(
            title = "Logout",
            subtitle = "Sign out of your account",
            icon = Icons.AutoMirrored.Filled.Logout,
            onClick = onLogout
        )
        
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeatureActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2540))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
            Column {
                Text(text = title, fontWeight = FontWeight.Bold, color = Color.White)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.LightGray)
            }
        }
    }
}
