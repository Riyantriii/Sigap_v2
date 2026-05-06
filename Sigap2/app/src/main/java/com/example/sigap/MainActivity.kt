package com.example.sigap

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.sigap.ui.theme.SigapTheme
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URLEncoder

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SigapTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    EmergencyScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun EmergencyScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isEmergencyActive by remember { mutableStateOf(false) }
    var isConfirmed by remember { mutableStateOf(false) }
    
    // Daftar Nomor Admin
    val adminNumbers = listOf("6285283378536")

    // Launcher untuk mengaktifkan GPS Settings
    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            adminNumbers.forEach { sendEmergencyWhatsApp(context, it) }
            scope.launch {
                delay(5000)
                isConfirmed = true
            }
        } else {
            Toast.makeText(context, "GPS harus aktif untuk mengirim lokasi", Toast.LENGTH_SHORT).show()
            isEmergencyActive = false
        }
    }

    // Launcher untuk Request Permission Lokasi
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            checkGpsSettings(context, onEnabled = {
                adminNumbers.forEach { sendEmergencyWhatsApp(context, it) }
                scope.launch {
                    delay(5000)
                    isConfirmed = true
                }
            }, onDisabled = { intentSender ->
                settingsLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            })
        } else {
            Toast.makeText(context, "Izin lokasi diperlukan untuk fitur ini", Toast.LENGTH_SHORT).show()
            isEmergencyActive = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "BlinkTransition")
    
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isEmergencyActive || isConfirmed) 0.3f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "BlinkAnimation"
    )

    val glowRadius by infiniteTransition.animateFloat(
        initialValue = 10f,
        targetValue = if (isEmergencyActive || isConfirmed) 40f else 20f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isEmergencyActive || isConfirmed) 500 else 1000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlowAnimation"
    )

    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ScaleAnimation"
    )

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // Image Background
        Image(
            painter = painterResource(id = R.drawable.background_sigap),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // LOGO Antam di bagian atas
        Image(
            painter = painterResource(id = R.drawable.logoantam),
            contentDescription = "Logo Antam",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp)
                .size(220.dp)
        )

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(250.dp)
                    .drawBehind {
                        val pulseColor = if (isConfirmed) Color.Green else Color.Red
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    pulseColor.copy(alpha = 0.6f * (if (isEmergencyActive) alpha else 1f)),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension / 2 + glowRadius.dp.toPx()
                        )
                    }
            ) {
                // Tombol Bulat
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = if (isConfirmed) 
                                    listOf(Color(0xFF4CAF50), Color(0xFF2E7D32)) 
                                else 
                                    listOf(Color(0xFFFF3131), Color(0xFF8B0000))
                            )
                        )
                        .border(2.dp, (if (isConfirmed) Color.Green else Color.Red).copy(alpha = 0.5f), CircleShape)
                        .clickable {
                            if (!isConfirmed && !isEmergencyActive) {
                                isEmergencyActive = true
                                checkPermissions(context, onGranted = {
                                    checkGpsSettings(context, onEnabled = {
                                        adminNumbers.forEach { sendEmergencyWhatsApp(context, it) }
                                        scope.launch {
                                            delay(5000)
                                            isConfirmed = true
                                        }
                                    }, onDisabled = { intentSender ->
                                        settingsLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                                    })
                                }, onDenied = {
                                    locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                })
                            }
                        }
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isConfirmed) "TERKIRIM" 
                               else if (isEmergencyActive) "MENGIRIM..." 
                               else stringResource(R.string.btn_emergency),
                        color = Color.White.copy(alpha = if (isEmergencyActive) alpha else 1f),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isConfirmed) "LAPORAN DITERIMA, TIM K3 SEGERA DATANG" 
                       else if (isEmergencyActive) "MENGIRIM SINYAL DARURAT..."
                       else stringResource(R.string.msg_instruction).uppercase(),
                fontSize = 14.sp,
                color = if (isConfirmed) Color(0xFF2E7D32) else Color.Black,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
                letterSpacing = 1.sp
            )

            if (isEmergencyActive && !isConfirmed) {
                Text(
                    text = "MOHON TUNGGU...",
                    color = Color.Red,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private fun checkPermissions(
    context: Context,
    onGranted: () -> Unit,
    onDenied: () -> Unit
) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
        onGranted()
    } else {
        onDenied()
    }
}

private fun checkGpsSettings(
    context: Context,
    onEnabled: () -> Unit,
    onDisabled: (android.content.IntentSender) -> Unit
) {
    val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000).build()
    val builder = LocationSettingsRequest.Builder().addLocationRequest(locationRequest)
    val client = LocationServices.getSettingsClient(context)
    val task = client.checkLocationSettings(builder.build())

    task.addOnSuccessListener {
        onEnabled()
    }

    task.addOnFailureListener { exception ->
        if (exception is ResolvableApiException) {
            try {
                onDisabled(exception.resolution.intentSender)
            } catch (sendEx: Exception) {
            }
        } else {
            Toast.makeText(context, "Sensor GPS tidak ditemukan", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun sendEmergencyWhatsApp(context: Context, phoneNumber: String) {
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    try {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            val locationMsg = if (location != null) {
                "\n\nLokasi saya: https://www.google.com/maps?q=${location.latitude},${location.longitude}"
            } else {
                "\n\n(Lokasi tidak ditemukan, pastikan GPS aktif)"
            }

            val message = "DARURAT! Saya memerlukan bantuan dari tim K3 segera.$locationMsg"
            
            try {
                val url = "https://api.whatsapp.com/send?phone=$phoneNumber&text=" + URLEncoder.encode(message, "UTF-8")
                val i = Intent(Intent.ACTION_VIEW)
                i.setPackage("com.whatsapp")
                i.data = Uri.parse(url)
                context.startActivity(i)
            } catch (e: Exception) {
                Toast.makeText(context, "WhatsApp tidak terinstal", Toast.LENGTH_SHORT).show()
            }
        }
    } catch (e: SecurityException) {
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun EmergencyScreenPreview() {
    SigapTheme {
        EmergencyScreen()
    }
}