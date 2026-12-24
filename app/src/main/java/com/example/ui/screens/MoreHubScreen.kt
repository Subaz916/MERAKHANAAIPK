package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.MeraKhanaBrandHeader
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.WaterBlue

@Composable
fun MoreHubScreen(
    firstName: String = "Friend",
    walletBalancePkr: Int,
    currentTier: String,
    onNavigate: (String) -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    val headingColor = if (isDark) Color(0xFFECFDF5) else EmeraldDeep
    val accentColor = if (isDark) Color(0xFF4ADE80) else EmeraldDark
    val cleanFirstName = firstName.trim().substringBefore(" ").ifBlank { "Friend" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle ambient green wave glow at top right
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .align(Alignment.TopCenter)
        ) {
            val wave = Path().apply {
                moveTo(size.width * 0.25f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height * 0.7f)
                cubicTo(
                    size.width * 0.75f, size.height * 0.2f,
                    size.width * 0.52f, size.height * 0.95f,
                    size.width * 0.25f, 0f
                )
                close()
            }
            drawPath(
                wave,
                brush = Brush.verticalGradient(
                    if (isDark) listOf(Color(0xFF143C24), Color(0xFF0B120E).copy(alpha = 0f))
                    else listOf(Color(0xFFD5F5DF), Color(0xFFF3FAF5).copy(alpha = 0f))
                )
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Brand Header (Apple logo + Mera Khana AI + Bell with dot + Circular green Profile)
            item {
                MeraKhanaBrandHeader(
                    onOpenProfile = { onNavigate("profile") },
                    profileSolidGreen = false
                )
            }

            // 2. Wavy Lush Green Greeting Banner ("Salam, <FirstName>!" + Explore Tools pill + Salad Bowl)
            item {
                MoreHeroGreetingBanner(
                    firstName = cleanFirstName,
                    onExploreTools = { onNavigate("planner") }
                )
            }

            // 3. Daily Wellness Header + "View All ->"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Daily Wellness",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp
                            ),
                            color = headingColor
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onNavigate("analytics") }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 4. Four Full-Width Soft Pearl Pill Rows with Faded Right-Side Artwork
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WellnessPearlRow(
                        title = "Scan Meal",
                        subtitle = "Detect calories & nutrients",
                        icon = Icons.Filled.CenterFocusWeak,
                        onClick = { onNavigate("scan") },
                        testTag = "hub_item_scan",
                        trailingArt = {
                            Image(
                                painter = painterResource(R.drawable.img_scan_salad_1798107856028),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(142.dp)
                                    .fillMaxHeight()
                                    .align(Alignment.CenterEnd)
                                    .leftEdgeFade()
                            )
                        }
                    )

                    WellnessPearlRow(
                        title = "Analytics",
                        subtitle = "Trends & CSV export",
                        icon = Icons.Filled.BarChart,
                        onClick = { onNavigate("analytics") },
                        testTag = "hub_item_analytics",
                        trailingArt = {
                            Canvas(
                                modifier = Modifier
                                    .width(140.dp)
                                    .fillMaxHeight()
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 18.dp, top = 8.dp, bottom = 4.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val barColor = Color(0xFFB5EAC3).copy(alpha = 0.65f)
                                drawRoundRect(barColor, Offset(w * 0.08f, h * 0.72f), Size(10.dp.toPx(), h * 0.28f), CornerRadius(6f))
                                drawRoundRect(barColor, Offset(w * 0.24f, h * 0.58f), Size(10.dp.toPx(), h * 0.42f), CornerRadius(6f))
                                drawRoundRect(barColor, Offset(w * 0.40f, h * 0.64f), Size(10.dp.toPx(), h * 0.36f), CornerRadius(6f))
                                drawRoundRect(barColor, Offset(w * 0.56f, h * 0.42f), Size(10.dp.toPx(), h * 0.58f), CornerRadius(6f))
                                drawRoundRect(barColor, Offset(w * 0.72f, h * 0.26f), Size(10.dp.toPx(), h * 0.74f), CornerRadius(6f))
                                val trendPath = Path().apply {
                                    moveTo(w * 0.04f, h * 0.68f)
                                    lineTo(w * 0.24f, h * 0.46f)
                                    lineTo(w * 0.42f, h * 0.54f)
                                    lineTo(w * 0.60f, h * 0.28f)
                                    lineTo(w * 0.80f, h * 0.14f)
                                }
                                drawPath(
                                    trendPath,
                                    color = Color(0xFF47B866).copy(alpha = 0.8f),
                                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                // Arrow head
                                val ax = w * 0.80f
                                val ay = h * 0.14f
                                drawLine(
                                    color = Color(0xFF47B866).copy(alpha = 0.8f),
                                    start = Offset(ax, ay),
                                    end = Offset(ax - 10.dp.toPx(), ay + 2.dp.toPx()),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0xFF47B866).copy(alpha = 0.8f),
                                    start = Offset(ax, ay),
                                    end = Offset(ax - 2.dp.toPx(), ay + 10.dp.toPx()),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    )

                    WellnessPearlRow(
                        title = "BMI Check",
                        subtitle = "Check your BMI",
                        icon = Icons.Filled.Speed,
                        onClick = { onNavigate("bmi") },
                        testTag = "hub_item_bmi",
                        trailingArt = {
                            Image(
                                painter = painterResource(R.drawable.img_measuring_tape_1798109141724),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(138.dp)
                                    .fillMaxHeight()
                                    .align(Alignment.CenterEnd)
                                    .leftEdgeFade()
                            )
                        }
                    )

                    WellnessPearlRow(
                        title = "Profile",
                        subtitle = "Goals & account",
                        icon = Icons.Filled.Person,
                        onClick = { onNavigate("profile") },
                        testTag = "hub_item_profile",
                        trailingArt = {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = Color(0xFF5DC77A).copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(84.dp)
                                    .align(Alignment.BottomEnd)
                                    .offset(x = (-18).dp, y = 14.dp)
                            )
                        }
                    )
                }
            }

            // 5. Wallet, Plans & Tools Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Wallet, Plans & Tools",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp
                        ),
                        color = headingColor
                    )
                }
            }

            // 6. 2x2 Soft Pastel Stadium-Pill Grid matching uploaded reference screenshot
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PastelToolPill(
                            title = "Wallet",
                            subtitle = "PKR $walletBalancePkr • Deposit",
                            icon = Icons.Filled.AccountBalanceWallet,
                            bgColors = listOf(Color(0xFFDCF8E4), Color(0xFFEEFCF2)),
                            borderColor = Color(0xFFA7E8BC),
                            iconTint = Color(0xFF0A7D2C),
                            circleTint = Color(0xFFC5F2D2),
                            onClick = { onNavigate("wallet") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_item_wallet")
                        )
                        PastelToolPill(
                            title = "Plans",
                            subtitle = "Current: $currentTier",
                            icon = Icons.Filled.WorkspacePremium,
                            bgColors = listOf(Color(0xFFFFF3C4), Color(0xFFFFFAE5)),
                            borderColor = Color(0xFFF3D58D),
                            iconTint = Color(0xFFB58000),
                            circleTint = Color(0xFFFCE9AA),
                            onClick = { onNavigate("subscriptions") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_item_subscriptions")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PastelToolPill(
                            title = "Gym Partner",
                            subtitle = "50% commission",
                            icon = Icons.Filled.FitnessCenter,
                            bgColors = listOf(Color(0xFFEDE2FF), Color(0xFFF6F0FF)),
                            borderColor = Color(0xFFD2BDFC),
                            iconTint = Color(0xFF6D28D9),
                            circleTint = Color(0xFFE0CEFF),
                            onClick = { onNavigate("partner") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_item_partner")
                        )
                        PastelToolPill(
                            title = "Meal Planner",
                            subtitle = "Plan your meals",
                            icon = Icons.Filled.CalendarMonth,
                            bgColors = listOf(Color(0xFFFFE1E8), Color(0xFFFFF0F3)),
                            borderColor = Color(0xFFF8BAC8),
                            iconTint = Color(0xFFBE123C),
                            circleTint = Color(0xFFFCD0DA),
                            onClick = { onNavigate("planner") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_item_planner")
                        )
                    }
                }
            }

            // 7. Compact matching pastel pills for Smart Water Alarms & Ramadan Mode so zero features are hidden
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PastelToolPill(
                        title = "Water Alarms",
                        subtitle = "Smart reminders",
                        icon = Icons.Filled.WaterDrop,
                        bgColors = listOf(Color(0xFFDDF1FF), Color(0xFFEEF8FF)),
                        borderColor = Color(0xFFB3DCF8),
                        iconTint = WaterBlue,
                        circleTint = Color(0xFFC4E6FF),
                        onClick = { onNavigate("water") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_item_water")
                    )
                    PastelToolPill(
                        title = "Ramadan",
                        subtitle = "Sehri & Iftar times",
                        icon = Icons.Filled.NightsStay,
                        bgColors = listOf(Color(0xFFD6F5F1), Color(0xFFEBFBF9)),
                        borderColor = Color(0xFF9EE3DA),
                        iconTint = Color(0xFF0F766E),
                        circleTint = Color(0xFFBCECE6),
                        onClick = { onNavigate("ramadan") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_item_ramadan")
                    )
                }
            }
        }
    }
}

/**
 * Curved emerald wave greeting hero banner with "Salam, <Name>!", white "Explore Tools ->" pill,
 * grilled salad bowl artwork on the right, floating leaf, and 3 pager dots.
 */
@Composable
private fun MoreHeroGreetingBanner(
    firstName: String,
    onExploreTools: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
    ) {
        // Subtle floating leaf silhouette peeking above the curved banner
        Canvas(
            modifier = Modifier
                .size(44.dp)
                .align(Alignment.TopCenter)
                .offset(x = 18.dp, y = (-6).dp)
        ) {
            val leaf = Path().apply {
                moveTo(size.width * 0.1f, size.height * 0.85f)
                quadraticTo(size.width * 0.15f, size.height * 0.12f, size.width * 0.92f, size.height * 0.1f)
                quadraticTo(size.width * 0.85f, size.height * 0.82f, size.width * 0.1f, size.height * 0.85f)
                close()
            }
            drawPath(
                leaf,
                brush = Brush.linearGradient(listOf(Color(0xFF0B8A34), Color(0xFF4ADE80)))
            )
            drawLine(
                Color.White.copy(alpha = 0.55f),
                Offset(size.width * 0.22f, size.height * 0.72f),
                Offset(size.width * 0.76f, size.height * 0.24f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Main organic emerald banner shape
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(162.dp)
                .align(Alignment.BottomCenter)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(34.dp),
                    ambientColor = EmeraldPrimary.copy(alpha = 0.30f),
                    spotColor = EmeraldPrimary.copy(alpha = 0.30f)
                )
                .clip(RoundedCornerShape(34.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0B6D2B), Color(0xFF0D923A), Color(0xFF3CC863))
                    )
                )
        ) {
            // Soft curved bright wave overlay on the right
            Canvas(modifier = Modifier.fillMaxSize()) {
                val innerWave = Path().apply {
                    moveTo(size.width * 0.18f, size.height)
                    cubicTo(
                        size.width * 0.45f, size.height * 0.65f,
                        size.width * 0.65f, size.height * 0.85f,
                        size.width, size.height * 0.35f
                    )
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(innerWave, Color.White.copy(alpha = 0.12f))
            }

            // Right-side Salad Bowl inside crisp white circle
            Box(
                modifier = Modifier
                    .size(148.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 12.dp, y = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(4.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_scan_salad_1798107856028),
                    contentDescription = "Healthy grilled salad bowl",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            // Left text column
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.64f)
                    .align(Alignment.CenterStart)
                    .padding(start = 20.dp, end = 8.dp, bottom = 10.dp)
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
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Track your nutrition,\nlive healthier",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White.copy(alpha = 0.92f)
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onExploreTools)
                        .testTag("more_explore_tools_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Explore Tools",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = EmeraldDeep
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = EmeraldDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Three subtle pager dots at bottom center matching reference
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color.White))
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.5f)))
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.5f)))
            }
        }
    }
}

/**
 * Full-width soft pearl pill row matching the Daily Wellness list in the uploaded reference image.
 */
@Composable
private fun WellnessPearlRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    trailingArt: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, if (isDark) Color(0xFF284634) else Color(0xFFD6EEDF)),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(30.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        if (isDark) listOf(Color(0xFF142119), Color(0xFF182920), Color(0xFF1C3325))
                        else listOf(Color(0xFFFFFFFF), Color(0xFFF6FCF8), Color(0xFFE5F6EB))
                    )
                )
        ) {
            trailingArt()

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                if (isDark) listOf(Color(0xFF1B452A), Color(0xFF143520))
                                else listOf(Color(0xFFCCF5D8), Color(0xFFE4FBEA))
                            )
                        )
                        .border(1.dp, if (isDark) Color(0xFF2E6B42) else Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFF86EFAC) else EmeraldDark,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        ),
                        color = if (isDark) Color(0xFFECFDF5) else EmeraldDeep,
                        maxLines = 1
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = if (isDark) Color(0xFFB4C5BA) else Color(0xFF2F4F3A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .shadow(2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF1F3828) else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open $title",
                        tint = if (isDark) Color(0xFF86EFAC) else EmeraldDark,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Soft pastel stadium-pill card used in the 2x2 Wallet, Plans & Tools grid.
 */
@Composable
private fun PastelToolPill(
    title: String,
    subtitle: String,
    icon: ImageVector,
    bgColors: List<Color>,
    borderColor: Color,
    iconTint: Color,
    circleTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppDarkTheme.current
    val resolvedBg = if (isDark) listOf(iconTint.copy(alpha = 0.22f), iconTint.copy(alpha = 0.12f)) else bgColors
    val resolvedBorder = if (isDark) iconTint.copy(alpha = 0.40f) else borderColor
    val resolvedCircle = if (isDark) iconTint.copy(alpha = 0.25f) else circleTint
    val resolvedIcon = if (isDark) Color(0xFFF3F6F4) else iconTint
    Surface(
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.2.dp, resolvedBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(resolvedBg))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(resolvedCircle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedIcon,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    ),
                    color = if (isDark) Color(0xFFECFDF5) else EmeraldDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (isDark) Color(0xFFB4C5BA) else Color(0xFF334155),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = resolvedIcon,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun Modifier.leftEdgeFade(): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.horizontalGradient(
                0.0f to Color.Transparent,
                0.42f to Color.Black,
                1.0f to Color.Black
            ),
            blendMode = BlendMode.DstIn
        )
    }
    .alpha(0.88f)
