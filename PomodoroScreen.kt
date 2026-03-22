package com.focusapp.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel

// Temporary Colors for Premium Dark Theme 
// (We will move these to a proper Theme.kt later)
val DarkBackground = Color(0xFF1E1E2E)
val PrimaryAccent = Color(0xFFF38BA8) // Soft Coral/Pink
val SecondaryAccent = Color(0xFF89B4FA) // Soft Blue
val TextPrimary = Color(0xFFCDD6F4)
val SurfaceColor = Color(0xFF313244)

@Composable
fun PomodoroScreen(viewModel: PomodoroViewModel = viewModel()) {
    val context = LocalContext.current
    // Collecting State
    val timeLeftMs by viewModel.timeLeftMs.collectAsState()
    val timerState by viewModel.timerState.collectAsState()
    val sessionType by viewModel.sessionType.collectAsState()
    val studyStreak by viewModel.studyStreak.collectAsState()
    val productivityScore by viewModel.productivityScore.collectAsState()

    // Determine current color accents based on session type
    val accentColor = if (sessionType == SessionType.FOCUS) PrimaryAccent else SecondaryAccent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Header: Gamification Stats
        GamificationHeader(studyStreak, productivityScore)

        Spacer(modifier = Modifier.weight(1f))

        // Session Indicator
        Text(
            text = if (sessionType == SessionType.FOCUS) "Focus Session" else "Short Break",
            color = accentColor,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Timer Display
        Box(
            modifier = Modifier
                .size(280.dp)
                .clip(CircleShape)
                .background(SurfaceColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = viewModel.formatTime(timeLeftMs),
                fontSize = 64.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(48.dp))

        // Controls
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // STOP Button
            Button(
                onClick = { viewModel.stopTimer(context) },
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(56.dp).width(100.dp)
            ) {
                Text("Reset", color = TextPrimary, fontSize = 16.sp)
            }

            // PLAY/PAUSE Button
            val isRunning = timerState == TimerState.RUNNING
            Button(
                onClick = { viewModel.toggleTimer(context) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(56.dp).width(120.dp)
            ) {
                Text(
                    text = if (isRunning) "Pause" else "Start", 
                    color = DarkBackground, 
                    fontSize = 18.sp, 
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        
        // Premium Banner placeholder
        PremiumAdBanner()
        
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun GamificationHeader(streak: Int, score: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceColor)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🔥 Streak", color = TextPrimary.copy(alpha = 0.7f), fontSize = 14.sp)
            Text(text = "$streak", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("💎 Score", color = TextPrimary.copy(alpha = 0.7f), fontSize = 14.sp)
            Text(text = "$score", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun PremiumAdBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFFD700).copy(alpha = 0.15f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "✨ Upgrade to Premium (₹99/mo) for custom themes and advanced stats!",
            color = Color(0xFFFFD700),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}
