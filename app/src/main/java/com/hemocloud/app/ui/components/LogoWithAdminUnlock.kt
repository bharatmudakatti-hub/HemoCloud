package com.hemocloud.app.ui.components


import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


@Composable
fun LogoWithAdminUnlock(onAdminUnlocked: () -> Unit) {
    var tapCount by remember { mutableStateOf(0) }
    val coroutineScope = rememberCoroutineScope()
    var timerJob by remember { mutableStateOf<Job?>(null) }


    Image(
        painter = painterResource(id = com.hemocloud.app.R.drawable.ic_launcher_foreground),
        contentDescription = "App logo",
        modifier = Modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        tapCount += 1
                        timerJob?.cancel()
                        timerJob = coroutineScope.launch {
                            delay(2500)
                            if (tapCount >= 4) {
                                onAdminUnlocked()
                            }
                            tapCount = 0
                        }
                    },
                    onDoubleTap = {
                        onAdminUnlocked()
                    }
                )
            }
    )
}