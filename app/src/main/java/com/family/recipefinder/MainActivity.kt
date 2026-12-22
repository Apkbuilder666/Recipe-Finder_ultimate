package com.family.recipefinder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.family.recipefinder.ui.navigation.RecipeFinderNavigation
import com.family.recipefinder.ui.theme.RecipeFinderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            RecipeFinderTheme { RecipeFinderNavigation(application as RecipeFinderApp) }
        }
    }
}
