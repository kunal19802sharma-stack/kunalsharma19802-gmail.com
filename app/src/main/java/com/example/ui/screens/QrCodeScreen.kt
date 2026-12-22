package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.db.CafeProfileEntity
import com.example.ui.components.BlissTopBar
import com.example.ui.components.CafeLogoBadge
import com.example.ui.components.RoseNoticeBanner
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlumInkText
import com.example.util.FormatUtils
import com.example.util.QrCodeGenerator
import com.example.util.ReportExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun QrCodeScreen(
    profile: CafeProfileEntity,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var qrMode by remember { mutableIntStateOf(0) } // 0 = Dynamic Amount, 1 = Reusable Merchant
    var upiIdInput by remember(profile.upiId) { mutableStateOf(profile.upiId) }
    var amountInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("Cafe Bliss Payment") }

    val activeUpi = upiIdInput.trim()
    val parsedAmount = if (qrMode == 0) amountInput.toDoubleOrNull()?.takeIf { it > 0 } else null

    val qrBitmap: Bitmap? = remember(activeUpi, profile.cafeName, parsedAmount, noteInput, qrMode) {
        if (activeUpi.isBlank() || !activeUpi.contains("@")) null
        else runCatching {
            val uri = QrCodeGenerator.buildUpiUri(activeUpi, profile.cafeName, parsedAmount, noteInput)
            QrCodeGenerator.generateQrBitmap(uri, sizePx = 640)
        }.getOrNull()
    }

    val savePngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val qr = qrBitmap ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val logo = ReportExportManager.loadLogoBitmap(context, profile.logoUri)
                        val poster = QrCodeGenerator.generateBrandedQrPoster(
                            profile.cafeName,
                            activeUpi,
                            qr,
                            parsedAmount?.let { FormatUtils.formatCurrency(it, profile.currencySymbol) },
                            logo
                        )
                        context.contentResolver.openOutputStream(uri)?.use { poster.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    }.isSuccess
                }
                onShowMessage(if (ok) "QR standee PNG saved" else "Failed to save QR image")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BlissTopBar("UPI QR Code", "Generate, download, print & share", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = qrMode == 0, onClick = { qrMode = 0 }, label = { Text("Fixed / Dynamic Amount") })
                    FilterChip(selected = qrMode == 1, onClick = { qrMode = 1 }, label = { Text("Reusable Merchant QR") })
                }
            }

            item {
                OutlinedTextField(
                    value = upiIdInput,
                    onValueChange = { upiIdInput = it },
                    label = { Text("Cafe UPI ID (e.g. cafebliss@upi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("qr_upi_input")
                )
            }

            if (qrMode == 0) {
                item {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Amount (${profile.currencySymbol})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("qr_amount_input")
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Payment Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Branded QR Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CafeLogoBadge(logoUri = profile.logoUri, size = 56.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(profile.cafeName, style = MaterialTheme.typography.headlineLarge, color = PlumInkText)
                        Text("Scan & Pay with any UPI App", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))

                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Scannable UPI QR Code",
                                modifier = Modifier.size(220.dp)
                            )
                        } else {
                            Column(
                                modifier = Modifier.size(200.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.QrCode2, "QR placeholder", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(64.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Enter a valid UPI ID (example@bank) to generate your scannable QR code.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (parsedAmount != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                FormatUtils.formatCurrency(parsedAmount, profile.currencySymbol),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (activeUpi.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("UPI ID: $activeUpi", style = MaterialTheme.typography.labelSmall, color = PlumInkText)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Google Pay • PhonePe • Paytm • BHIM", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (qrBitmap != null) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { savePngLauncher.launch("CafeBliss_UPI_QR.png") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val poster = withContext(Dispatchers.IO) {
                                        val logo = ReportExportManager.loadLogoBitmap(context, profile.logoUri)
                                        QrCodeGenerator.generateBrandedQrPoster(profile.cafeName, activeUpi, qrBitmap, parsedAmount?.let { FormatUtils.formatCurrency(it, profile.currencySymbol) }, logo)
                                    }
                                    ReportExportManager.printBitmapAsPdf(context, poster, "CafeBliss_QR")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val file = withContext(Dispatchers.IO) {
                                        val logo = ReportExportManager.loadLogoBitmap(context, profile.logoUri)
                                        val poster = QrCodeGenerator.generateBrandedQrPoster(profile.cafeName, activeUpi, qrBitmap, parsedAmount?.let { FormatUtils.formatCurrency(it, profile.currencySymbol) }, logo)
                                        ReportExportManager.savePosterPng(context, poster, "CafeBliss_UPI_QR.png")
                                    }
                                    ReportExportManager.shareFile(context, file, "image/png", "Share Cafe Bliss UPI QR")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }

            item {
                RoseNoticeBanner("Note: Static/direct UPI QR codes send money straight to your UPI ID. Automatic live payment detection inside Cafe Bliss requires connecting a verified payment gateway (Razorpay, Cashfree, or PhonePe) with server-side webhooks in Live Payments → Gateway Setup.")
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
