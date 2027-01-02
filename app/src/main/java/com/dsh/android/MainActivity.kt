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
import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    private var deepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if ((applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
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
    RelayConfig.current()?.let { return it }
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

internal fun verifyPairCode(code: String): Boolean {
    return try {
        val conn = (URL(pairVerifyUrl(code)).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
        }
        try {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val ok = body.contains("\"ok\":true")
            android.util.Log.i("dshgo", "verify pair code -> $ok")
            ok
        } finally {
            conn.disconnect()
        }
    } catch (e: Exception) {
        android.util.Log.w("dshgo", "verify pair code failed", e)
        false
    }
}

private const val WEBVIEW_POLYFILL_JS = "(function(){" +
    "if(!Promise.withResolvers){Promise.withResolvers=function(){var r,j;var p=new Promise(function(a,b){r=a;j=b;});return {promise:p,resolve:r,reject:j};};}" +
    "if(typeof AbortSignal!=='undefined'&&!AbortSignal.any){AbortSignal.any=function(sigs){var c=new AbortController();var list=Array.prototype.slice.call(sigs);var i;for(i=0;i<list.length;i++){if(list[i].aborted){c.abort(list[i].reason);return c.signal;}}for(i=0;i<list.length;i++){list[i].addEventListener('abort',function(e){c.abort(e.target.reason);},{once:true});}return c.signal;};}" +
    "if(!Array.prototype.toSorted){Object.defineProperty(Array.prototype,'toSorted',{value:function(cmp){return this.slice().sort(cmp);},writable:true,configurable:true});}" +
    "if(!Array.prototype.toReversed){Object.defineProperty(Array.prototype,'toReversed',{value:function(){return this.slice().reverse();},writable:true,configurable:true});}" +
    "if(!Array.prototype.toSpliced){Object.defineProperty(Array.prototype,'toSpliced',{value:function(){var a=this.slice();var args=Array.prototype.slice.call(arguments);Array.prototype.splice.apply(a,args);return a;},writable:true,configurable:true});}" +
    "if(!Array.prototype.with){Object.defineProperty(Array.prototype,'with',{value:function(idx,v){var a=this.slice();var n=idx<0?a.length+idx:idx;a[n]=v;return a;},writable:true,configurable:true});}" +
    "if(!String.prototype.toWellFormed){Object.defineProperty(String.prototype,'toWellFormed',{value:function(){return String(this).replace(/[\\uD800-\\uDBFF](?![\\uDC00-\\uDFFF])|(?<![\\uD800-\\uDBFF])[\\uDC00-\\uDFFF]/g,'\\uFFFD');},writable:true,configurable:true});}" +
    "if(!String.prototype.isWellFormed){Object.defineProperty(String.prototype,'isWellFormed',{value:function(){return String(this).toWellFormed()===String(this);},writable:true,configurable:true});}" +
    "if(typeof Object.groupBy!=='function'){Object.groupBy=function(items,cb){var o=Object.create(null);var i=0;var arr=Array.prototype.slice.call(items);for(;i<arr.length;i++){var k=cb(arr[i],i);(o[k]||(o[k]=[])).push(arr[i]);}return o;};}" +
    "if(typeof Map.groupBy!=='function'){Map.groupBy=function(items,cb){var m=new Map();var i=0;var arr=Array.prototype.slice.call(items);for(;i<arr.length;i++){var k=cb(arr[i],i);if(!m.has(k))m.set(k,[]);m.get(k).push(arr[i]);}return m;};}" +
    "var fixH=function(){try{if(!document.documentElement)return;var p=document.createElement('div');p.style.cssText='position:absolute;visibility:hidden;height:100vh;width:1px';var host=document.body||document.documentElement;host.appendChild(p);var vh=p.getBoundingClientRect().height;host.removeChild(p);if(vh>0||window.innerHeight<=0)return;var h=window.innerHeight+'px';document.documentElement.style.setProperty('height',h,'important');if(document.body)document.body.style.setProperty('height',h,'important');var r=document.getElementById('root');if(r)r.style.setProperty('height',h,'important');}catch(e){}};" +
    "window.addEventListener('resize',fixH);document.addEventListener('DOMContentLoaded',fixH);setTimeout(fixH,200);setTimeout(fixH,1200);setInterval(fixH,1500);" +
    "})();"

private const val AUTO_PAIR_JS = "(function(){if(window.__dshgoPairTried)return;window.__dshgoPairTried=1;setTimeout(function(){var ns=document.querySelectorAll('button,[role=button],a,div,span');for(var i=0;i<ns.length;i++){var el=ns[i];if((el.textContent||'').trim()==='\\u7533\\u8bf7\\u914d\\u5bf9'){el.click();return;}}},1800);})();"
private const val SESSION_READY_JS = "(function(){try{var t=(document.body&&document.body.innerText)||'';return (t.indexOf('\\u65b0\\u4f1a\\u8bdd')>=0||t.indexOf('\\u63a2\\u7d22\\u672a\\u81f3\\u4e4b\\u5883')>=0)?'1':'0';}catch(e){return '0';}})();"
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
    var entering by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { RelayConfig.refresh(ctx) }
    }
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
                        scope.launch {
                            val cloud = withContext(Dispatchers.IO) { RelayConfig.refresh(ctx) } ?: cloudEntryUrl()
                            prefs.edit().putString("server_url", cloud).apply()
                            url = cloud
                            entering = true
                            connected = true
                        }
                    }
                )
            } else {
                BrowserScreen(url = url, entering = entering, onEntered = { entering = false }, onChangeServer = {
                    prefs.edit().remove("server_url").apply()
                    entering = false
                    connected = false
                })
            }
        }
    }
}

@Composable
internal fun SetupScreen(initialUrl: String, onConnect: (String) -> Unit, onRemote: () -> Unit = {}) {
    val ctx = LocalContext.current
    var input by rememberSaveable { mutableStateOf(initialUrl) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var pairCode by rememberSaveable { mutableStateOf("") }
    var verifyingPair by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateState by remember { mutableStateOf("") }
    var pendingUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    val scope = rememberCoroutineScope()

    fun runUpdate(info: UpdateInfo) {
        checkingUpdate = true
        updateState = "发现新版本 " + info.version + "，正在下载…"
        scope.launch {
            val file = withContext(Dispatchers.IO) { downloadUpdate(ctx, info) }
            checkingUpdate = false
            if (file == null) {
                updateState = "下载失败，请稍后再试"
            } else {
                updateState = "下载完成，正在安装 " + info.version + "…"
                installUpdate(ctx, file)
            }
        }
    }

    LaunchedEffect(Unit) {
        val info = withContext(Dispatchers.IO) { fetchLatestUpdate() } ?: return@LaunchedEffect
        val cur = currentVersion(ctx)
        if (!isNewerVersion(info.version, cur)) return@LaunchedEffect
        if (shouldForceUpdate(info, cur)) {
            updateState = "检测到强制更新，正在自动更新到 " + info.version + "…"
            runUpdate(info)
        } else {
            pendingUpdate = info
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
                            placeholder = {
                                Text(
                                    "配对码（6 位数字）",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            textStyle = TextStyle(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 12.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.primary
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                focusedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).height(84.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Button(
                            enabled = !verifyingPair,
                            onClick = {
                                if (pairCode.length != 6) {
                                    error = "配对码是 6 位数字，请照电脑上 DSH 设置 → DSHGO 手机配对 里的码填写"
                                } else {
                                    error = null
                                    verifyingPair = true
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { verifyPairCode(pairCode) }
                                        verifyingPair = false
                                        if (ok) onRemote() else error = "配对码不正确或已过期，请在电脑上重新获取后再试"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(56.dp)
                        ) {
                            Text(if (verifyingPair) "验证中…" else "配对")
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = {
                                input = it
                                error = null
                            },
                            placeholder = {
                                Text(
                                    "电脑 DSH 地址",
                                    fontSize = 16.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            textStyle = TextStyle(
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = {
                                val normalized = normalizeUrl(input)
                                if (normalized == null) {
                                    error = "请填写电脑上的 DSH 地址，例如 http://192.168.1.2:3080"
                                } else {
                                    onConnect(normalized)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(56.dp)
                        ) {
                            Text("连接")
                        }
                    }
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
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = onRemote,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text(
                            "云端直连登录",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "已绑定你的 DSH 主机：不用填地址、不用输配对码，点一下直达会话",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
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
"1. 配对码：在电脑 DSH 设置 → DSHGO 手机配对 里查看 6 位码，填入上面的「配对码」点「配对」，主机自动批准后直接进入会话\n2. 云端直连：已绑定主机，不用填地址、不用输配对码，点一下直达会话\n3. 局域网：电脑上运行 `npx @deepseek-ai/dsh web --no-open`，把 http://<电脑IP>:3080 填到上面的「电脑 DSH 地址」再点「连接」",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    enabled = !checkingUpdate,
                    onClick = {
                        checkingUpdate = true
                        updateState = "正在检查更新…"
                        scope.launch {
                            val info = withContext(Dispatchers.IO) { fetchLatestUpdate() }
                            if (info == null) {
                                updateState = "检查更新失败，请检查网络"
                                checkingUpdate = false
                            } else if (!isNewerVersion(info.version, currentVersion(ctx))) {
                                updateState = "已是最新版本 " + currentVersion(ctx)
                                checkingUpdate = false
                            } else if (shouldForceUpdate(info, currentVersion(ctx))) {
                                runUpdate(info)
                            } else {
                                updateState = ""
                                checkingUpdate = false
                                pendingUpdate = info
                            }
                        }
                    }
                ) { Text("检查更新") }
                Spacer(Modifier.width(10.dp))
                Text(
                    if (updateState.isNotEmpty()) updateState else "当前版本 " + currentVersion(ctx),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                "界面由 DeepSeek Harness Web UI 提供 · 本 App 仅做移动端容器",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    pendingUpdate?.let { info ->
        AlertDialog(
            onDismissRequest = { if (!checkingUpdate) pendingUpdate = null },
            title = { Text("发现新版本 " + info.version) },
            text = { Text("是否立即下载并安装？") },
            confirmButton = {
                TextButton(
                    enabled = !checkingUpdate,
                    onClick = {
                        pendingUpdate = null
                        runUpdate(info)
                    }
                ) { Text(if (checkingUpdate) "下载中…" else "立即更新") }
            },
            dismissButton = {
                TextButton(enabled = !checkingUpdate, onClick = { pendingUpdate = null }) { Text("稍后") }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowserScreen(url: String, entering: Boolean = false, onEntered: () -> Unit = {}, onChangeServer: () -> Unit) {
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

    LaunchedEffect(entering, webView) {
        var ticks = 0
        while (entering && ticks < 45) {
            val w = webView
            if (w != null) {
                w.evaluateJavascript(SESSION_READY_JS) { v -> if (v != null && v.contains("1")) onEntered() }
            }
            delay(900)
            ticks += 1
        }
        if (entering) onEntered()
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
                        WebViewCompat.addDocumentStartJavaScript(this, WEBVIEW_POLYFILL_JS, setOf("*"))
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
                                view?.evaluateJavascript(AUTO_PAIR_JS, null)
                            }
                            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, errorResponse: WebResourceError?) {
                                if (request?.isForMainFrame == true) {
                                    val desc = errorResponse?.description?.toString() ?: "无法连接"
                                    error = "$desc\n请检查地址是否正确，以及手机能否访问该地址"
                                    isLoading = false
                                    onEntered()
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
            if (entering) {
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(18.dp))
                        Text(
                            "正在进入会话…",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "正在自动配对并登录你的 DSH 主机，几秒后进入工作区",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        TextButton(onClick = onEntered) { Text("跳过等待") }
                    }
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
