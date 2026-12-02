/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.info_list.holder

import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.schabi.newpipe.R
import org.schabi.newpipe.views.AnimatedProgressBar

@MediumTest
@RunWith(AndroidJUnit4::class)
class StreamMiniInfoItemHolderLayoutTest {

    @Test
    fun streamItemLayoutsIncludeTheProgressViewUsedByTheirHolder() {
        val appContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        val context = ContextThemeWrapper(appContext, R.style.DarkTheme)
        val inflater = LayoutInflater.from(context)
        val layoutIds = listOf(
            R.layout.list_stream_mini_item,
            R.layout.list_stream_item,
            R.layout.list_stream_card_item,
            R.layout.list_stream_grid_item
        )

        layoutIds.forEach { layoutId ->
            val root = inflater.inflate(layoutId, null, false)
            assertNotNull(
                "Layout $layoutId must provide the progress view required by StreamMiniInfoItemHolder",
                root.findViewById<AnimatedProgressBar>(R.id.itemProgressView)
            )
        }
    }
}
