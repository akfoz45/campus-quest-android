package com.campusquest.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.campusquest.app.ui.navigation.CampusQuestApp
import com.campusquest.app.ui.theme.CampusQuestTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusQuestTheme {
                CampusQuestApp()
            }
        }
    }
}
