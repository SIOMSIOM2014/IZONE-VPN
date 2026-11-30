package com.izone.vpn

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import java.util.concurrent.Executors

private data class Country(val flag: String, val en: String, val ar: String, val fr: String)
private val countries = listOf(
    Country("🇲🇦","Morocco","المغرب","Maroc"), Country("🇩🇪","Germany","ألمانيا","Allemagne"),
    Country("🇫🇷","France","فرنسا","France"), Country("🇳🇱","Netherlands","هولندا","Pays-Bas"),
    Country("🇬🇧","United Kingdom","بريطانيا","Royaume-Uni"), Country("🇺🇸","United States","أمريكا","États-Unis"),
    Country("🇨🇦","Canada","كندا","Canada"), Country("🇹🇷","Türkiye","تركيا","Turquie")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { IzoneApp() }
    }
}

@Composable
private fun IzoneApp() {
    val context = LocalContext.current
    var language by remember { mutableStateOf("ar") }
    var selectedCountry by remember { mutableStateOf(countries.first()) }
    var page by remember { mutableStateOf(0) }
    var protocol by remember { mutableStateOf("SOCKS5") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var proxySaved by remember { mutableStateOf(SecureVault.read(context, "proxy") != null) }
    var profileName by remember { mutableStateOf(SecureVault.read(context, "profile_name") ?: "") }
    var profileType by remember { mutableStateOf(SecureVault.read(context, "profile_type") ?: "") }
    var notice by remember { mutableStateOf("لا يوجد اتصال نشط. أضف إعداداتك للبدء.") }
    var showCountries by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(false) }
    var connecting by remember { mutableStateOf(false) }
    var connectStartedAt by remember { mutableLongStateOf(0L) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val tunnelController = remember(context) { WireGuardController(context.applicationContext) }
    DisposableEffect(executor) {
        onDispose { executor.shutdown() }
    }

    fun performStart() {
        val savedConfig = SecureVault.read(context, "vpn_config")
        if (profileType == "SoftEther" && !savedConfig.isNullOrBlank()) {
            if (connecting || connected) return
            connecting = true
            connectStartedAt = SystemClock.elapsedRealtime()
            notice = "جارٍ تشغيل محرك SoftEther والتحقق من إعداد الخادم..."
            try {
                val intent = Intent(context, org.softether.android.VpnEngine::class.java)
                    .setAction(org.softether.android.VpnEngine.ACTION_CONNECT)
                    .putExtra(org.softether.android.VpnEngine.EXTRA_CFG, savedConfig)
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                connecting = false
                notice = "تعذر تشغيل محرك SoftEther: ${e.message?.take(140) ?: "خطأ غير معروف"}"
            }
            return
        }
        if (profileType != "WireGuard" || savedConfig.isNullOrBlank()) {
            notice = "استورد ملف WireGuard (.conf) أو SoftEther CFG أولاً من صفحة VPN."
            page = 1
            return
        }
        if (connecting || connected) return
        connecting = true
        connectStartedAt = SystemClock.elapsedRealtime()
        notice = "جارٍ التحقق من إعداد WireGuard والاتصال بالخادم..."
        executor.execute {
            try {
                tunnelController.start(savedConfig)
                mainHandler.post {
                    connecting = false
                    connected = true
                    notice = "بدأ نفق WireGuard محلياً. جارٍ انتظار مصافحة الخادم؛ لم يتم تأكيد وصول الإنترنت بعد."
                }
            } catch (e: Exception) {
                val safeMessage = e.message?.take(180) ?: "تعذر بدء نفق WireGuard."
                mainHandler.post {
                    connecting = false
                    connected = false
                    notice = "فشل الاتصال: $safeMessage"
                }
            }
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) performStart()
        else notice = "لم يتم منح إذن VPN من أندرويد."
    }

    fun requestStart() {
        val savedConfig = SecureVault.read(context, "vpn_config")
        if (profileType !in listOf("WireGuard", "SoftEther") || savedConfig.isNullOrBlank()) {
            notice = "استورد ملف WireGuard أو SoftEther أولاً. ملفات OpenVPN غير مدعومة بمحرك تشغيل حالياً."
            page = 1
            return
        }
        val permissionIntent = VpnService.prepare(context)
        if (permissionIntent != null) vpnPermissionLauncher.launch(permissionIntent) else performStart()
    }

    fun stopTunnel() {
        if (!connected && !connecting) return
        if (profileType == "SoftEther") {
            connecting = true
            notice = "جارٍ إرسال طلب إيقاف نفق SoftEther..."
            try {
                context.startService(
                    Intent(context, org.softether.android.VpnEngine::class.java)
                        .setAction(org.softether.android.VpnEngine.ACTION_STOP)
                )
            } catch (e: Exception) {
                notice = "تعذر إيقاف SoftEther: ${e.message?.take(120) ?: "خطأ غير معروف"}"
            }
            return
        }
        connecting = true
        notice = "جارٍ إيقاف نفق VPN..."
        executor.execute {
            try {
                tunnelController.stop()
                mainHandler.post {
                    connected = false
                    connecting = false
                    notice = "تم إيقاف نفق VPN."
                }
            } catch (e: Exception) {
                val safeMessage = e.message?.take(180) ?: "تعذر إيقاف النفق."
                mainHandler.post {
                    connecting = false
                    notice = "تعذر الإيقاف: $safeMessage"
                }
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                require(bytes.isNotEmpty()) { "الملف فارغ أو تعذر قراءته." }
                require(bytes.size <= 2 * 1024 * 1024) { "حجم ملف الإعداد أكبر من الحد المسموح (2 MB)." }
                val text = bytes.toString(Charsets.UTF_8)
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "VPN profile"
                val isWg = text.contains("[Interface]") && text.contains("[Peer]")
                val isSoftEther = text.contains("declare root", ignoreCase = true) &&
                    text.contains("AccountDatabase/Account0", ignoreCase = true)
                val ovpnLines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
                val isOvpn = ovpnLines.any { it.equals("client", ignoreCase = true) } &&
                    ovpnLines.any { it.startsWith("remote ", ignoreCase = true) } &&
                    ovpnLines.any { it.startsWith("dev ", ignoreCase = true) }
                if (text.isBlank() || (!isWg && !isSoftEther && !isOvpn)) {
                    notice = "الملف غير معروف. اختر WireGuard أو SoftEther CFG أو OpenVPN."
                } else {
                    val type = when { isWg -> "WireGuard"; isSoftEther -> "SoftEther"; else -> "OpenVPN" }
                    SecureVault.write(context, "vpn_config", text)
                    SecureVault.write(context, "profile_name", name)
                    SecureVault.write(context, "profile_type", type)
                    profileName = name
                    profileType = type
                    notice = "تم استيراد الملف وحفظه مشفراً على الجهاز. لم يتم الاتصال بعد."
                }
            } catch (_: Exception) {
                notice = "تعذر قراءة الملف. تحقق من صلاحية الملف وحاول مجدداً."
            }
        }
    }

    DisposableEffect(profileType) {
        if (profileType == "SoftEther") {
            val poll = object : Runnable {
                override fun run() {
                    val active = runCatching { org.softether.android.VpnState.connectedNow() }.getOrDefault(false)
                    val negotiating = runCatching { org.softether.android.SeNative.negotiating }.getOrDefault("")
                    val error = runCatching { org.softether.android.SeNative.lastError }.getOrDefault("")
                    when {
                        active -> {
                            connected = true
                            connecting = false
                            val ip = runCatching { org.softether.android.SeNative.negotiatedIp }.getOrDefault("")
                            notice = if (ip.isNotBlank()) "اتصال SoftEther نشط. عنوان النفق: $ip" else "تم تأكيد جلسة SoftEther."
                        }
                        negotiating.isNotBlank() -> {
                            connected = false
                            connecting = true
                            notice = negotiating
                        }
                        error.isNotBlank() -> {
                            connected = false
                            connecting = false
                            notice = error
                        }
                        else -> {
                            connected = false
                            if (connecting && SystemClock.elapsedRealtime() - connectStartedAt < 45_000L) {
                                notice = "جارٍ بدء محرك SoftEther... يرجى الانتظار."
                            } else if (connecting) {
                                connecting = false
                                notice = "لم يستجب محرك SoftEther خلال 45 ثانية. تحقق من ملف الخادم ثم حاول مجدداً."
                            }
                        }
                    }
                    mainHandler.postDelayed(this, 1000)
                }
            }
            mainHandler.post(poll)
            onDispose { mainHandler.removeCallbacks(poll) }
        } else {
            onDispose { }
        }
    }

    fun label(ar: String, en: String, fr: String) = when(language) { "ar" -> ar; "fr" -> fr; else -> en }
    val bg = Color(0xFF07111F)
    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF22D3A6), background = bg, surface = Color(0xFF112238))) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF12304A), bg, Color(0xFF050A12))))) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth().background(Color(0xFF009688), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("☰", color = Color.White, fontSize = 25.sp, modifier = Modifier.clickable { page = 0 })
                    Spacer(Modifier.width(14.dp))
                    Text("IZONE VPN", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.weight(1f))
                    Text("⟳", color = Color.White, fontSize = 27.sp, modifier = Modifier.clickable { notice = "حدّث قائمة الخوادم من صفحة VPN Gate." })
                    Spacer(Modifier.width(10.dp))
                    TextButton(onClick = { showLanguage = true }) { Text(language.uppercase(), color = Color.White, fontWeight = FontWeight.Bold) }
                }
                Text(label("خصوصيتك، اتصالك، تحكمك","Your connection, your control","Votre connexion, votre contrôle"),
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(label("اتصال VPN وإدارة ملفاتك في مكان واحد","VPN connection and profile manager","Connexion VPN et gestion des profils"),
                    color = Color(0xFFB8C9D9), fontSize = 12.sp)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(label("الرئيسية","Home","Accueil"), label("VPN","VPN","VPN"), label("Proxy","Proxy","Proxy"), label("VPN Gate","VPN Gate","VPN Gate")).forEachIndexed { index, title ->
                        FilterChip(selected = page == index, onClick = { page = index }, label = { Text(title) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                when(page) {
                    0 -> {
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xCC14263A)), shape = RoundedCornerShape(20.dp)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(112.dp).background(Color(0xFF174B4B), CircleShape), contentAlignment = Alignment.Center) {
                                    Text("◉", color = Color(0xFF22D3A6), fontSize = 58.sp)
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(label("حالة الاتصال","CONNECTION STATUS","ÉTAT DE CONNEXION"), color = Color(0xFF9FB3C8), fontSize = 11.sp)
                                Text(if (connected) label("متصل","CONNECTED","CONNECTÉ") else if (connecting) label("جارٍ الاتصال...","CONNECTING...","CONNEXION...") else label("غير متصل","DISCONNECTED","DÉCONNECTÉ"), color = if (connected) Color(0xFF22D3A6) else Color(0xFFFFC857), fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                Text(if (connected) label("تم تأكيد جلسة VPN","VPN session is established","Session VPN établie") else label("اختر ملف اتصال صالحاً ثم اضغط START","Select a valid VPN profile, then press START","Choisissez un profil valide puis appuyez sur START"), color = Color(0xFF9FB3C8), fontSize = 12.sp)
                                Spacer(Modifier.height(6.dp))
                                Text(if (profileName.isNotBlank()) "$profileType • $profileName" else label("لا يوجد ملف اتصال محدد","No VPN profile selected","Aucun profil VPN sélectionné"), color = Color.White, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Card(Modifier.fillMaxWidth().clickable { showCountries = true }, colors = CardDefaults.cardColors(containerColor = Color(0xCC14263A))) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(selectedCountry.flag, fontSize = 28.sp); Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(label("الدولة المختارة","Selected location","Emplacement choisi"), color = Color(0xFF9FB3C8), fontSize = 11.sp)
                                    Text(when(language) { "ar" -> selectedCountry.ar; "fr" -> selectedCountry.fr; else -> selectedCountry.en }, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                Text(label("تغيير","CHANGE","MODIFIER"), color = Color(0xFF22D3A6))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { if (connected) stopTunnel() else requestStart() }, Modifier.fillMaxWidth().height(56.dp), enabled = !connecting, colors = ButtonDefaults.buttonColors(containerColor = if (connected) Color(0xFFB45309) else Color(0xFF22D3A6))) {
                            if (connecting) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF041A1A), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(if (connecting) label("جارٍ الاتصال...","CONNECTING...","CONNEXION...") else if (connected) label("إيقاف الاتصال","STOP VPN","ARRÊTER VPN") else "START VPN", color = Color(0xFF041A1A), fontWeight = FontWeight.Black)
                        }
                        if (connecting) {
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF173B4B)), shape = RoundedCornerShape(12.dp)) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF22D3A6), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Text(label("جارٍ إنشاء اتصال آمن...","Establishing secure connection...","Établissement de la connexion sécurisée..."), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = Color(0xFF22D3A6))
                                    Text(label("قد يستغرق الاتصال بعض الوقت. ستظهر رسالة نجاح أو سبب الفشل هنا.","This may take a little while. A success message or failure reason will appear here.","Cela peut prendre un moment. Le succès ou la raison de l’échec apparaîtra ici."), color = Color(0xFFB8C9D9), fontSize = 10.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { page = 1 }, Modifier.fillMaxWidth().height(48.dp)) {
                            Text(label("إعداد / استيراد ملف VPN","SET UP / IMPORT VPN PROFILE","CONFIGURER / IMPORTER UN PROFIL"))
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { page = 2 }, Modifier.fillMaxWidth().height(50.dp)) {
                            Text(label("إعداد البروكسي","PROXY SETTINGS","PARAMÈTRES PROXY"))
                        }
                    }
                    1 -> {
                        Text(label("ملفات VPN","VPN profiles","Profils VPN"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xCC14263A))) {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text(label("استيراد ملف اتصال","Import a connection profile","Importer un profil de connexion"), color = Color.White, fontWeight = FontWeight.Bold)
                                Text("WireGuard (.conf) • SoftEther (CFG) • OpenVPN (.ovpn)", color = Color(0xFF9FB3C8), fontSize = 12.sp)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { picker.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) {
                                    Text(label("اختيار ملف من الجهاز","CHOOSE FILE","CHOISIR UN FICHIER"))
                                }
                                if (profileName.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Text("$profileType • $profileName", color = Color(0xFF22D3A6), fontWeight = FontWeight.SemiBold)
                                    Text(label("محفوظ بتشفير محلي","Stored with local encryption","Enregistré avec chiffrement local"), color = Color(0xFF9FB3C8), fontSize = 11.sp)
                                }
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { if (connected) stopTunnel() else requestStart() }, Modifier.fillMaxWidth(), enabled = !connecting) {
                                    Text(if (connecting) label("جارٍ الاتصال...","CONNECTING...","CONNEXION...") else if (connected) label("إيقاف VPN","STOP VPN","ARRÊTER VPN") else "START")
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(label("ملاحظة","Important","Important"), color = Color(0xFFFFC857), fontWeight = FontWeight.Bold)
                        Text(label("يدعم هذا الإصدار تشغيل ملفات WireGuard وSoftEther CFG. ملفات OpenVPN تُحفظ فقط ولا يمكن تشغيلها بعد. بدء النفق وحده لا يثبت مرور الإنترنت عبر الخادم؛ راقب حالة الاتصال.","This build can run WireGuard and SoftEther CFG profiles. OpenVPN files are stored only and cannot be started yet. Starting a tunnel alone does not prove internet traffic passes; check the connection status.","Cette version peut lancer des profils WireGuard et SoftEther CFG. Les profils OpenVPN sont seulement enregistrés. Le démarrage seul ne prouve pas que le trafic Internet passe ; vérifiez le statut."),
                            color = Color(0xFF9FB3C8), fontSize = 12.sp)
                    }
                    2 -> {
                        Text(label("إعداد Proxyline","Proxyline settings","Paramètres Proxyline"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xCC14263A))) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(label("نوع البروكسي","Proxy type","Type de proxy"), color = Color(0xFF9FB3C8), fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = protocol == "SOCKS5", onClick = { protocol = "SOCKS5" }, label = { Text("SOCKS5") })
                                    FilterChip(selected = protocol == "HTTP", onClick = { protocol = "HTTP" }, label = { Text("HTTP(S)") })
                                }
                                OutlinedTextField(host, { host = it }, Modifier.fillMaxWidth(), label = { Text(label("عنوان الخادم","Host / IP","Hôte / IP")) }, singleLine = true)
                                OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, Modifier.fillMaxWidth(), label = { Text(label("المنفذ","Port","Port")) }, singleLine = true)
                                OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), label = { Text(label("اسم المستخدم (اختياري)","Username (optional)","Nom d’utilisateur (facultatif)")) }, singleLine = true)
                                OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text(label("كلمة المرور (اختياري)","Password (optional)","Mot de passe (facultatif)")) }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = {
                                    val p = port.toIntOrNull()
                                    if (host.isBlank() || p == null || p !in 1..65535) notice = "أدخل عنوان خادم ومنفذاً صحيحاً."
                                    else {
                                        val payload = listOf(protocol, host.trim(), port, username, password).joinToString("\n")
                                        SecureVault.write(context, "proxy", payload)
                                        proxySaved = true
                                        notice = "تم حفظ إعداد البروكسي مشفراً. لم يتم اختبار الاتصال بعد."
                                    }
                                }, Modifier.fillMaxWidth()) { Text(label("حفظ الإعدادات بأمان","SAVE SECURELY","ENREGISTRER EN SÉCURITÉ")) }
                                if (proxySaved) Text(label("توجد إعدادات بروكسي محفوظة على الجهاز","A proxy profile is saved on this device","Un profil proxy est enregistré sur cet appareil"), color = Color(0xFF22D3A6), fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(label("لا تدخل بيانات اشتراكك إلا في التطبيق وعلى جهازك. يلزم محرك نفق متوافق لاستخدام البروكسي على مستوى الجهاز بالكامل.","Enter provider credentials only on your own device. A compatible tunnel engine is required to route all device traffic through a proxy.","Saisissez vos identifiants uniquement sur votre appareil. Un moteur compatible est nécessaire pour acheminer tout le trafic."), color = Color(0xFF9FB3C8), fontSize = 12.sp)
                    }
                    else -> {
                        VpnGateScreen(language = language) { name, config ->
                            SecureVault.write(context, "vpn_config", config)
                            SecureVault.write(context, "profile_name", name)
                            SecureVault.write(context, "profile_type", "VPN Gate OpenVPN")
                            profileName = name
                            profileType = "VPN Gate OpenVPN"
                            notice = "تم استيراد إعداد VPN Gate وحفظه مشفراً. يلزم دمج محرك OpenVPN واختباره قبل الاتصال."
                            page = 1
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xAA102033)), shape = RoundedCornerShape(12.dp)) {
                    Text(notice, Modifier.fillMaxWidth().padding(12.dp), color = Color(0xFFB8C9D9), fontSize = 11.sp)
                }
                Spacer(Modifier.weight(1f))
                Text("IZONE VPN • v1.4 • WireGuard + SoftEther", Modifier.align(Alignment.CenterHorizontally), color = Color(0xFF53677D), fontSize = 10.sp)
            }
            if (showCountries) AlertDialog(
                onDismissRequest = { showCountries = false },
                containerColor = Color(0xFF102033),
                title = { Text(label("اختر الدولة","Choose location","Choisir un pays"), color = Color.White) },
                text = { LazyColumn(Modifier.heightIn(max = 400.dp)) { items(countries) { c ->
                    Row(Modifier.fillMaxWidth().clickable { selectedCountry = c; showCountries = false }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(c.flag, fontSize = 24.sp); Spacer(Modifier.width(12.dp))
                        Text(when(language) { "ar" -> c.ar; "fr" -> c.fr; else -> c.en }, color = Color.White)
                    }
                } } },
                confirmButton = { TextButton(onClick = { showCountries = false }) { Text("OK") } }
            )
            if (showLanguage) AlertDialog(
                onDismissRequest = { showLanguage = false },
                containerColor = Color(0xFF102033),
                title = { Text("Language / اللغة / Langue", color = Color.White) },
                text = { Column { listOf("ar" to "العربية", "fr" to "Français", "en" to "English").forEach { (code, name) ->
                    TextButton(onClick = { language = code; showLanguage = false }) { Text(name, color = Color.White) }
                } } },
                confirmButton = { TextButton(onClick = { showLanguage = false }) { Text("OK") } }
            )
        }
    }
}
