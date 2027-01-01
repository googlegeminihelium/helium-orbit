package com.googlegeminihelium.orbit

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import com.googlegeminihelium.orbit.ui.GameScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = getSharedPreferences("helium_orbit_prefs", Context.MODE_PRIVATE)
        val bestScore = prefs.getInt("best_score", 0)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                GameScreen(
                    initialBestScore = bestScore,
                    onBestScoreChanged = { newBest ->
                        prefs.edit().putInt("best_score", newBest).apply()
                    }
                )
            }
        }
    }
}
