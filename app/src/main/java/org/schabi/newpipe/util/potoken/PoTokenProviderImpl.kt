package org.schabi.newpipe.util.potoken

import android.os.Handler
import android.os.Looper
import android.util.Log
import org.schabi.newpipe.App
import org.schabi.newpipe.BuildConfig
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.services.youtube.InnertubeClientRequestInfo
import org.schabi.newpipe.extractor.services.youtube.PoTokenProvider
import org.schabi.newpipe.extractor.services.youtube.PoTokenResult
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import org.schabi.newpipe.util.DeviceUtils

object PoTokenProviderImpl : PoTokenProvider {
    val TAG = PoTokenProviderImpl::class.simpleName
    private val webViewSupported by lazy { DeviceUtils.supportsWebView() }
    private var webViewBadImpl = false // whether the system has a bad WebView implementation

    private object WebPoTokenGenLock
    private var webPoTokenVisitorData: String? = null
    private var webPoTokenStreamingPot: String? = null
    private var webPoTokenGenerator: PoTokenGenerator? = null

    override fun getWebClientPoToken(videoId: String): PoTokenResult? {
        if (!webViewSupported || webViewBadImpl) {
            return null
        }

        try {
            return getWebClientPoToken(videoId = videoId, forceRecreate = false)
        } catch (e: RuntimeException) {
            // RxJava's Single wraps exceptions into RuntimeErrors, so we need to unwrap them here
            when (val cause = e.cause) {
                is BadWebViewException -> {
                    Log.e(TAG, "Could not obtain poToken because WebView is broken", e)
                    webViewBadImpl = true
                    return null
                }

                null -> throw e

                else -> throw cause // includes PoTokenException
            }
        }
    }

    /**
     * @param forceRecreate whether to force the recreation of [webPoTokenGenerator], to be used in
     * case the current [webPoTokenGenerator] threw an error last time
     * [PoTokenGenerator.generatePoToken] was called
     */
    private fun getWebClientPoToken(videoId: String, forceRecreate: Boolean): PoTokenResult {
        // just a helper class since Kotlin does not have builtin support for 4-tuples
        data class Quadruple<T1, T2, T3, T4>(val t1: T1, val t2: T2, val t3: T3, val t4: T4)

        return try {
            val (poTokenGenerator, visitorData, streamingPot, _) =
                synchronized(WebPoTokenGenLock) {
                    val shouldRecreate = webPoTokenGenerator == null || forceRecreate ||
                        webPoTokenGenerator!!.isExpired()

                    if (shouldRecreate) {
                        val innertubeClientRequestInfo = InnertubeClientRequestInfo.ofWebClient()
                        innertubeClientRequestInfo.clientInfo.clientVersion =
                            YoutubeParsingHelper.getClientVersion()

                        webPoTokenVisitorData = YoutubeParsingHelper.getVisitorDataFromInnertube(
                            innertubeClientRequestInfo,
                            NewPipe.getPreferredLocalization(),
                            NewPipe.getPreferredContentCountry(),
                            YoutubeParsingHelper.getYouTubeHeaders(),
                            YoutubeParsingHelper.YOUTUBEI_V1_URL,
                            null,
                            false
                        )
                        // Close the previous generator on the main thread before replacing it.
                        webPoTokenGenerator?.let {
                            Handler(Looper.getMainLooper()).post { it.close() }
                        }

                        // Generate the streaming token first; YouTube requires this ordering.
                        webPoTokenGenerator = PoTokenWebView
                            .newPoTokenGenerator(App.instance).blockingGet()
                        webPoTokenStreamingPot = webPoTokenGenerator!!
                            .generatePoToken(webPoTokenVisitorData!!).blockingGet()
                    }

                    Quadruple(
                        webPoTokenGenerator!!,
                        webPoTokenVisitorData!!,
                        webPoTokenStreamingPot!!,
                        shouldRecreate
                    )
                }

            // Multiple video-specific player tokens may be generated in parallel after the
            // shared visitor/streaming token pair has been initialized.
            val playerPot = poTokenGenerator.generatePoToken(videoId).blockingGet()

            if (BuildConfig.DEBUG) {
                // Never write authentication tokens or visitor data to logcat.
                Log.d(TAG, "PoToken generated successfully for video $videoId")
            }

            PoTokenResult(visitorData, playerPot, streamingPot)
        } catch (e: RuntimeException) {
            if (forceRecreate) {
                // One fresh-WebView attempt has already been made; preserve the original failure.
                throw e
            }

            // This also covers failures during BotGuard Create/GenerateIT and the initial
            // streaming-token request, not only the later per-video player token request.
            Log.w(TAG, "PoToken initialization failed; retrying once with a fresh WebView", e)
            getWebClientPoToken(videoId = videoId, forceRecreate = true)
        }
    }
}
