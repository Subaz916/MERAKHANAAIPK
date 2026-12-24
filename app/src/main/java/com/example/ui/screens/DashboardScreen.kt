package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FoodDiaryEntry
import com.example.data.UserProfile
import com.example.data.sumTotals
import com.example.ui.components.CalorieRing
import com.example.ui.components.MacroBentoBlock
import com.example.ui.components.MeraKhanaBrandHeader
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LimeBorder
import com.example.ui.theme.LimeTint
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroCarbsBorder
import com.example.ui.theme.MacroCarbsSoft
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroFatBorder
import com.example.ui.theme.MacroFatSoft
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.MacroProteinBorder
import com.example.ui.theme.MacroProteinSoft
import com.example.ui.theme.WaterBlue
import com.example.ui.theme.WaterBlueBorder
import com.example.ui.theme.WaterBlueSoft
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    todayEntries: List<FoodDiaryEntry>,
    todayWaterMl: Int,
    onOpenScanner: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenWater: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenBmi: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenPlans: () -> Unit,
    onQuickAddWater: () -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    val totals = todayEntries.sumTotals()
    val calTarget = profile?.dailyCalorieTarget ?: 2000
    val protTarget = profile?.dailyProteinTargetG ?: 80
    val carbTarget = profile?.dailyCarbsTargetG ?: 240
    val fatTarget = profile?.dailyFatTargetG ?: 65
    val waterTarget = profile?.dailyWaterTargetMl ?: 2500
    val firstName = profile?.fullName?.substringBefore(" ")?.ifBlank { "Friend" } ?: "Friend"
    val calRemaining = calTarget - totals.calories.roundToInt()
    val waterProgress = (todayWaterMl.toFloat() / waterTarget.coerceAtLeast(1)).coerceIn(0f, 1f)

    val headingColor = if (isDark) Color(0xFFECFDF5) else EmeraldDeep
    val mutedHeadingColor = if (isDark) Color(0xFFB4C5BA) else EmeraldDark.copy(alpha = 0.8f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle Ambient Green Wave Glow at Top Edge
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .align(Alignment.TopCenter)
        ) {
            val wave = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height * 0.42f)
                cubicTo(
                    size.width * 0.72f, size.height * 0.95f,
                    size.width * 0.38f, size.height * 0.12f,
                    0f, size.height * 0.55f
                )
                close()
            }
            drawPath(
                wave,
                brush = Brush.verticalGradient(
                    if (isDark) listOf(Color(0xFF143C24), Color(0xFF0B120E).copy(alpha = 0f))
                    else listOf(Color(0xFFD6F5DE), Color(0xFFEDF9F0).copy(alpha = 0.0f))
                )
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // 1. Brand Header (Apple logo + Mera Khana AI + Bell + Profile)
            item {
                MeraKhanaBrandHeader(
                    onOpenProfile = onOpenProfile,
                    onOpenNotifications = onOpenWater,
                    showUnreadDot = true,
                    profileSolidGreen = false
                )
            }

            // 2. Hero Greeting Banner with Biryani Bowl & Golden Swoop
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = EmeraldDark.copy(alpha = 0.25f),
                            spotColor = EmeraldDark.copy(alpha = 0.25f)
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isDark) listOf(Color(0xFF06401C), Color(0xFF0A6629), Color(0xFF168A3C))
                                else listOf(Color(0xFF0A6629), Color(0xFF009B34), Color(0xFF28C124))
                            )
                        )
                        .clickable(onClick = onOpenPlans)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val swoop = Path().apply {
                            moveTo(size.width * 0.04f, size.height * 0.86f)
                            quadraticTo(size.width * 0.36f, size.height * 0.94f, size.width * 0.64f, size.height * 0.72f)
                        }
                        drawPath(swoop, color = Color(0xFFFACC15), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

                        listOf(
                            Offset(size.width * 0.62f, size.height * 0.28f) to Offset(size.width * 0.59f, size.height * 0.16f),
                            Offset(size.width * 0.60f, size.height * 0.36f) to Offset(size.width * 0.55f, size.height * 0.31f),
                            Offset(size.width * 0.61f, size.height * 0.44f) to Offset(size.width * 0.56f, size.height * 0.46f)
                        ).forEach { (s, e) ->
                            drawLine(color = Color(0xFFFDE047), start = s, end = e, strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 18.dp, top = 12.dp, bottom = 14.dp)
                        ) {
                            Text(
                                text = "Salam, $firstName!",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Track your nutrition, live healthier",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(106.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f))
                                .padding(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_biryani_bowl_1798107856487),
                                contentDescription = "Pakistani biryani meal",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }

            // 3. Elevated Daily Calories Card with Leaf Watermark + Thick Green Ring
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = EmeraldDark.copy(alpha = 0.08f),
                            spotColor = EmeraldDark.copy(alpha = 0.08f)
                        )
                        .clickable(onClick = onOpenDiary)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(158.dp)
                        ) {
                            val softLeaf = if (isDark) Color(0xFF22C55E).copy(alpha = 0.10f)
                            else Color(0xFF9EE5A9).copy(alpha = 0.28f)
                            val accentWave = Path().apply {
                                moveTo(size.width * 0.56f, size.height)
                                quadraticTo(size.width * 0.78f, size.height * 0.65f, size.width, size.height * 0.80f)
                                lineTo(size.width, size.height)
                                close()
                            }
                            drawPath(accentWave, color = softLeaf)
                            drawOval(
                                color = if (isDark) Color(0xFF16A34A).copy(alpha = 0.10f) else Color(0xFFBCEFC2).copy(alpha = 0.25f),
                                topLeft = Offset(size.width * 0.44f, size.height * 0.56f),
                                size = androidx.compose.ui.geometry.Size(34.dp.toPx(), 64.dp.toPx())
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFF97316),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Daily Calories",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = headingColor
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (calRemaining >= 0) "$calRemaining" else "${-calRemaining}",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 42.sp,
                                        letterSpacing = (-1).sp
                                    ),
                                    color = if (calRemaining >= 0) headingColor else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = if (calRemaining >= 0) "kcal remaining" else "kcal over goal",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mutedHeadingColor
                                )
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isDark) Color(0xFF163822) else EmeraldLight,
                                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.2f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.TrackChanges,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF4ADE80) else EmeraldPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Goal: $calTarget kcal",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = headingColor
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            CalorieRing(
                                consumed = totals.calories,
                                target = calTarget,
                                size = 122.dp,
                                strokeWidth = 14.dp
                            )
                        }
                    }
                }
            }

            // 4. 3-Column Soft Pastel Macro Cards (Protein, Carbs, Fat)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MacroBentoBlock(
                        label = "Protein",
                        consumedG = totals.proteinG,
                        targetG = protTarget,
                        accentColor = MacroProtein,
                        tintColor = MacroProteinSoft,
                        borderColor = MacroProteinBorder,
                        icon = Icons.Filled.FitnessCenter,
                        modifier = Modifier.weight(1f)
                    )
                    MacroBentoBlock(
                        label = "Carbs",
                        consumedG = totals.carbsG,
                        targetG = carbTarget,
                        accentColor = MacroCarbs,
                        tintColor = MacroCarbsSoft,
                        borderColor = MacroCarbsBorder,
                        icon = Icons.Filled.Grass,
                        modifier = Modifier.weight(1f)
                    )
                    MacroBentoBlock(
                        label = "Fat",
                        consumedG = totals.fatG,
                        targetG = fatTarget,
                        accentColor = MacroFat,
                        tintColor = MacroFatSoft,
                        borderColor = MacroFatBorder,
                        icon = Icons.Filled.WaterDrop,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 5. 7 Days Meal Creator Promo Banner (Manual creation — does NOT auto-generate)
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (isDark) Color(0xFF162C1B) else LimeTint,
                        border = BorderStroke(1.5.dp, if (isDark) Color(0xFF2D6A3E) else LimeBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 5.dp,
                                shape = RoundedCornerShape(22.dp),
                                ambientColor = EmeraldPrimary.copy(alpha = 0.14f),
                                spotColor = EmeraldPrimary.copy(alpha = 0.14f)
                            )
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenPlanner)
                            .testTag("quick_meal_plan")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        if (isDark) listOf(Color(0xFF142A19), Color(0xFF1A3520), Color(0xFF142A1B))
                                        else listOf(Color(0xFFEAFCE0), Color(0xFFF6FEEA), Color(0xFFE5FBE7))
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_calendar_3d_1798107875673),
                                    contentDescription = "7 Days Meal Creator",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "7 Days Meal Creator",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.5.sp
                                        ),
                                        color = headingColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Build a 7-day plan whenever you're ready!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mutedHeadingColor,
                                        maxLines = 2
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Button(
                                    onClick = onOpenPlanner,
                                    shape = RoundedCornerShape(24.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isDark) EmeraldPrimary else EmeraldDark,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Create Plan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                MiniCheckItem("Balanced Diet", headingColor)
                                MiniCheckItem("Pakistani Foods", headingColor)
                                MiniCheckItem("Your Goals", headingColor)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GoldBright,
                        border = BorderStroke(1.dp, Color(0xFFE5A400)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-10).dp, y = (-8).dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Manual", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = EmeraldDeep)
                        }
                    }
                }
            }

            // 6. Side-by-Side Photo Scan Meal & Splashing Water Reminder Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left: Photo Scan Meal Card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, EmeraldDark.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(206.dp)
                            .shadow(
                                elevation = 6.dp,
                                shape = RoundedCornerShape(22.dp),
                                ambientColor = EmeraldDark.copy(alpha = 0.22f),
                                spotColor = EmeraldDark.copy(alpha = 0.22f)
                            )
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenScanner)
                            .testTag("dashboard_hero_scan_banner")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_scan_salad_1798107856028),
                                contentDescription = "Healthy grilled meal scan",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                EmeraldDeep.copy(alpha = 0.15f),
                                                EmeraldDeep.copy(alpha = 0.65f),
                                                EmeraldDeep.copy(alpha = 0.90f)
                                            )
                                        )
                                    )
                            )
                            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                val len = 16.dp.toPx()
                                val sw = 2.5.dp.toPx()
                                val c = Color.White.copy(alpha = 0.85f)
                                drawLine(c, Offset(0f, 0f), Offset(len, 0f), sw, StrokeCap.Round)
                                drawLine(c, Offset(0f, 0f), Offset(0f, len), sw, StrokeCap.Round)
                                drawLine(c, Offset(size.width, 0f), Offset(size.width - len, 0f), sw, StrokeCap.Round)
                                drawLine(c, Offset(size.width, 0f), Offset(size.width, len), sw, StrokeCap.Round)
                                val by = size.height * 0.68f
                                drawLine(c, Offset(size.width, by), Offset(size.width - len, by), sw, StrokeCap.Round)
                                drawLine(c, Offset(size.width, by), Offset(size.width, by - len), sw, StrokeCap.Round)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.92f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = null,
                                        tint = EmeraldDark,
                                        modifier = Modifier.padding(6.dp).size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        "Scan Meal",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                    Text(
                                        "Know calories & nutrition instantly",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 2
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = onOpenScanner,
                                        shape = RoundedCornerShape(22.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = EmeraldDeep
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("hero_scan_button")
                                    ) {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Open Camera", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Right: Sky-Blue Water Reminder Card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (isDark) Color(0xFF0E293D) else WaterBlueSoft,
                        border = BorderStroke(1.dp, if (isDark) WaterBlue.copy(alpha = 0.35f) else WaterBlueBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(206.dp)
                            .shadow(
                                elevation = 6.dp,
                                shape = RoundedCornerShape(22.dp),
                                ambientColor = WaterBlue.copy(alpha = 0.16f),
                                spotColor = WaterBlue.copy(alpha = 0.16f)
                            )
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenWater)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        if (isDark) listOf(Color(0xFF103149), Color(0xFF0A2030))
                                        else listOf(Color(0xFFECF7FF), Color(0xFFD5EDFF))
                                    )
                                )
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_water_glass_1798107855648),
                                contentDescription = "Splashing glass of water",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(92.dp)
                                    .align(Alignment.CenterEnd)
                                    .offset(x = 6.dp, y = (-4).dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = WaterBlue, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "Water Reminder",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = headingColor,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = WaterBlue, modifier = Modifier.size(16.dp))
                                }

                                Column {
                                    Text(
                                        text = "$todayWaterMl ml",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 21.sp),
                                        color = headingColor
                                    )
                                    Text(
                                        text = "of $waterTarget ml",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDark) Color(0xFF93C5FD) else Color(0xFF1E4E78)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { waterProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        color = WaterBlue,
                                        trackColor = if (isDark) Color(0xFF1E4560) else Color.White.copy(alpha = 0.85f)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = onQuickAddWater,
                                        shape = RoundedCornerShape(22.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = WaterBlue,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("dashboard_add_water_button")
                                    ) {
                                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("+ Add Water", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCheckItem(text: String, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1
        )
    }
}
