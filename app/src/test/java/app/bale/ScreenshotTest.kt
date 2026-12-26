package app.bale

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import app.bale.ui.BaleScreen
import app.bale.ui.BaleState
import app.bale.ui.FamilyTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    @Test
    fun unzipScreenRenders() {
        val zip = ZipKit.create(
            listOf("notes.txt", "photos/harbour.jpg", "photos/dock.jpg", "budget.csv", "readme.md"),
            listOf(ByteArray(320), ByteArray(184320), ByteArray(210944), ByteArray(2048), ByteArray(640)),
            6
        )
        val state = BaleState(unzipMode = true, archiveLabel = "trip-2026.zip", entries = ZipKit.list(zip))
        render("/tmp/bale.png", state)
    }

    @Test
    fun zipScreenRenders() {
        val state = BaleState(
            picked = listOf("harbour.jpg" to 184320L, "dock.jpg" to 210944L, "notes.txt" to 320L),
            archiveName = "trip-2026.zip"
        )
        render("/tmp/bale-zip.png", state)
    }

    private fun render(path: String, state: BaleState) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setTheme(android.R.style.Theme_Material_Light_NoActionBar)
        activity.actionBar?.hide()
        activity.setContent {
            FamilyTheme(accent = BaleAccent) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    BaleScreen(state = state, accent = BaleAccent, onMode = {}, onPickFiles = {},
                        onPickArchive = {}, onName = {}, onCreate = {}, onExtract = {})
                }
            }
        }
        ShadowLooper.idleMainLooper()
        val root: View = activity.window.decorView
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2300, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, 1080, 2300)
        val bitmap = Bitmap.createBitmap(1080, 2300, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        FileOutputStream(path).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertEquals(1080, bitmap.width)
    }
}
