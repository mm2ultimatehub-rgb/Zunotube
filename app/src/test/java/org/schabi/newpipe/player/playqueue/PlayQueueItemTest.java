package org.schabi.newpipe.player.playqueue;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PlayQueueItemTest {

    public static final String URL = "MY_URL";

    @Test
    public void equalsMustNotBeOverloaded() {
        final PlayQueueItem a = PlayQueueTest.makeItemWithUrl(URL);
        final PlayQueueItem b = PlayQueueTest.makeItemWithUrl(URL);
        assertEquals(a, a);
        assertNotEquals(a, b); // they should compare different even if they have the same data
    }

    @Test
    public void streamInfoRefreshCanOnlyBeRequestedOnce() {
        final PlayQueueItem item = PlayQueueTest.makeItemWithUrl(URL);

        assertTrue(item.requestStreamInfoRefresh());
        assertTrue(item.consumeStreamInfoRefreshRequest());
        assertFalse(item.consumeStreamInfoRefreshRequest());
        assertFalse(item.requestStreamInfoRefresh());
    }

    @Test
    public void localFilesCannotRequestStreamInfoRefresh() {
        final PlayQueueItem item = PlayQueueItem.createLocalFile(
                "Offline video", "file:///video.mp4", "video/mp4", false);

        assertFalse(item.requestStreamInfoRefresh());
    }
}
