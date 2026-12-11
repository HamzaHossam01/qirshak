package com.qirshak.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** تصدير أيقونات التطبيق كصور كبيرة عشان صفحة الموقع. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w390dp-h844dp-mdpi")
class IconExportTest {

    private val size = 1024

    private fun export(resId: Int, fileName: String) {
        val context = RuntimeEnvironment.getApplication()
        val drawable = ContextCompat.getDrawable(context, resId) ?: return
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        val dir = File("/tmp/dash")
        dir.mkdirs()
        FileOutputStream(File(dir, fileName)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun exportIcons() {
        export(R.mipmap.ic_launcher_c1, "icon-coins-c1-1024.png")
        export(R.mipmap.ic_launcher_c2, "icon-wallet-c2-1024.png")
        export(R.drawable.ic_launcher_c1_foreground, "icon-coins-c1-foreground-1024.png")
        export(R.drawable.ic_launcher_c2_foreground, "icon-wallet-c2-foreground-1024.png")
    }
}
