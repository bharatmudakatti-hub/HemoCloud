package com.hemocloud.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.hemocloud.app.ui.NavGraph
import com.hemocloud.app.ui.theme.HemoCloudTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            HemoCloudTheme {
                val navController = rememberNavController()
                NavGraph(navController = navController)
            }
        }
    }
}
