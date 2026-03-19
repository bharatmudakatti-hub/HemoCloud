package com.hemocloud.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.hemocloud.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: (String, String) -> Unit
) {
    val scale = remember { Animatable(0.6f) }
    val alpha = remember { Animatable(0f) }

    val bg = Brush.verticalGradient(
        listOf(
            Color(0xFF0B4F6C),
            Color(0xFF2C1A4D)
        )
    )

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = tween(900)
        )

        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(900)
        )

        delay(1200)

        val user = FirebaseAuth.getInstance().currentUser
        if (user != null) {
            try {
                val db = FirebaseFirestore.getInstance()
                val adminDoc = db.collection("admins").document(user.uid).get().await()
                val role = if (adminDoc.exists()) {
                    "admin"
                } else {
                    val doc = db.collection("users").document(user.uid).get().await()
                    doc.getString("role") ?: "donor"
                }
                onNavigateToHome(role, user.email ?: "")
            } catch (e: Exception) {
                onNavigateToLogin()
            }
        } else {
            onNavigateToLogin()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.hemocloud_logo),
            contentDescription = "HemoCloud Logo",
            modifier = Modifier
                .size(220.dp)
                .scale(scale.value)
                .alpha(alpha.value)
                .clip(CircleShape)
        )
    }
}
