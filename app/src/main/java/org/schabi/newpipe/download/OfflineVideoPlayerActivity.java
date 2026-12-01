package org.schabi.newpipe.download;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.exoplayer2.ui.PlayerView;

import org.schabi.newpipe.R;
import org.schabi.newpipe.player.Player;
import org.schabi.newpipe.player.PlayerService;
import org.schabi.newpipe.player.playqueue.PlayQueue;
import org.schabi.newpipe.player.playqueue.PlayQueueItem;
import org.schabi.newpipe.player.playqueue.SinglePlayQueue;
import org.schabi.newpipe.util.NavigationHelper;

/**
 * Plays a downloaded video in the foreground while keeping its audio in the media service when
 * the activity is backgrounded. The service owns the ExoPlayer instance, so playback position
 * and media notification controls remain continuous across activity lifecycle changes.
 */
public final class OfflineVideoPlayerActivity extends AppCompatActivity {
    private static final String EXTRA_URI = "offline_video_uri";
    private static final String EXTRA_TITLE = "offline_video_title";
    private static final String EXTRA_MIME = "offline_video_mime";
    private static final String EXTRA_THUMBNAIL = "offline_video_thumbnail";
    private static final String EXTRA_QUEUE = "offline_video_queue";
    private static final int MAX_ATTACH_ATTEMPTS = 150;
    private static final long ATTACH_RETRY_DELAY_MS = 100L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable attachPlayerRunnable = this::attachPlayer;

    @Nullable
    private PlayerService playerService;
    @Nullable
    private PlayerView playerView;
    private boolean serviceBound;
    private int attachAttempts;
    @Nullable
    private String videoUri;
    @NonNull
    private String videoTitle = "";

    private final ServiceConnection playerServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(@NonNull final ComponentName name,
                                       @NonNull final IBinder binder) {
            final PlayerService.LocalBinder localBinder = (PlayerService.LocalBinder) binder;
            playerService = localBinder.getService();
            attachAttempts = 0;
            attachPlayer();
        }

        @Override
        public void onServiceDisconnected(@NonNull final ComponentName name) {
            if (playerView != null) {
                playerView.setPlayer(null);
            }
            playerService = null;
        }
    };

    public static Intent createIntent(final Context context, final Uri uri,
                                      final String title, final String mimeType,
                                      @Nullable final String thumbnailUrl) {
        return new Intent(context, OfflineVideoPlayerActivity.class)
                .putExtra(EXTRA_URI, uri.toString())
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_MIME, mimeType)
                .putExtra(EXTRA_THUMBNAIL, thumbnailUrl);
    }

    public static Intent createIntent(final Context context, final Uri uri,
                                      final String title, final String mimeType,
                                      @Nullable final String thumbnailUrl,
                                      @NonNull final PlayQueue queue) {
        return createIntent(context, uri, title, mimeType, thumbnailUrl)
                .putExtra(EXTRA_QUEUE, queue);
    }

    @Override
    protected void onCreate(@Nullable final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_offline_video_player);

        final Toolbar toolbar = findViewById(R.id.offline_player_toolbar);
        final String suppliedTitle = getIntent().getStringExtra(EXTRA_TITLE);
        videoTitle = suppliedTitle == null || suppliedTitle.isBlank()
                ? getString(R.string.offline_player_title) : suppliedTitle;
        toolbar.setTitle(videoTitle);
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationContentDescription(R.string.close);
        toolbar.setNavigationOnClickListener(view -> finish());

        playerView = findViewById(R.id.offline_video_player);
        videoUri = getIntent().getStringExtra(EXTRA_URI);
        if (videoUri == null || videoUri.isBlank()) {
            finish();
            return;
        }

        // Start the normal foreground media service with this local file. Its audio-only mode
        // keeps playback alive when the activity is no longer visible.
        if (savedInstanceState == null) {
            final String mimeType = getIntent().getStringExtra(EXTRA_MIME);
            final String thumbnailUrl = getIntent().getStringExtra(EXTRA_THUMBNAIL);
            final PlayQueueItem localItem = PlayQueueItem.createLocalFile(
                    videoTitle,
                    videoUri,
                    mimeType == null || mimeType.isBlank() ? "video/*" : mimeType,
                    false,
                    thumbnailUrl);
            final Object queueExtra = getIntent().getSerializableExtra(EXTRA_QUEUE);
            PlayQueue queue = queueExtra instanceof PlayQueue ? (PlayQueue) queueExtra : null;
            if (queue == null || queue.getItem() == null
                    || !videoUri.equals(queue.getItem().getUrl())) {
                queue = new SinglePlayQueue(localItem);
            }
            NavigationHelper.playOnBackgroundPlayer(this, queue, false);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        final Intent serviceIntent = new Intent(this, PlayerService.class)
                .setAction(PlayerService.BIND_PLAYER_HOLDER_ACTION);
        serviceBound = bindService(serviceIntent, playerServiceConnection,
                Context.BIND_AUTO_CREATE);
        if (!serviceBound) {
            showPlayerError();
        }
    }

    private void attachPlayer() {
        if (playerService == null || playerView == null || videoUri == null) {
            return;
        }

        final Player player = playerService.getPlayer();
        if (player == null || player.exoPlayerIsNull() || player.getPlayQueue() == null) {
            retryAttach();
            return;
        }

        final PlayQueueItem currentItem = player.getPlayQueue().getItem();
        if (currentItem == null || !currentItem.isLocalFile()
                || !videoUri.equals(currentItem.getUrl())) {
            retryAttach();
            return;
        }

        mainHandler.removeCallbacks(attachPlayerRunnable);
        attachAttempts = 0;

        // The service starts in audio-only mode. Re-enable video rendering only while this
        // activity is visible, without creating a second ExoPlayer or interrupting the audio.
        player.useVideoAndSubtitles(true);
        playerView.setPlayer(player.getExoPlayer());
    }

    private void retryAttach() {
        if (attachAttempts >= MAX_ATTACH_ATTEMPTS) {
            mainHandler.removeCallbacks(attachPlayerRunnable);
            showPlayerError();
            return;
        }

        attachAttempts++;
        mainHandler.removeCallbacks(attachPlayerRunnable);
        mainHandler.postDelayed(attachPlayerRunnable, ATTACH_RETRY_DELAY_MS);
    }

    private void showPlayerError() {
        if (!isFinishing()) {
            Toast.makeText(this, R.string.player_stream_failure, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onStop() {
        mainHandler.removeCallbacks(attachPlayerRunnable);

        // Detach the screen surface first. The same service player continues as an audio
        // foreground player and remains controllable from the notification/lock screen.
        if (playerView != null) {
            playerView.setPlayer(null);
        }
        if (playerService != null) {
            final Player player = playerService.getPlayer();
            if (player != null && !player.exoPlayerIsNull()
                    && player.getPlayQueue() != null) {
                final PlayQueueItem currentItem = player.getPlayQueue().getItem();
                if (currentItem != null && currentItem.isLocalFile()
                        && videoUri != null && videoUri.equals(currentItem.getUrl())) {
                    player.useVideoAndSubtitles(false);
                }
            }
        }

        if (serviceBound) {
            unbindService(playerServiceConnection);
            serviceBound = false;
        }
        playerService = null;
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (playerView != null) {
            playerView.setPlayer(null);
        }
        super.onDestroy();
    }
}
