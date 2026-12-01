package org.schabi.newpipe.player.mediaitem;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.schabi.newpipe.extractor.stream.StreamType;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Metadata for a local file that is already stored on this device. */
public final class LocalMediaItemTag implements MediaItemTag {
    private final String title;
    private final String streamUrl;
    private final String mimeType;
    private final StreamType streamType;
    @Nullable
    private final String thumbnailUrl;
    @Nullable
    private final Object extra;

    public LocalMediaItemTag(@NonNull final String title,
                             @NonNull final String streamUrl,
                             @NonNull final String mimeType,
                             @NonNull final StreamType streamType) {
        this(title, streamUrl, mimeType, streamType, null, null);
    }

    public LocalMediaItemTag(@NonNull final String title,
                             @NonNull final String streamUrl,
                             @NonNull final String mimeType,
                             @NonNull final StreamType streamType,
                             @Nullable final String thumbnailUrl) {
        this(title, streamUrl, mimeType, streamType, thumbnailUrl, null);
    }

    private LocalMediaItemTag(@NonNull final String title,
                              @NonNull final String streamUrl,
                              @NonNull final String mimeType,
                              @NonNull final StreamType streamType,
                              @Nullable final String thumbnailUrl,
                              @Nullable final Object extra) {
        this.title = title;
        this.streamUrl = streamUrl;
        this.mimeType = mimeType;
        this.streamType = streamType;
        this.thumbnailUrl = thumbnailUrl;
        this.extra = extra;
    }

    @Override
    public List<Exception> getErrors() {
        return Collections.emptyList();
    }

    @Override
    public int getServiceId() {
        return -1;
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public String getUploaderName() {
        return "ZunoTube Offline";
    }

    @Override
    public long getDurationSeconds() {
        return -1;
    }

    @Override
    public String getStreamUrl() {
        return streamUrl;
    }

    @Override
    @Nullable
    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    @Override
    public String getUploaderUrl() {
        return "";
    }

    @Override
    public StreamType getStreamType() {
        return streamType;
    }

    public String getMimeType() {
        return mimeType;
    }

    @Override
    public <T> Optional<T> getMaybeExtras(@NonNull final Class<T> type) {
        return type.isInstance(extra) ? Optional.of(type.cast(extra)) : Optional.empty();
    }

    @Override
    public <T> MediaItemTag withExtras(@NonNull final T value) {
        return new LocalMediaItemTag(title, streamUrl, mimeType, streamType,
                thumbnailUrl, value);
    }
}
