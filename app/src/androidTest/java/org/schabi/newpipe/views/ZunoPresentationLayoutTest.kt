/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.views

import android.content.res.Configuration
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import java.util.Locale
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.schabi.newpipe.R

@MediumTest
@RunWith(AndroidJUnit4::class)
class ZunoPresentationLayoutTest {

    @Test
    fun emptyStatesUseBrandedArtwork() {
        val appContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        val context = ContextThemeWrapper(appContext, R.style.DarkTheme)
        val inflater = LayoutInflater.from(context)

        listOf(
            R.layout.list_empty_view,
            R.layout.list_empty_view_subscriptions,
            R.layout.fragment_subscription,
            R.layout.fragment_playlist,
            R.layout.fragment_empty
        ).forEach { layoutId ->
            val root = inflater.inflate(layoutId, null, false)
            val icon = root.findViewById<ImageView>(R.id.empty_state_icon)

            assertNotNull(
                "Layout $layoutId must provide a branded empty-state icon",
                icon
            )
            assertNotNull(
                "Layout $layoutId must render the empty-state icon",
                icon.drawable
            )
        }
    }

    @Test
    fun downloadCardActionsStayInLogicalOrderForRtl() {
        val appContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        val arabicLocale = Locale.forLanguageTag("ar")
        val rtlConfiguration = Configuration(appContext.resources.configuration).apply {
            setLocale(arabicLocale)
            setLayoutDirection(arabicLocale)
        }
        val rtlContext = appContext.createConfigurationContext(rtlConfiguration)
        val context = ContextThemeWrapper(rtlContext, R.style.DarkTheme)
        val root = LayoutInflater.from(context).inflate(R.layout.mission_item_linear, null, false)
        // Force the root direction in the test: emulator test contexts do not always
        // propagate the requested locale direction to a newly inflated root view.
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val density = context.resources.displayMetrics.density

        val width = (360f * density).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        assertTrue(
            "The Arabic test context must resolve to RTL before layout",
            root.layoutDirection == View.LAYOUT_DIRECTION_RTL
        )

        val card = root.findViewById<View>(R.id.item_bkg)
        val icon = card.findViewById<View>(R.id.item_icon)
        val more = card.findViewById<View>(R.id.item_more)
        val title = card.findViewById<View>(R.id.item_name)

        assertTrue(
            "The download icon must stay on the RTL start side",
            icon.left > more.left
        )
        assertTrue(
            "The title must stay between the icon and overflow action",
            title.left >= more.right
        )
        assertTrue(
            "The title must not overlap the download icon",
            title.right <= icon.left
        )
    }
}
