package org.schabi.newpipe.player.playqueue;

import androidx.annotation.NonNull;

import java.util.List;

/** A complete playback queue backed only by files already downloaded on this device. */
public final class LocalFilesPlayQueue extends PlayQueue {
    public LocalFilesPlayQueue(@NonNull final List<PlayQueueItem> items, final int index) {
        super(index, items);
        if (items.isEmpty()) {
            throw new IllegalArgumentException("Offline queue must not be empty");
        }
    }

    @Override
    public boolean isComplete() {
        return true;
    }

    @Override
    public void fetch() {
        // All entries are local and already known.
    }
}
