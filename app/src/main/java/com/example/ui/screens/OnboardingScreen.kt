package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LEVEL_YEAR_2
import com.example.data.LEVEL_YEAR_3
import com.example.ui.components.HubPill
import com.example.ui.components.PillTone
import com.example.ui.theme.HubTheme

@Composable
fun OnboardingScreen(
    initialLevel: String,
    onContinue: (String) -> Unit
) {
    val p = HubTheme.palette
    var selected by remember {
        mutableStateOf(if (initialLevel == LEVEL_YEAR_2 || initialLevel == LEVEL_YEAR_3) initialLevel else LEVEL_YEAR_3)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = p.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, p.border, RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_hero_heart),
                    contentDescription = "MEDHUB",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x330B0B0F),
                                1f to Color(0xEB0B0B0F)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    HubPill("MEDHUB · CBU-SOM", PillTone.ACCENT)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Personalise Your Medical Study Hub",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 25.sp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Select your current academic level",
                color = p.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your dashboard, courses, semesters, flashcards, and performance analytics will automatically focus on your year.",
                color = p.textMuted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            LevelChoiceCard(
                title = "Second Year Medicine",
                subtitle = "CBU New Curriculum",
                details = "Semester 1 & 2 · MBS 211–232 & MPS 241–242 (8 core courses)",
                selected = selected == LEVEL_YEAR_2,
                icon = Icons.Default.School,
                testTag = "onboard_select_y2",
                onClick = { selected = LEVEL_YEAR_2 }
            )

            Spacer(Modifier.height(12.dp))

            LevelChoiceCard(
                title = "Third Year Medicine",
                subtitle = "CBU Old Curriculum — Applied Medical Sciences",
                details = "Semester 1 & 2 · MBS 300–340 & MCS 300–310 (7 official courses / 10 tracks)",
                selected = selected == LEVEL_YEAR_3,
                icon = Icons.Default.MedicalServices,
                testTag = "onboard_select_y3",
                onClick = { selected = LEVEL_YEAR_3 }
            )

            Spacer(Modifier.height(22.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = p.card,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "You can switch academic levels anytime in Settings → Profile without losing your saved documents, flashcards, notes, or performance history.",
                    color = p.textMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(22.dp))

            Button(
                onClick = { onContinue(selected) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accentStrong,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("onboard_continue_btn")
            ) {
                Text(
                    text = "Continue into MEDHUB",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LevelChoiceCard(
    title: String,
    subtitle: String,
    details: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val p = HubTheme.palette
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) p.accentSoft else p.card,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) p.accent else p.border)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (selected) p.accentStrong else p.bgElev)
                    .border(1.dp, if (selected) p.accent else p.border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else p.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = p.accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(details, color = p.textMuted, fontSize = 11.5.sp, lineHeight = 16.sp)
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = p.accent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
