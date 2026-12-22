package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BlushBackground
import com.example.ui.theme.BlushContainer
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlumInkText
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.RoseGoldAccent
import com.example.ui.theme.SoftRosePrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreenOverlay(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(dampingRatio = 0.72f)) }
        launch { alpha.animateTo(1f, tween(450)) }
        delay(900)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFFCFC), Color(0xFFFDF0F2), Color(0xFFF9E4E9))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(126.dp),
                shape = CircleShape,
                color = Color(0xFFFDF0F2),
                border = BorderStroke(2.dp, RoseGoldAccent.copy(alpha = 0.55f)),
                shadowElevation = 6.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.cafe_bliss_logo),
                    contentDescription = "Cafe Bliss Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Cafe Bliss",
                style = MaterialTheme.typography.displayLarge,
                color = PlumInkText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "PREMIUM CAFE MANAGER",
                style = MaterialTheme.typography.labelSmall,
                color = SoftRosePrimary
            )
        }
    }
}

@Composable
fun PinLockScreen(
    cafeName: String,
    verifyPin: suspend (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun submit(digit: String) {
        if (entered.length >= 4) return
        errorMsg = null
        entered += digit
        if (entered.length == 4) {
            scope.launch {
                if (verifyPin(entered)) {
                    onUnlocked()
                } else {
                    errorMsg = "Incorrect PIN. Please try again."
                    delay(180)
                    entered = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BlushBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(BlushContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, "Locked", tint = SoftRosePrimary, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(cafeName, style = MaterialTheme.typography.headlineLarge, color = PlumInkText, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Enter your 4-digit security PIN", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                repeat(4) { i ->
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (i < entered.length) SoftRosePrimary else MaterialTheme.colorScheme.outline)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            AnimatedContent(targetState = errorMsg, label = "pin_err") { err ->
                Text(err ?: " ", style = MaterialTheme.typography.bodySmall, color = RoseExpense)
            }
            Spacer(modifier = Modifier.height(20.dp))
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "⌫")).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                    row.forEach { key ->
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .testTag("pin_key_$key")
                                .clickable {
                                    when (key) {
                                        "C" -> { entered = ""; errorMsg = null }
                                        "⌫" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        else -> submit(key)
                                    }
                                },
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shadowElevation = 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "⌫") Icon(Icons.AutoMirrored.Filled.Backspace, "Backspace", tint = PlumInkText)
                                else Text(
                                    key,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold),
                                    color = PlumInkText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
