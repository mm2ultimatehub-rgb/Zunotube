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
class ZunoResponsiveLayoutTest {

    @Test
    fun feedEmptyStateIsCenteredAndUsesAvailableWidth() {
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

        assertTrue("Feed empty state must use the available width", emptyState.width == root.width)
        assertTrue(
            "Feed empty state must be vertically centered",
            abs(emptyStateCenter - screenCenter) <= 2f
        )
    }

    @Test
    fun searchMetadataDividerRemainsVisibleAtAllDensities() {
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
            "Search metadata divider must be at least one density-independent pixel",
            divider.height >= oneDpInPixels
        )
    }
}
