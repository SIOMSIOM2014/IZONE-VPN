package com.izone.vpn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

private data class Country(val flag: String, val name: String, val detail: String)
private val countries = listOf(
    Country("🇲🇦", "Morocco", "Server configuration required"),
    Country("🇩🇪", "Germany", "Server configuration required"),
    Country("🇫🇷", "France", "Server configuration required"),
    Country("🇳🇱", "Netherlands", "Server configuration required"),
    Country("🇬🇧", "United Kingdom", "Server configuration required"),
    Country("🇺🇸", "United States", "Server configuration required"),
    Country("🇨🇦", "Canada", "Server configuration required"),
    Country("🇹🇷", "Turkey", "Server configuration required")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { IzoneApp() }
    }
}

@Composable
private fun IzoneApp() {
    var selected by remember { mutableStateOf(countries.first()) }
    var showServers by remember { mutableStateOf(false) }
    val bg = Color(0xFF07111F)
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF22D3A6),
        background = bg,
        surface = Color(0xFF111F31)
    )) {
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF102A43), bg, Color(0xFF050A12)))
        )) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("IZONE", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    Text(" VPN", color = Color(0xFF22D3A6), fontSize = 25.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.weight(1f))
                    Text("SECURE VPN", color = Color(0xFF9FB3C8), fontSize = 11.sp)
                }
                Spacer(Modifier.height(38.dp))
                Text("Your private connection", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Choose a location to prepare your connection", color = Color(0xFF9FB3C8), fontSize = 13.sp)
                Spacer(Modifier.height(30.dp))
                Box(
                    Modifier.size(190.dp).background(Color(0xFF102D3A), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(150.dp).background(Color(0xFF174B4B), CircleShape), contentAlignment = Alignment.Center) {
                        Text("◉", color = Color(0xFF22D3A6), fontSize = 68.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("NOT CONNECTED", color = Color(0xFFFFC857), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(22.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { showServers = true },
                    colors = CardDefaults.cardColors(containerColor = Color(0xCC14263A)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(selected.flag, fontSize = 30.sp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Selected location", color = Color(0xFF9FB3C8), fontSize = 11.sp)
                            Text(selected.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("CHANGE  ›", color = Color(0xFF22D3A6), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { showServers = true },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22D3A6)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("CHOOSE SERVER", color = Color(0xFF041A1A), fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.weight(1f))
                Text("Server profiles will be activated after secure configuration is added.",
                    color = Color(0xFF8296AA), fontSize = 11.sp)
                Text("IZONE VPN  •  Version 1.0", color = Color(0xFF53677D), fontSize = 10.sp)
            }
            if (showServers) {
                AlertDialog(
                    onDismissRequest = { showServers = false },
                    containerColor = Color(0xFF102033),
                    title = { Text("Select location", color = Color.White) },
                    text = {
                        LazyColumn(Modifier.heightIn(max = 420.dp)) {
                            items(countries) { country ->
                                Row(
                                    Modifier.fillMaxWidth().clickable {
                                        selected = country
                                        showServers = false
                                    }.padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(country.flag, fontSize = 25.sp)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(country.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text(country.detail, color = Color(0xFF91A4B8), fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showServers = false }) {
                            Text("CLOSE", color = Color(0xFF22D3A6))
                        }
                    }
                )
            }
        }
    }
}
