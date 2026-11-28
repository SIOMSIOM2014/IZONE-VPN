package com.izone.vpn

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext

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

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "VPN profile"
                val isWg = text.contains("[Interface]") && text.contains("[Peer]")
                val isOvpn = text.contains("client") || text.contains("remote ")
                if (text.isBlank() || (!isWg && !isOvpn)) {
                    notice = "الملف غير معروف. اختر ملف WireGuard أو OpenVPN صالحاً."
                } else {
                    SecureVault.write(context, "vpn_config", text)
                    SecureVault.write(context, "profile_name", name)
                    SecureVault.write(context, "profile_type", if (isWg) "WireGuard" else "OpenVPN")
                    profileName = name
                    profileType = if (isWg) "WireGuard" else "OpenVPN"
                    notice = "تم استيراد الملف وحفظه مشفراً على الجهاز. لم يتم الاتصال بعد."
                }
            } catch (_: Exception) {
                notice = "تعذر قراءة الملف. تحقق من صلاحية الملف وحاول مجدداً."
            }
        }
    }

    val isArabic = language == "ar"
    fun label(ar: String, en: String, fr: String) = when(language) { "ar" -> ar; "fr" -> fr; else -> en }
    val bg = Color(0xFF07111F)
    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF22D3A6), background = bg, surface = Color(0xFF112238))) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF12304A), bg, Color(0xFF050A12))))) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("IZONE", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Text(" VPN", color = Color(0xFF22D3A6), fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { showLanguage = true }) { Text(language.uppercase(), color = Color(0xFF22D3A6)) }
                }
                Text(label("خصوصيتك، اتصالك، تحكمك","Your connection, your control","Votre connexion, votre contrôle"),
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(label("إدارة ملفات VPN والبروكسي في مكان واحد","Manage VPN profiles and proxies in one place","Gérez VPN et proxys au même endroit"),
                    color = Color(0xFF9FB3C8), fontSize = 12.sp)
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
                                Text(label("غير متصل","NOT CONNECTED","NON CONNECTÉ"), color = Color(0xFFFFC857), fontWeight = FontWeight.Bold)
                                Text(label("لم يتم تشغيل نفق VPN بعد","No VPN tunnel is active","Aucun tunnel VPN actif"), color = Color(0xFF9FB3C8), fontSize = 12.sp)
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
                        Button(onClick = { page = 1 }, Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22D3A6))) {
                            Text(label("إعداد اتصال VPN","SET UP VPN","CONFIGURER VPN"), color = Color(0xFF041A1A), fontWeight = FontWeight.Black)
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
                                Text("WireGuard (.conf) • OpenVPN (.ovpn)", color = Color(0xFF9FB3C8), fontSize = 12.sp)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { picker.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) {
                                    Text(label("اختيار ملف من الجهاز","CHOOSE FILE","CHOISIR UN FICHIER"))
                                }
                                if (profileName.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Text("$profileType • $profileName", color = Color(0xFF22D3A6), fontWeight = FontWeight.SemiBold)
                                    Text(label("محفوظ بتشفير محلي","Stored with local encryption","Enregistré avec chiffrement local"), color = Color(0xFF9FB3C8), fontSize = 11.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(label("ملاحظة","Important","Important"), color = Color(0xFFFFC857), fontWeight = FontWeight.Bold)
                        Text(label("هذه النسخة تجهّز استيراد الملفات وحفظها بأمان. محرك النفق والاتصال الفعلي يحتاجان إلى دمج واختبار مستقل قبل إظهار حالة متصل.","This build prepares secure profile import and storage. A compatible tunnel engine must be integrated and tested before real connection can be enabled.","Cette version prépare l’import et le stockage sécurisé. Un moteur de tunnel compatible doit être intégré et testé avant d’activer une vraie connexion."),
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
                                OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text(label("كلمة المرور (اختياري)","Password (optional)","Mot de passe (facultatif)")) }, singleLine = true)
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
                Text("IZONE VPN • v1.2 • Secure profile manager", Modifier.align(Alignment.CenterHorizontally), color = Color(0xFF53677D), fontSize = 10.sp)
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
