package com.custom.adblockbrowser

import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.io.ByteArrayInputStream

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var rootContainer: FrameLayout
    private lateinit var mainLayout: LinearLayout
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    private val adHosts = setOf(
        "doubleclick.net", "googlesyndication.com",
        "https://youtube.com", "adnxs.com", "criteo.com", "taboola.com",
        "outbrain.com", "https://kakao.com", "admob.com",
        "https://unity3d.com", "applovin.com"
    )

    private fun decodeUrl(codes: IntArray): String {
        return codes.map { it.toChar() }.joinToString("")
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        rootContainer = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#1E1E1E"))
            setPadding(12, 90, 12, 16)
        }

        val ytUrl = decodeUrl(intArrayOf(104,116,116,112,115,58,47,47,109,46,121,111,117,116,117,98,101,46,99,111,109))
        val zetaUrl = decodeUrl(intArrayOf(104,116,116,112,115,58,47,47,122,101,116,97,45,97,105,46,105,111))
        val googleUrl = decodeUrl(intArrayOf(104,116,116,112,115,58,47,47,119,119,119,46,103,111,111,103,108,101,46,99,111,109))

        fun createTabButton(title: String, url: String): Button {
            return Button(this).apply {
                text = title
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#333333"))
                layoutParams = LinearLayout.LayoutParams(0, 120, 1f).apply {
                    setMargins(6, 0, 6, 0)
                }
                setOnClickListener { webView.loadUrl(url) }
            }
        }

        topBar.addView(createTabButton("유튜브", ytUrl))
        topBar.addView(createTabButton("제타", zetaUrl))
        topBar.addView(createTabButton("구글", googleUrl))

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        mainLayout.addView(topBar)
        mainLayout.addView(webView)
        rootContainer.addView(mainLayout)
        setContentView(rootContainer)

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        // 유튜브 전체화면(가로보기) 지원
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (customView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                mainLayout.visibility = View.GONE

                view?.setBackgroundColor(Color.BLACK)
                rootContainer.addView(
                    view,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )

                // 가로 모드로 자동 전환 및 상단 상태바/하단 바 숨김
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    hide(WindowInsetsCompat.Type.systemBars())
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }

            override fun onHideCustomView() {
                if (customView == null) return
                rootContainer.removeView(customView)
                customView = null
                customViewCallback?.onCustomViewHidden()
                customViewCallback = null
                mainLayout.visibility = View.VISIBLE

                // 세로 모드로 복귀 및 시스템 바 다시 표시
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            userAgentString = "Mozilla/5.0 (Linux; Android 14; SM-S928N) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                if (url.startsWith("http")) {
                    return false
                }
                return true
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url?.toString()?.lowercase() ?: return null
                if (adHosts.any { url.contains(it) }) {
                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val script = """
                    (function() {
                        if (!document.getElementById('custom-adblock-style')) {
                            const style = document.createElement('style');
                            style.id = 'custom-adblock-style';
                            style.innerHTML = `
                                [class*="adblock"], [id*="adblock"],
                                [class*="ad-banner"], [id*="ad-banner"],
                                .ytp-ad-module, .ad-showing, ytd-ad-slot-renderer,
                                ytm-promoted-sparkles-web-renderer {
                                    display: none !important;
                                    visibility: hidden !important;
                                }
                            `;
                            document.head.appendChild(style);
                        }

                        setInterval(() => {
                            const skipBtn = document.querySelector('.ytp-ad-skip-button, .ytp-ad-skip-button-modern');
                            if (skipBtn) skipBtn.click();

                            const adShowing = document.querySelector('.ad-showing video');
                            if (adShowing) {
                                adShowing.playbackRate = 16.0;
                                adShowing.muted = true;
                            }

                            document.querySelectorAll('div, section, dialog').forEach(el => {
                                const txt = el.innerText || '';
                                if ((txt.includes('광고 차단') || txt.includes('광고 허용') || txt.includes('AdBlock')) && txt.length < 300) {
                                    el.remove();
                                }
                            });
                            document.body.style.overflow = 'auto';
                        }, 500);
                    })();
                """.trimIndent()
                view?.evaluateJavascript(script, null)
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (customView != null) {
                    webView.webChromeClient?.onHideCustomView()
                } else if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })

        webView.loadUrl(zetaUrl)
    }
}
