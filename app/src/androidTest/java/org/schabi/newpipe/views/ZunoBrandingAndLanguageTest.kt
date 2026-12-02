/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.views

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.schabi.newpipe.R

@SmallTest
@RunWith(AndroidJUnit4::class)
class ZunoBrandingAndLanguageTest {

    @Test
    fun launcherIconUsesZunoTubeTurquoiseWaveArtwork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val icon = requireNotNull(context.getDrawable(R.mipmap.ic_launcher))
        val bitmap = Bitmap.createBitmap(108, 108, Bitmap.Config.ARGB_8888)

        icon.setBounds(0, 0, bitmap.width, bitmap.height)
        icon.draw(Canvas(bitmap))

        var turquoisePixels = 0
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                if (Color.red(pixel) > 90 && Color.green(pixel) > 170 &&
                    Color.blue(pixel) > 170
                ) {
                    turquoisePixels++
                }
            }
        }

        assertTrue(
            "The legacy launcher icon must render the ZunoTube turquoise mark",
            turquoisePixels > 80
        )
        bitmap.recycle()
    }

    @Test
    fun androidTvBannerUsesTheZunoTubeAsset() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(context.getDrawable(R.mipmap.zunotube_tv_banner))
    }

    @Test
    fun appLanguageOptionsKeepSystemDefaultAndMatchingNamesAndCodes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val names = context.resources.getStringArray(R.array.app_language_name)
        val codes = context.resources.getStringArray(R.array.app_language_code)

        assertEquals("Language names and codes must remain aligned", codes.size, names.size)
        assertEquals(context.getString(R.string.systems_language), names.first())
        assertEquals(context.getString(R.string.default_localization_key), codes.first())

        val selectableCodes = codes.toSet()
        listOf(
            "az", "tr", "af", "as", "bar", "bm", "cnr", "cy", "en-GB",
            "ht", "kk", "lmo", "my", "nap", "si", "sw", "ug"
        ).forEach { code ->
            assertTrue("Missing app language option: $code", code in selectableCodes)
        }
        assertEquals("App language codes must not contain duplicates",
            codes.size, selectableCodes.size)
    }
}
