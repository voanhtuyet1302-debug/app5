package com.tvbox.bongdatv

import android.annotation.SuppressLint
import android.graphics.Color
import android.net.http.SslError
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.SslErrorHandler
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView

@OptIn(UnstableApi::class)
class PlayerActivity : AppCompatActivity() {

    private var exoPlayer: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var webView: WebView
    private lateinit var loadingText: TextView

    private lateinit var autoplayScript: String
    private lateinit var isolateVideoScript: String

    @Volatile
    private var nativeStreamStarted = false

    private val adDomainRegex =
        Regex("(8xbet|bet88|fun88|fb88|w88|m88|kubet|casino|nha-cai|shopee|lazada)", RegexOption.IGNORE_CASE)

    @OptIn(UnstableApi::class)
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        val matchUrl = intent.getStringExtra("MATCH_URL")
        val baseOrigin = (intent.getStringExtra("BASE_URL") ?: "https://xoilaczsz.cc/").trimEnd('/')
        if (matchUrl.isNullOrBlank()) {
            finish()
            return
        }

        autoplayScript = assets.open("autoplay_trigger.js").bufferedReader().use { it.readText() }
        isolateVideoScript = assets.open("isolate_video.js").bufferedReader().use { it.readText() }

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        playerView = PlayerView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            useController = true
            controllerAutoShow = false
            visibility = View.GONE
        }

        loadingText = TextView(this).apply {
            text = "Đang kết nối luồng video trực tiếp..."
            setTextColor(Color.WHITE)
            textSize = 17f
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            visibility = View.INVISIBLE
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                userAgentString = NetworkClient.DESKTOP_USER_AGENT
            }

            webViewClient = object : WebViewClient() {
                @SuppressLint("WebViewClientOnReceivedSslError")
                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    handler?.proceed()
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val targetUrl = request?.url?.toString() ?: return false
                    if (adDomainRegex.containsMatchIn(targetUrl)) {
                        return true
                    }
                    return false
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val reqUrl = request?.url?.toString() ?: return null
                    val lower = reqUrl.lowercase()
                    if (!nativeStreamStarted && (lower.contains(".m3u8") || lower.contains(".flv"))) {
                        nativeStreamStarted = true
                        val referer = request.requestHeaders["Referer"] ?: matchUrl
                        runOnUiThread {
                            playDirectStream(reqUrl, referer, baseOrigin)
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    view?.postDelayed({
                        if (!nativeStreamStarted) view.evaluateJavascript(autoplayScript, null)
                    }, 1500)
                    view?.postDelayed({
                        if (!nativeStreamStarted) view.evaluateJavascript(autoplayScript, null)
                    }, 3500)

                    view?.postDelayed({
                        if (!nativeStreamStarted) {
                            isolateVideoElementOnly()
                        }
                    }, 7000)
                }
            }
        }

        root.addView(webView)
        root.addView(playerView)
        root.addView(loadingText)
        setContentView(root)

        webView.loadUrl(matchUrl)
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    @OptIn(UnstableApi::class)
    private fun playDirectStream(streamUrl: String, referer: String, origin: String) {
        webView.stopLoading()
        webView.loadUrl("about:blank")
        webView.visibility = View.GONE
        loadingText.visibility = View.GONE
        playerView.visibility = View.VISIBLE
        playerView.requestFocus()

        val headers = mapOf(
            "Referer" to referer,
            "Origin" to origin
        )

        val okHttpFactory = OkHttpDataSource.Factory(NetworkClient.okHttpClient)
            .setUserAgent(NetworkClient.DESKTOP_USER_AGENT)
            .setDefaultRequestProperties(headers)

        exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(okHttpFactory))
            .build()
            .also { player ->
                playerView.player = player
                player.setMediaItem(MediaItem.fromUri(streamUrl))
                player.prepare()
                player.playWhenReady = true
            }
    }

    private fun isolateVideoElementOnly() {
        webView.evaluateJavascript(isolateVideoScript, null)
        loadingText.visibility = View.GONE
        webView.visibility = View.VISIBLE
    }

    override fun onStop() {
        super.onStop()
        exoPlayer?.release()
        exoPlayer = null
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}
