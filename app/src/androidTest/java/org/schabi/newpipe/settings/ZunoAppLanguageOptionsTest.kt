/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.schabi.newpipe.R

@SmallTest
@RunWith(AndroidJUnit4::class)
class ZunoAppLanguageOptionsTest {

    @Test
    fun appLanguageNamesAndCodesStayAlignedWithSystemDefaultFirst() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val names = context.resources.getStringArray(R.array.app_language_name)
        val codes = context.resources.getStringArray(R.array.app_language_code)

        assertEquals("Language names and codes must have the same number of entries",
            codes.size, names.size)
        assertEquals(
            "The first option must follow the Android system language",
            context.getString(R.string.systems_language),
            names.first()
        )
        assertEquals(
            "The system language option must map to the reset/system locale value",
            context.getString(R.string.default_localization_key),
            codes.first()
        )

        val selectableCodes = codes.toSet()
        listOf(
            "az", "tr", "af", "as", "bar", "bm", "cnr", "cy", "en-GB",
            "ht", "kk", "lmo", "my", "nap", "si", "sw", "ug"
        ).forEach { code ->
            assertTrue("Expected app language option: $code", code in selectableCodes)
        }
        assertEquals("App language codes must not contain duplicates",
            codes.size, selectableCodes.size)
    }
}
