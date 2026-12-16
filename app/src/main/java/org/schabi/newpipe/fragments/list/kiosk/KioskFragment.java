/*
 * SPDX-FileCopyrightText: 2017-2024 NewPipe contributors <https://newpipe.net>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.fragments.list.kiosk;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.core.content.ContextCompat;

import com.evernote.android.state.State;

import org.schabi.newpipe.R;
import org.schabi.newpipe.error.ErrorInfo;
import org.schabi.newpipe.error.UserAction;
import org.schabi.newpipe.extractor.ListExtractor;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.kiosk.KioskInfo;
import org.schabi.newpipe.extractor.kiosk.KioskList;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.localization.ContentCountry;
import org.schabi.newpipe.extractor.services.media_ccc.extractors.MediaCCCLiveStreamKiosk;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.fragments.list.BaseListInfoFragment;
import org.schabi.newpipe.util.ExtractorHelper;
import org.schabi.newpipe.util.KioskTranslator;
import org.schabi.newpipe.util.Localization;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.reactivex.rxjava3.core.Single;

public class KioskFragment extends BaseListInfoFragment<StreamInfoItem, KioskInfo> {
    @State
    String kioskId = "";
    String kioskTranslatedName;
    @State
    ContentCountry contentCountry;

    private HorizontalScrollView kioskCategoriesScroll;
    private LinearLayout kioskCategoryContainer;

    /*//////////////////////////////////////////////////////////////////////////
    // Views
    //////////////////////////////////////////////////////////////////////////*/

    public static KioskFragment getInstance(final int serviceId) throws ExtractionException {
        return getInstance(serviceId, NewPipe.getService(serviceId)
                .getKioskList().getDefaultKioskId());
    }

    public static KioskFragment getInstance(final int serviceId, final String kioskId)
            throws ExtractionException {
        final KioskFragment instance = new KioskFragment();
        final StreamingService service = NewPipe.getService(serviceId);
        final ListLinkHandlerFactory kioskLinkHandlerFactory = service.getKioskList()
                .getListLinkHandlerFactoryByType(kioskId);
        instance.setInitialData(serviceId,
                kioskLinkHandlerFactory.fromId(kioskId).getUrl(), kioskId);
        instance.kioskId = kioskId;
        return instance;
    }

    public KioskFragment() {
        super(UserAction.REQUESTED_KIOSK);
    }

    /*//////////////////////////////////////////////////////////////////////////
    // LifeCycle
    //////////////////////////////////////////////////////////////////////////*/

    @Override
    public void onCreate(final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        kioskTranslatedName = KioskTranslator.getTranslatedKioskName(kioskId, activity);
        name = kioskTranslatedName;
        contentCountry = Localization.getPreferredContentCountry(requireContext());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!Localization.getPreferredContentCountry(requireContext()).equals(contentCountry)) {
            reloadContent();
        }
        refreshKioskCategories();
        if (useAsFrontPage && activity != null) {
            try {
                setTitle(kioskTranslatedName);
            } catch (final Exception e) {
                showSnackBarError(new ErrorInfo(e, UserAction.UI_ERROR, "Setting kiosk title"));
            }
        }
    }

    @Override
    public View onCreateView(@NonNull final LayoutInflater inflater,
                             @Nullable final ViewGroup container,
                             @Nullable final Bundle savedInstanceState) {
        final View rootView = inflater.inflate(R.layout.fragment_kiosk, container, false);
        kioskCategoriesScroll = rootView.findViewById(R.id.kiosk_categories_scroll);
        kioskCategoryContainer = rootView.findViewById(R.id.kiosk_category_container);
        refreshKioskCategories();
        return rootView;
    }

    /**
     * Build the category strip from the active service's real kiosk list. Selecting a chip
     * switches the extractor URL and reloads the same list, rather than running a fake search.
     */
    protected void refreshKioskCategories() {
        if (kioskCategoryContainer == null || kioskCategoriesScroll == null
                || !isAdded() || serviceId < 0) {
            return;
        }

        try {
            final KioskList kioskList = NewPipe.getService(serviceId).getKioskList();
            final List<String> kioskIds = new ArrayList<>(kioskList.getAvailableKiosks());
            if (kioskIds.size() < 2) {
                kioskCategoriesScroll.setVisibility(View.GONE);
                return;
            }

            final String defaultKioskId = kioskList.getDefaultKioskId();
            Collections.sort(kioskIds, (first, second) -> {
                if (first.equals(defaultKioskId)) {
                    return second.equals(defaultKioskId) ? 0 : -1;
                }
                if (second.equals(defaultKioskId)) {
                    return 1;
                }
                return KioskTranslator.getTranslatedKioskName(first, requireContext())
                        .compareToIgnoreCase(
                                KioskTranslator.getTranslatedKioskName(second, requireContext()));
            });

            kioskCategoryContainer.removeAllViews();
            kioskCategoriesScroll.setVisibility(View.VISIBLE);
            for (final String id : kioskIds) {
                final boolean selected = id.equals(kioskId);
                final TextView chip = new TextView(requireContext());
                chip.setText(KioskTranslator.getTranslatedKioskName(id, requireContext()));
                chip.setTextSize(14);
                chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                chip.setSingleLine(true);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(16), 0, dp(16), 0);
                chip.setMinHeight(dp(36));
                chip.setTextColor(ContextCompat.getColor(requireContext(),
                        selected ? R.color.zuno_background : R.color.zuno_text));
                chip.setBackground(createCategoryBackground(selected));

                final LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
                chipParams.setMarginEnd(dp(8));
                kioskCategoryContainer.addView(chip, chipParams);
                chip.setOnClickListener(view -> selectKioskCategory(id));
            }
        } catch (final Exception e) {
            kioskCategoriesScroll.setVisibility(View.GONE);
            showSnackBarError(new ErrorInfo(e, UserAction.UI_ERROR,
                    "Loading home categories"));
        }
    }

    private void selectKioskCategory(final String selectedKioskId) {
        if (selectedKioskId.equals(kioskId)) {
            return;
        }

        try {
            final KioskList kioskList = NewPipe.getService(serviceId).getKioskList();
            final ListLinkHandlerFactory linkHandlerFactory =
                    kioskList.getListLinkHandlerFactoryByType(selectedKioskId);
            final String selectedUrl = linkHandlerFactory.fromId(selectedKioskId).getUrl();

            kioskId = selectedKioskId;
            url = selectedUrl;
            kioskTranslatedName = KioskTranslator.getTranslatedKioskName(kioskId,
                    requireContext());
            name = kioskTranslatedName;
            contentCountry = Localization.getPreferredContentCountry(requireContext());
            currentInfo = null;
            currentNextPage = null;

            refreshKioskCategories();
            startLoading(true);
        } catch (final Exception e) {
            showSnackBarError(new ErrorInfo(e, UserAction.UI_ERROR,
                    "Switching home category"));
        }
    }

    private GradientDrawable createCategoryBackground(final boolean selected) {
        final GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(dp(18));
        background.setColor(ContextCompat.getColor(requireContext(),
                selected ? R.color.zuno_red : R.color.zuno_panel));
        if (!selected) {
            background.setStroke(dp(1), ContextCompat.getColor(requireContext(),
                    R.color.zuno_border));
        }
        return background;
    }

    private int dp(final int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        kioskCategoriesScroll = null;
        kioskCategoryContainer = null;
        super.onDestroyView();
    }

    /*//////////////////////////////////////////////////////////////////////////
    // Menu
    //////////////////////////////////////////////////////////////////////////*/

    @Override
    public void onCreateOptionsMenu(@NonNull final Menu menu,
                                    @NonNull final MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        final ActionBar supportActionBar = activity.getSupportActionBar();
        if (supportActionBar != null && useAsFrontPage) {
            supportActionBar.setDisplayHomeAsUpEnabled(false);
        }
    }

    /*//////////////////////////////////////////////////////////////////////////
    // Load and handle
    //////////////////////////////////////////////////////////////////////////*/

    @Override
    public Single<KioskInfo> loadResult(final boolean forceReload) {
        contentCountry = Localization.getPreferredContentCountry(requireContext());
        return ExtractorHelper.getKioskInfo(serviceId, url, forceReload);
    }

    @Override
    public Single<ListExtractor.InfoItemsPage<StreamInfoItem>> loadMoreItemsLogic() {
        return ExtractorHelper.getMoreKioskItems(serviceId, url, currentNextPage);
    }

    /*//////////////////////////////////////////////////////////////////////////
    // Contract
    //////////////////////////////////////////////////////////////////////////*/

    @Override
    public void handleResult(@NonNull final KioskInfo result) {
        super.handleResult(result);

        name = kioskTranslatedName;
        setTitle(kioskTranslatedName);
    }

    @Override
    public void showEmptyState() {
        super.showEmptyState();
        if (MediaCCCLiveStreamKiosk.KIOSK_ID.equals(currentInfo.getId())
                && ServiceList.MediaCCC.getServiceId() == currentInfo.getServiceId()) {
            setEmptyStateMessage(R.string.no_live_streams);
        }
    }
}