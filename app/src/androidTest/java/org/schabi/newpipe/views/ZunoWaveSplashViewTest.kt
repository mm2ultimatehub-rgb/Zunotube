/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.views

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@SmallTest
@RunWith(AndroidJUnit4::class)
class ZunoWaveSplashViewTest {

    @Test
    fun launchWaveCanRenderOnAnAndroidCanvas() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val splashView = ZunoWaveSplashView(context)
        val width = 360
        val height = 720
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        splashView.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        splashView.layout(0, 0, width, height)
        splashView.draw(Canvas(bitmap))

        assertTrue(
            "The launch overlay must draw its background",
            bitmap.getPixel(8, 8) != Color.TRANSPARENT
        )
        val density = context.resources.displayMetrics.density
        val logoCenterX = width / 2
        val logoCenterY = height * 37 / 100
        val logoRadius = (50f * density).toInt()
        var hasTurquoiseLogoPixel = false
        for (y in logoCenterY - logoRadius..logoCenterY + logoRadius) {
            for (x in logoCenterX - logoRadius..logoCenterX + logoRadius) {
                val pixel = bitmap.getPixel(x, y)
                if (Color.red(pixel) > 100 && Color.green(pixel) > 180 &&
                    Color.blue(pixel) > 180
                ) {
                    hasTurquoiseLogoPixel = true
                    break
                }
            }
            if (hasTurquoiseLogoPixel) {
                break
            }
        }
        assertTrue("The launch overlay must draw the turquoise brand mark", hasTurquoiseLogoPixel)

        bitmap.recycle()
    }
}
