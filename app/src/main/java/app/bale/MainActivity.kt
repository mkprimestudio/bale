package app.bale

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.bale.ui.BaleApp
import app.bale.ui.FamilyTheme

/** Bale's accent: a deep moss green, one of the family's accents. */
val BaleAccent = androidx.compose.ui.graphics.Color(0xFF4B6B3C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            FamilyTheme(accent = BaleAccent) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    BaleApp(accent = BaleAccent)
                }
            }
        }
    }
}
