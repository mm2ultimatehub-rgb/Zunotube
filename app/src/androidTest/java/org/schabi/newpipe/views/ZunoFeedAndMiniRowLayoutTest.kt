/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.views

import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.schabi.newpipe.R

@MediumTest
@RunWith(AndroidJUnit4::class)
class ZunoFeedAndMiniRowLayoutTest {

    @Test
    fun feedEmptyStateIsCenteredAndUsesFullWidth() {
        val appContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        val context = ContextThemeWrapper(appContext, R.style.DarkTheme)
        val root = LayoutInflater.from(context).inflate(R.layout.fragment_feed, null, false)
        val emptyState = root.findViewById<View>(R.id.empty_state_view)
        val density = context.resources.displayMetrics.density
        val width = (360f * density).toInt()
        val height = (640f * density).toInt()

        emptyState.visibility = View.VISIBLE
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        val emptyStateCenter = emptyState.top + emptyState.height / 2f
        val screenCenter = root.height / 2f

        assertTrue(
            "The feed empty state must fill the available width",
            emptyState.width == root.width
        )
        assertTrue(
            "The feed empty state must be vertically centered",
            abs(emptyStateCenter - screenCenter) <= 2f
        )
    }

    @Test
    fun searchMetadataDividerIsAtLeastOneDensityIndependentPixel() {
        val appContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        val context = ContextThemeWrapper(appContext, R.style.DarkTheme)
        val root = LayoutInflater.from(context).inflate(R.layout.fragment_search, null, false)
        val density = context.resources.displayMetrics.density
        val width = (360f * density).toInt()
        val height = (640f * density).toInt()

        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        val divider = root.findViewById<View>(R.id.search_meta_info_separator)
        val oneDpInPixels = (density + 0.5f).toInt()

        assertTrue(
            "Search metadata divider must remain visible on high-density screens",
            divider.height >= oneDpInPixels
        )
    }

    @Test
    fun miniStreamRowsKeepTextAndDurationInsideThumbnailBoundsInLtrAndRtl() {
        val appContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        val context = ContextThemeWrapper(appContext, R.style.DarkTheme)
        val inflater = LayoutInflater.from(context)
        val density = context.resources.displayMetrics.density
        val width = (360f * density).toInt()

        listOf(View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL).forEach { direction ->
            val root = inflater.inflate(R.layout.list_stream_mini_item, null, false)
            root.layoutDirection = direction
            root.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            root.layout(0, 0, root.measuredWidth, root.measuredHeight)

            val thumbnail = root.findViewById<View>(R.id.itemThumbnailView)
            val duration = root.findViewById<View>(R.id.itemDurationView)
            val title = root.findViewById<View>(R.id.itemVideoTitleView)
            val uploader = root.findViewById<View>(R.id.itemUploaderView)
            val details = root.findViewById<View>(R.id.itemAdditionalDetails)

            assertTrue("Mini stream thumbnail must be measured", thumbnail.width > 0)
            assertTrue("Duration must stay inside its thumbnail", duration.left >= thumbnail.left)
            assertTrue("Duration must stay inside its thumbnail", duration.right <= thumbnail.right)

            if (direction == View.LAYOUT_DIRECTION_RTL) {
                assertTrue(
                    "RTL title must not overlap the thumbnail",
                    title.right <= thumbnail.left
                )
                assertTrue(
                    "RTL uploader must not overlap the thumbnail",
                    uploader.right <= thumbnail.left
                )
                assertTrue(
                    "RTL details must not overlap the thumbnail",
                    details.right <= thumbnail.left
                )
            } else {
                assertTrue(
                    "LTR title must not overlap the thumbnail",
                    title.left >= thumbnail.right
                )
                assertTrue(
                    "LTR uploader must not overlap the thumbnail",
                    uploader.left >= thumbnail.right
                )
                assertTrue(
                    "LTR details must not overlap the thumbnail",
                    details.left >= thumbnail.right
                )
            }
        }
    }
}
