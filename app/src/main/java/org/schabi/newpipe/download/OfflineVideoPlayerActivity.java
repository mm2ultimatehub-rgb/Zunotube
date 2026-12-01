package org.schabi.newpipe.download;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.exoplayer2.ExoPlayer;
import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.ui.PlayerView;

import org.schabi.newpipe.R;

/** Plays videos saved in ZunoTube's private offline library without network extraction. */
public final class OfflineVideoPlayerActivity extends AppCompatActivity {
    private static final String EXTRA_URI = "offline_video_uri";
    private static final String EXTRA_TITLE = "offline_video_title";
    private static final String EXTRA_MIME = "offline_video_mime";
    private static final String STATE_POSITION = "offline_video_position";
    private static final String STATE_PLAY_WHEN_READY = "offline_video_play_when_ready";

    private ExoPlayer player;
    private PlayerView playerView;

    public static Intent createIntent(final Context context, final Uri uri,
                                      final String title, final String mimeType) {
        return new Intent(context, OfflineVideoPlayerActivity.class)
                .putExtra(EXTRA_URI, uri.toString())
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_MIME, mimeType);
    }

    @Override
    protected void onCreate(@Nullable final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_offline_video_player);

        final Toolbar toolbar = findViewById(R.id.offline_player_toolbar);
        toolbar.setTitle(getIntent().getStringExtra(EXTRA_TITLE));
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationContentDescription(R.string.close);
        toolbar.setNavigationOnClickListener(view -> finish());

        playerView = findViewById(R.id.offline_video_player);
        final String uriText = getIntent().getStringExtra(EXTRA_URI);
        if (uriText == null) {
            finish();
            return;
        }

        final Uri uri = Uri.parse(uriText);
        final String mimeType = getIntent().getStringExtra(EXTRA_MIME);
        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);

        final MediaItem.Builder itemBuilder = new MediaItem.Builder().setUri(uri);
        if (mimeType != null && !mimeType.isBlank()) {
            itemBuilder.setMimeType(mimeType);
        }

        final long startPosition = savedInstanceState == null
                ? 0L : savedInstanceState.getLong(STATE_POSITION, 0L);
        final boolean playWhenReady = savedInstanceState == null
                || savedInstanceState.getBoolean(STATE_PLAY_WHEN_READY, true);
        player.setMediaItem(itemBuilder.build(), startPosition);
        player.prepare();
        player.setPlayWhenReady(playWhenReady);
    }

    @Override
    protected void onSaveInstanceState(@NonNull final Bundle outState) {
        if (player != null) {
            outState.putLong(STATE_POSITION, player.getCurrentPosition());
            outState.putBoolean(STATE_PLAY_WHEN_READY, player.getPlayWhenReady());
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (playerView != null) {
            playerView.setPlayer(null);
        }
        if (player != null) {
            player.release();
            player = null;
        }
        super.onDestroy();
    }
}
