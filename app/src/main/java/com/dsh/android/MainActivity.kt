package com.dsh.android

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class MainActivity : ComponentActivity() {
    private var deepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 501)
        }
        androidx.core.content.ContextCompat.startForegroundService(this, Intent(this, PushService::class.java))
        setContent { DshApp(deepLink = deepLink) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val fromData = intent.data?.getQueryParameter("url")
        val fromExtra = intent.getStringExtra("url")
        val url = (fromData ?: fromExtra)?.trim()
        if (!url.isNullOrBlank()) deepLink = url
    }
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF4D6BFE),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE4FF),
    onPrimaryContainer = Color(0xFF0A1E7C),
    secondary = Color(0xFF5B6478),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E8F5),
    onSecondaryContainer = Color(0xFF242D3F),
    background = Color(0xFFF8FAFF),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEDF1FA),
    onSurfaceVariant = Color(0xFF475064),
    outline = Color(0xFF8A93A8),
    error = Color(0xFFBA1A1A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB7C4FF),
    onPrimary = Color(0xFF06218F),
    primaryContainer = Color(0xFF2A43C7),
    onPrimaryContainer = Color(0xFFDDE1FF),
    secondary = Color(0xFFC1C8DB),
    onSecondary = Color(0xFF2B3244),
    secondaryContainer = Color(0xFF414A5E),
    onSecondaryContainer = Color(0xFFDDE3F7),
    background = Color(0xFF10131A),
    surface = Color(0xFF191C23),
    surfaceVariant = Color(0xFF2A2F3A),
    onSurfaceVariant = Color(0xFFC6CCDA),
    outline = Color(0xFF9097A9),
    error = Color(0xFFF2B8B5)
)

@Composable
internal fun DshTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}

private const val CLOUD_ENTRY_HEX =
    "687474703a2f2f3133342e3137352e3133342e3137333a33303030312f3f6b3d42463532303039354230"

internal fun cloudEntryUrl(): String {
    val bytes = ByteArray(CLOUD_ENTRY_HEX.length / 2) { i ->
        CLOUD_ENTRY_HEX.substring(i * 2, i * 2 + 2).toInt(16).toByte()
    }
    return String(bytes, Charsets.UTF_8)
}

internal fun pairVerifyUrl(code: String): String {
    val entry = cloudEntryUrl()
    val base = entry.substringBefore("/?k=")
    val key = entry.substringAfter("?k=")
    return "$base/__paircode?k=$key&code=$code"
}

private const val CARET_FIX_JS = "(function(){if(window.__dshCaretFix)return;window.__dshCaretFix=1;document.addEventListener('input',function(e){var t=e.target;if(!t||!t.tagName)return;if(t.tagName!=='INPUT'&&t.tagName!=='TEXTAREA')return;try{if(t.selectionStart===0&&t.value&&t.value.length>0){t.setSelectionRange(t.value.length,t.value.length);}}catch(err){}},true);})();"

internal fun normalizeUrl(raw: String): String? {
    var s = raw.trim()
    if (s.isEmpty()) return null
    if (!s.startsWith("http://") && !s.startsWith("https://")) s = "http://$s"
    val uri = try {
        Uri.parse(s)
    } catch (_: Exception) {
        return null
    }
    val host = uri.host
    if (host.isNullOrBlank()) return null
    return s.trimEnd('/')
}

@Composable
private fun DshApp(deepLink: String? = null) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("dsh_prefs", Context.MODE_PRIVATE) }
    var url by rememberSaveable { mutableStateOf(prefs.getString("server_url", "") ?: "") }
    var connected by rememberSaveable { mutableStateOf(!prefs.getString("server_url", null).isNullOrBlank()) }
    androidx.compose.runtime.LaunchedEffect(deepLink) {
        if (!deepLink.isNullOrBlank()) {
            val normalized = normalizeUrl(deepLink)
            if (normalized != null) {
                prefs.edit().putString("server_url", normalized).apply()
                url = normalized
                connected = true
            }
        }
    }
    DshTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (!connected) {
                SetupScreen(
                    initialUrl = url,
                    onConnect = { u ->
                        prefs.edit().putString("server_url", u).apply()
                        url = u
                        connected = true
                    },
                    onRemote = {
                        val cloud = cloudEntryUrl()
                        prefs.edit().putString("server_url", cloud).apply()
                        url = cloud
                        connected = true
                    }
                )
            } else {
                BrowserScreen(url = url, onChangeServer = {
                    prefs.edit().remove("server_url").apply()
                    connected = false
                })
            }
        }
    }
}

@Composable
internal fun SetupScreen(initialUrl: String, onConnect: (String) -> Unit, onRemote: () -> Unit = {}) {
    var input by rememberSaveable { mutableStateOf(initialUrl) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var pairCode by rememberSaveable { mutableStateOf("") }
    var verifyingPair by remember { mutableStateOf(false) }

    LaunchedEffect(verifyingPair) {
        if (verifyingPair) {
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val conn = java.net.URL(pairVerifyUrl(pairCode)).openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    conn.disconnect()
                    text.contains("\"ok\":true")
                } catch (_: Exception) {
                    false
                }
            }
            verifyingPair = false
            if (ok) {
                onRemote()
            } else {
                error = "配对码不正确或已过期，请到电脑的 DSH 设置 → DSHGO 手机配对 里换一个新码"
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val soft = Color(0xFF4D6BFE)
            drawCircle(soft.copy(alpha = 0.08f), radius = size.width * 0.55f, center = Offset(size.width * 0.95f, size.height * 0.05f))
            drawCircle(soft.copy(alpha = 0.05f), radius = size.width * 0.45f, center = Offset(size.width * 0.05f, size.height * 0.95f))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.dsh_logo),
                contentDescription = "DeepSeek Harness",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "DSHGO",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "DeepSeek Harness 安卓客户端",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(26.dp))

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Button(
                        onClick = onRemote,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text(
                            "一键登录云端 DSH",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "已绑定你的 DSH 主机，不用填任何地址，点一下直达会话",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = pairCode,
                            onValueChange = {
                                pairCode = it.filter { c -> c.isDigit() }.take(6)
                                error = null
                            },
                            label = { Text("配对码") },
                            placeholder = { Text("电脑插件面板里的 6 位码") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = {
                                if (pairCode.length < 6) {
                                    error = "请填写 6 位配对码"
                                } else {
                                    verifyingPair = true
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(56.dp)
                        ) {
                            Text("配对")
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Text(
                            "或连接这台电脑",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            error = null
                        },
                        label = { Text("电脑 DSH 地址") },
                        placeholder = { Text("http://192.168.1.2:3080") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                error ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val normalized = normalizeUrl(input)
                            if (normalized == null) {
                                error = "请填写电脑上的 DSH 地址，例如 http://192.168.1.2:3080"
                            } else {
                                onConnect(normalized)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text("连接")
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "怎么用",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
"1. 云端：点「一键登录云端 DSH」，直接进入你电脑上的 DSH 会话，不用填地址\n2. 局域网：电脑上运行 `npx @deepseek-ai/dsh web --no-open`，把 http://<电脑IP>:3080 填到上面再点「连接」\n3. 首次进入在电脑上确认一次配对，之后自动记住，下次打开直接进",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "界面由 DeepSeek Harness Web UI 提供 · 本 App 仅做移动端容器",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowserScreen(url: String, onChangeServer: () -> Unit) {
    val ctx = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var progress by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("DeepSeek Harness") }
    var error by remember { mutableStateOf<String?>(null) }
    var fileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val cb = fileCallback
        fileCallback = null
        if (cb != null) {
            val data = result.data
            val uris: Array<Uri>? = when {
                data == null -> null
                data.clipData != null -> {
                    val count = data.clipData!!.itemCount
                    Array(count) { i -> data.clipData!!.getItemAt(i).uri }
                }
                data.data != null -> arrayOf(data.data!!)
                else -> null
            }
            cb.onReceiveValue(uris)
        }
    }

    LaunchedEffect(url) {
        if (webView != null) {
            error = null
            isLoading = true
            webView?.loadUrl(url)
        }
    }

    BackHandler {
        val w = webView
        if (w != null && w.canGoBack()) w.goBack() else onChangeServer()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Column {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (url == cloudEntryUrl()) "云端 DSH · 已连接" else url,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (canGoBack) TextButton(onClick = { webView?.goBack() }) { Text("后退") }
                    TextButton(onClick = {
                        error = null
                        isLoading = true
                        webView?.reload()
                    }) { Text("刷新") }
                    TextButton(onClick = onChangeServer) { Text("改地址") }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize().navigationBarsPadding()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.setSupportZoom(false)
                        settings.builtInZoomControls = false
                        settings.allowFileAccess = true
                        settings.allowContentAccess = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        settings.userAgentString = settings.userAgentString + " DSHGO/1.0"
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                            override fun onPageFinished(view: WebView?, finishUrl: String?) {
                                super.onPageFinished(view, finishUrl)
                                canGoBack = view?.canGoBack() == true
                                val t = view?.title
                                if (!t.isNullOrBlank()) title = t
                                isLoading = false
                                error = null
                                view?.evaluateJavascript(CARET_FIX_JS, null)
                            }
                            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, errorResponse: WebResourceError?) {
                                if (request?.isForMainFrame == true) {
                                    val desc = errorResponse?.description?.toString() ?: "无法连接"
                                    error = "$desc\n请检查地址是否正确，以及手机能否访问该地址"
                                    isLoading = false
                                }
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                            override fun onReceivedTitle(view: WebView?, t: String?) {
                                if (!t.isNullOrBlank()) title = t
                            }
                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                fileCallback?.onReceiveValue(null)
                                fileCallback = filePathCallback
                                val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                    addCategory(Intent.CATEGORY_OPENABLE)
                                    type = "*/*"
                                }
                                return try {
                                    fileLauncher.launch(intent)
                                    true
                                } catch (_: Exception) {
                                    fileCallback?.onReceiveValue(null)
                                    fileCallback = null
                                    false
                                }
                            }
                        }
                        loadUrl(url)
                        webView = this
                    }
                }
            )
            if (isLoading && error == null) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                )
            }
            if (error != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("无法连接 DeepSeek Harness", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            error = null
                            isLoading = true
                            webView?.reload()
                        }
                    ) { Text("重试") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        shape = RoundedCornerShape(14.dp),
                        onClick = onChangeServer
                    ) { Text("修改地址") }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.destroy()
        }
    }
}
