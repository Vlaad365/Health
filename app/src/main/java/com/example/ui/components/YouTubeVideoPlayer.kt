package com.example.ui.components

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintPrimary

private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

fun openYouTubeVideo(context: Context, videoId: String, searchQuery: String) {
    val cleanId = videoId.trim()
    val uri = if (cleanId.matches(YOUTUBE_ID_REGEX)) {
        Uri.parse("https://www.youtube.com/watch?v=$cleanId")
    } else {
        Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(searchQuery.ifBlank { "техника упражнения" })}")
    }
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

fun openYouTubeSearch(context: Context, query: String) {
    val uri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query.ifBlank { "техника упражнения" })}")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeVideoPlayer(
    videoId: String,
    videoTitle: String,
    searchQuery: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasValidId = remember(videoId) { videoId.trim().matches(YOUTUBE_ID_REGEX) }
    var embedFailed by remember(videoId) { mutableStateOf(false) }
    var userRequestedLoad by remember(videoId) { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MintContainer.copy(alpha = 0.7f)
                        )
                    )
                )
        ) {
            when {
                !hasValidId || embedFailed -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(CoralSecondary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OndemandVideo,
                                contentDescription = null,
                                tint = CoralSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (embedFailed) {
                                "Встраивание ограничено автором ролика"
                            } else {
                                "Подборка видео-разборов на YouTube"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = videoTitle.ifBlank { searchQuery },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (hasValidId && !embedFailed) {
                                    openYouTubeVideo(context, videoId, searchQuery)
                                } else {
                                    openYouTubeSearch(context, searchQuery.ifBlank { videoTitle })
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralSecondary),
                            modifier = Modifier.testTag("youtube_fallback_open_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (hasValidId) "Найти видео на YouTube" else "Открыть разборы")
                        }
                    }
                }

                !userRequestedLoad -> {
                    // Clean lightweight preview card so scrolling/sheets stay fast until user taps Play
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MintDark.copy(alpha = 0.9f),
                                        MintPrimary.copy(alpha = 0.85f)
                                    )
                                )
                            )
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            onClick = { userRequestedLoad = true },
                            shape = CircleShape,
                            color = CoralSecondary,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("youtube_play_trigger")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Запустить видео-инструкцию",
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = videoTitle.ifBlank { "Видео-инструкция YouTube" },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Нажмите для воспроизведения здесь",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                }

                else -> {
                    YouTubeWebViewEmbed(
                        videoId = videoId.trim(),
                        onEmbedError = { embedFailed = true },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasValidId) {
                FilledTonalButton(
                    onClick = { openYouTubeVideo(context, videoId, searchQuery) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_in_youtube_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("YouTube", maxLines = 1)
                }
            }
            FilledTonalButton(
                onClick = { openYouTubeSearch(context, searchQuery.ifBlank { videoTitle }) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_more_youtube_btn")
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ещё видео", maxLines = 1)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeWebViewEmbed(
    videoId: String,
    onEmbedError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var fullScreenDialog by remember { mutableStateOf<Dialog?>(null) }

    val baseUrl = remember(context) { "https://${context.packageName}/" }
    val htmlContent = remember(videoId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="UTF-8">
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
          <meta name="referrer" content="strict-origin-when-cross-origin">
          <style>
            html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #0B1413; overflow: hidden; }
            #player { width: 100%; height: 100%; border: 0; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script>
            var tag = document.createElement('script');
            tag.src = "https://www.youtube.com/iframe_api";
            var firstScriptTag = document.getElementsByTagName('script')[0];
            firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);

            var player;
            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                width: '100%',
                height: '100%',
                videoId: '$videoId',
                playerVars: {
                  'playsinline': 1,
                  'rel': 0,
                  'modestbranding': 1,
                  'autoplay': 1,
                  'origin': 'https://${context.packageName}'
                },
                events: {
                  'onError': function(event) {
                    if (window.AndroidBridge && window.AndroidBridge.onPlayerError) {
                      window.AndroidBridge.onPlayerError(event.data);
                    }
                  }
                }
              });
            }
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
                Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { fullScreenDialog?.dismiss() }
            fullScreenDialog = null
            webViewRef?.apply {
                stopLoading()
                onPause()
                removeAllViews()
                destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = WebSettings.LOAD_DEFAULT
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                        offscreenPreRaster = false
                    }
                }
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onPlayerError(code: Int) {
                            // 101 / 150 / 152 / 153 indicate embedding restriction or missing referer
                            if (code == 100 || code == 101 || code == 150 || code == 152 || code == 153) {
                                post { onEmbedError() }
                            }
                        }
                    },
                    "AndroidBridge"
                )
                webViewClient = object : WebViewClient() {
                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            onEmbedError()
                        }
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    private var customView: View? = null
                    private var customViewCallback: CustomViewCallback? = null

                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        if (view == null) return
                        customView = view
                        customViewCallback = callback
                        val dialog = Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
                        val container = FrameLayout(ctx).apply {
                            addView(
                                view,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                        dialog.setContentView(container)
                        dialog.setOnDismissListener {
                            customViewCallback?.onCustomViewHidden()
                            customView = null
                            customViewCallback = null
                        }
                        fullScreenDialog = dialog
                        dialog.show()
                    }

                    override fun onHideCustomView() {
                        runCatching { fullScreenDialog?.dismiss() }
                        fullScreenDialog = null
                    }
                }
                loadDataWithBaseURL(baseUrl, htmlContent, "text/html", "utf-8", null)
                webViewRef = this
            }
        }
    )
}
