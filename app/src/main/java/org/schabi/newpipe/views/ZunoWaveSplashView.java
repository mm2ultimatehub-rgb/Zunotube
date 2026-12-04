/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.views;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.core.content.ContextCompat;

import org.schabi.newpipe.R;

/**
 * Lightweight animated ZunoTube launch overlay.
 *
 * The Android window splash remains a static, platform-managed logo. This view supplies the
 * animated waveform immediately after the main activity content is ready, without touching the
 * player, media session, or navigation lifecycle.
 */
public final class ZunoWaveSplashView extends View {
    private static final int BACKGROUND_COLOR = Color.rgb(11, 18, 20);
    private static final int ACCENT_COLOR = Color.rgb(163, 240, 240);
    private static final int SILVER_COLOR = Color.rgb(216, 245, 243);

    private static final WaveStyle SOFT_WAVE =
            new WaveStyle(0.65f, 0f, Color.argb(25, 163, 240, 240), 13f);
    private static final WaveStyle ACCENT_WAVE =
            new WaveStyle(1f, 0f, Color.argb(220, 163, 240, 240), 2.6f);
    private static final WaveStyle SILVER_WAVE =
            new WaveStyle(0.82f, 1.4f, Color.argb(150, 216, 245, 243), 1.5f);

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath = new Path();
    private final Drawable logo;
    private final float density;
    private final ValueAnimator waveAnimator;

    private float phase;

    public ZunoWaveSplashView(final Context context) {
        super(context);

        density = getResources().getDisplayMetrics().density;
        logo = ContextCompat.getDrawable(context, R.drawable.ic_zunotube_foreground);

        waveAnimator = ValueAnimator.ofFloat(0f, 1f);
        waveAnimator.setDuration(2200L);
        waveAnimator.setRepeatCount(ValueAnimator.INFINITE);
        waveAnimator.setInterpolator(new LinearInterpolator());
        waveAnimator.addUpdateListener(animation -> {
            phase = (float) animation.getAnimatedValue();
            invalidate();
        });

        setClickable(true);
        setFocusable(true);
        setContentDescription(getResources().getString(R.string.app_name));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!waveAnimator.isStarted()) {
            waveAnimator.start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        waveAnimator.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(final Canvas canvas) {
        super.onDraw(canvas);

        final float width = getWidth();
        final float height = getHeight();
        if (width <= 0f || height <= 0f) {
            return;
        }

        paint.setShader(new RadialGradient(
                width * 0.5f,
                height * 0.39f,
                Math.max(width, height) * 0.72f,
                new int[]{Color.rgb(25, 59, 62), BACKGROUND_COLOR},
                null,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0f, 0f, width, height, paint);
        paint.setShader(null);

        drawLogo(canvas, width, height);
        drawBrandName(canvas, width, height);
        drawEqualizer(canvas, width, height * 0.79f);

        final float baseline = height * 0.68f;
        drawWave(canvas, width, baseline, 15f * density, SOFT_WAVE);
        drawWave(canvas, width, baseline, 15f * density, ACCENT_WAVE);
        drawWave(canvas, width, baseline + 10f * density, 9f * density, SILVER_WAVE);
    }

    private void drawLogo(final Canvas canvas, final float width, final float height) {
        final float centerX = width * 0.5f;
        final float centerY = height * 0.37f;
        final float radius = 54f * density;

        final float pulse = (float) ((Math.sin(phase * Math.PI * 2.0) + 1.0) * 0.5);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f * density);
        paint.setColor(Color.argb(30 + (int) (34 * pulse), 163, 240, 240));
        canvas.drawCircle(centerX, centerY, radius + (8f + 5f * pulse) * density, paint);
        paint.setStrokeWidth(1.5f * density);
        paint.setColor(Color.argb(24 + (int) (30 * (1f - pulse)), 216, 245, 243));
        canvas.drawCircle(centerX, centerY, radius + (16f + 4f * (1f - pulse)) * density, paint);
        paint.setStyle(Paint.Style.FILL);

        if (logo != null) {
            final int logoSize = Math.round(98f * density);
            logo.setBounds(
                    Math.round(centerX - logoSize * 0.5f),
                    Math.round(centerY - logoSize * 0.5f),
                    Math.round(centerX + logoSize * 0.5f),
                    Math.round(centerY + logoSize * 0.5f)
            );
            logo.draw(canvas);
        }
    }

    private void drawBrandName(final Canvas canvas, final float width, final float height) {
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextSize(22f * density);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(Color.rgb(230, 242, 242));
        canvas.drawText("ZunoTube", width * 0.5f, height * 0.37f + 83f * density, paint);
    }

    private void drawEqualizer(final Canvas canvas, final float width, final float baseline) {
        final int barCount = 21;
        final float barWidth = 3.5f * density;
        final float barGap = 5f * density;
        final float totalWidth = (barCount * barWidth) + ((barCount - 1) * barGap);
        final float startX = (width - totalWidth) * 0.5f;

        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < barCount; i++) {
            final float centerDistance = Math.abs((i - (barCount - 1) * 0.5f)
                    / ((barCount - 1) * 0.5f));
            final float envelope = 0.28f + (0.72f * (1f - centerDistance));
            final double angle = (phase * Math.PI * 2.0 * 1.35) + (i * 0.48);
            final float wave = (float) ((Math.sin(angle) + 1.0) * 0.5);
            final float barHeight = (3f + (21f * envelope * wave)) * density;
            final float left = startX + i * (barWidth + barGap);
            final float top = baseline - (barHeight * 0.5f);
            final float alpha = 90f + (130f * envelope * wave);
            paint.setColor(Color.argb((int) alpha, Color.red(ACCENT_COLOR),
                    Color.green(ACCENT_COLOR), Color.blue(ACCENT_COLOR)));
            canvas.drawRoundRect(left, top, left + barWidth, top + barHeight,
                    barWidth * 0.5f, barWidth * 0.5f, paint);
        }
    }

    private void drawWave(final Canvas canvas,
                          final float width,
                          final float baseline,
                          final float amplitude,
                          final WaveStyle waveStyle) {
        final float inset = 24f * density;
        final float step = Math.max(2f * density, 3f * density);
        final float waveWidth = Math.max(1f, width - (2f * inset));

        wavePath.reset();
        boolean firstPoint = true;
        for (float x = inset; x <= width - inset; x += step) {
            final double position = (x - inset) / waveWidth;
            final double angle = (position * Math.PI * 4.2)
                    + (phase * Math.PI * 2.0 * waveStyle.phaseSpeed)
                    + waveStyle.phaseOffset;
            final float y = baseline + (float) Math.sin(angle) * amplitude;
            if (firstPoint) {
                wavePath.moveTo(x, y);
                firstPoint = false;
            } else {
                wavePath.lineTo(x, y);
            }
        }

        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(waveStyle.strokeWidth * density);
        paint.setColor(waveStyle.color);
        canvas.drawPath(wavePath, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private static final class WaveStyle {
        private final float phaseSpeed;
        private final float phaseOffset;
        private final int color;
        private final float strokeWidth;

        private WaveStyle(
                final float phaseSpeed,
                final float phaseOffset,
                final int color,
                final float strokeWidth) {
            this.phaseSpeed = phaseSpeed;
            this.phaseOffset = phaseOffset;
            this.color = color;
            this.strokeWidth = strokeWidth;
        }
    }
}
