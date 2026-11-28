package com.izone.vpn

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.concurrent.Executors
import java.util.Locale

@Composable
fun VpnGateScreen(language: String, onImported: (String, String) -> Unit) {
    val executor = remember { Executors.newSingleThreadExecutor() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var servers by remember { mutableStateOf(emptyList<VpnGateServer>()) }
    var selectedHost by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }

    fun label(ar: String, en: String, fr: String) = when (language) {
        "ar" -> ar
        "fr" -> fr
        else -> en
    }

    fun refresh() {
        loading = true
        error = ""
        executor.execute {
            val result = runCatching { VpnGateRepository.fetchServers() }
            mainHandler.post {
                result.onSuccess {
                    servers = it
                    if (selectedHost !in it.map(VpnGateServer::host)) selectedHost = ""
                    if (it.isEmpty()) error = label("لم تصل خوادم من المصدر حالياً.", "No servers were returned by the source.", "Aucun serveur reçu de la source.")
                }.onFailure {
                    error = label("تعذر تحميل قائمة VPN Gate. تحقق من الإنترنت وحاول مجدداً.", "Could not load VPN Gate. Check your internet connection and retry.", "Impossible de charger VPN Gate. Vérifiez Internet et réessayez.")
                }
                loading = false
            }
        }
    }

    DisposableEffect(Unit) {
        refresh()
        onDispose { executor.shutdownNow() }
    }

    val filtered = servers.filter {
        it.country.contains(search, ignoreCase = true) ||
            it.ip.contains(search, ignoreCase = true) ||
            it.host.contains(search, ignoreCase = true)
    }
    val selected = servers.firstOrNull { it.host == selectedHost }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label("خوادم VPN Gate العامة", "VPN Gate public servers", "Serveurs publics VPN Gate"), color = Color.White, fontSize = 18.sp)
                Text(label("قائمة مباشرة من المصدر الرسمي", "Live directory from the official source", "Liste en direct depuis la source officielle"), color = Color(0xFF9FB3C8), fontSize = 11.sp)
            }
            TextButton(onClick = { refresh() }, enabled = !loading) {
                Text(label("تحديث", "Refresh", "Actualiser"), color = Color(0xFF22D3A6))
            }
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(label("ابحث بالدولة أو IP", "Search country or IP", "Rechercher pays ou IP")) }
        )
        if (loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = Color(0xFF22D3A6))
        } else {
            Text(label(servers.size.toString() + " خادماً في آخر تحديث", servers.size.toString() + " servers in the latest response", servers.size.toString() + " serveurs dans la dernière réponse"), color = Color(0xFF9FB3C8), fontSize = 11.sp)
        }
        if (error.isNotBlank()) Text(error, color = Color(0xFFFFC857), fontSize = 12.sp)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.host }) { server ->
                val isSelected = selectedHost == server.host
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selectedHost = server.host },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isSelected) Color(0xFF174B4B) else Color(0xCC14263A))
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(server.country, color = Color.White, modifier = Modifier.weight(1f))
                            if (isSelected) Text(label("محدد", "Selected", "Sélectionné"), color = Color(0xFF22D3A6), fontSize = 10.sp)
                        }
                        Text(server.ip + " • " + server.host, color = Color(0xFF9FB3C8), fontSize = 10.sp)
                        Spacer(Modifier.height(5.dp))
                        val ping = if (server.pingMs >= 0) server.pingMs.toString() + " ms" else "—"
                        val speed = String.format(Locale.US, "%.1f", server.speedMbps)
                        Text(
                            label(
                                "الجلسات: " + server.sessions + " • Ping: " + ping + " • السرعة المعلنة: " + speed + " Mbps",
                                "Sessions: " + server.sessions + " • Ping: " + ping + " • Reported speed: " + speed + " Mbps",
                                "Sessions: " + server.sessions + " • Ping: " + ping + " • Débit annoncé: " + speed + " Mbps"
                            ),
                            color = Color(0xFFB8C9D9), fontSize = 10.sp
                        )
                    }
                }
            }
        }
        Button(onClick = { selected?.let { onImported(it.host, it.config) } }, enabled = selected != null, modifier = Modifier.fillMaxWidth()) {
            Text(label("استيراد إعداد الخادم المحدد", "Import selected server profile", "Importer le profil sélectionné"))
        }
        Text(
            label(
                "هذه خوادم تطوعية عامة وقد تتوقف أو تتغير. أرقام السرعة والـ Ping من المصدر وليست اختباراً من جهازك. استيراد الإعداد لا يعني أن الاتصال أصبح نشطاً.",
                "These are volunteer-operated public relays and may change or go offline. Speed and ping are source-reported, not measured by this device. Importing a profile does not establish a VPN connection.",
                "Ces relais publics bénévoles peuvent changer ou être indisponibles. Le débit et le ping viennent de la source, pas d'un test local. L'importation ne crée pas une connexion VPN."
            ),
            color = Color(0xFF9FB3C8), fontSize = 10.sp
        )
    }
}
