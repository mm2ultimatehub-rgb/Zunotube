/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.info_list.holder

import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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

    @Test
    fun gridThumbnailsStayInsideCardsOnCompactPhoneWidths() {
        val appContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        val context = ContextThemeWrapper(appContext, R.style.DarkTheme)
        val inflater = LayoutInflater.from(context)
        val density = context.resources.displayMetrics.density

        listOf(320, 360, 412).forEach { screenWidthDp ->
            // A two-column item loses 16dp to its horizontal card margins.
            val itemWidth = ((screenWidthDp / 2f) - 16f) * density
            val root = inflater.inflate(R.layout.list_stream_grid_item, null, false)
            root.measure(
                View.MeasureSpec.makeMeasureSpec(itemWidth.toInt(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            root.layout(0, 0, root.measuredWidth, root.measuredHeight)

            val thumbnail = root.findViewById<View>(R.id.itemThumbnailView)
            assertTrue(
                "Thumbnail must have a measured width at ${screenWidthDp}dp",
                thumbnail.width > 0
            )
            assertTrue(
                "Thumbnail must have a measured height at ${screenWidthDp}dp",
                thumbnail.height > 0
            )
            assertTrue(
                "Thumbnail must fit inside the card at ${screenWidthDp}dp",
                thumbnail.right <= root.width - root.paddingRight
            )
        }
    }

    @Test
    fun streamMetadataUsesTheMutedBrandColorInEveryCardLayout() {
        val appContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        val context = ContextThemeWrapper(appContext, R.style.DarkTheme)
        val inflater = LayoutInflater.from(context)
        val expectedColor = context.getColor(R.color.zuno_muted)

        listOf(
            R.layout.list_stream_item,
            R.layout.list_stream_card_item,
            R.layout.list_stream_grid_item
        ).forEach { layoutId ->
            val root = inflater.inflate(layoutId, null, false)
            val metadata = root.findViewById<TextView>(R.id.itemAdditionalDetails)
            assertNotNull("Layout $layoutId must provide stream metadata", metadata)
            assertEquals(
                "Layout $layoutId must use the muted brand color",
                expectedColor,
                metadata.currentTextColor
            )
        }
    }
}
