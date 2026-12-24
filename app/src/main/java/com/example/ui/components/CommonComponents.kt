package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandGreenBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.SurfaceCardBorder
import kotlin.math.roundToInt

/**
 * Custom vector Mera Khana AI apple-with-fork-and-spoon emblem matching the user's mockups.
 */
@Composable
fun MeraKhanaAppleLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val appleBrush = Brush.verticalGradient(
            colors = listOf(BrandGreenBright, EmeraldPrimary, Color(0xFF007E2A))
        )

        // Stem
        drawLine(
            color = EmeraldPrimary,
            start = Offset(w * 0.50f, h * 0.23f),
            end = Offset(w * 0.55f, h * 0.09f),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round
        )

        // Leaf
        val leafPath = Path().apply {
            moveTo(w * 0.53f, h * 0.16f)
            cubicTo(w * 0.65f, h * 0.04f, w * 0.80f, h * 0.10f, w * 0.72f, h * 0.22f)
            cubicTo(w * 0.64f, h * 0.25f, w * 0.55f, h * 0.22f, w * 0.53f, h * 0.16f)
            close()
        }
        drawPath(leafPath, color = BrandGreenBright)

        // Apple Body
        val applePath = Path().apply {
            moveTo(w * 0.50f, h * 0.25f)
            cubicTo(w * 0.34f, h * 0.14f, w * 0.08f, h * 0.28f, w * 0.13f, h * 0.62f)
            cubicTo(w * 0.16f, h * 0.86f, w * 0.34f, h * 0.96f, w * 0.45f, h * 0.91f)
            quadraticTo(w * 0.50f, h * 0.88f, w * 0.55f, h * 0.91f)
            cubicTo(w * 0.66f, h * 0.96f, w * 0.84f, h * 0.86f, w * 0.87f, h * 0.62f)
            cubicTo(w * 0.92f, h * 0.28f, w * 0.66f, h * 0.14f, w * 0.50f, h * 0.25f)
            close()
        }
        drawPath(applePath, brush = appleBrush)

        // Fork (left white cutout)
        val white = Color.White
        drawRoundRect(
            color = white,
            topLeft = Offset(w * 0.355f, h * 0.54f),
            size = Size(w * 0.055f, h * 0.38f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawRoundRect(
            color = white,
            topLeft = Offset(w * 0.305f, h * 0.47f),
            size = Size(w * 0.155f, h * 0.095f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        listOf(0.31f, 0.37f, 0.43f).forEach { x ->
            drawLine(
                color = white,
                start = Offset(w * x, h * 0.36f),
                end = Offset(w * x, h * 0.49f),
                strokeWidth = w * 0.035f,
                cap = StrokeCap.Round
            )
        }

        // Spoon (right white cutout)
        drawRoundRect(
            color = white,
            topLeft = Offset(w * 0.595f, h * 0.54f),
            size = Size(w * 0.055f, h * 0.38f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawOval(
            color = white,
            topLeft = Offset(w * 0.545f, h * 0.34f),
            size = Size(w * 0.155f, h * 0.23f)
        )
    }
}

/**
 * Shared Top Brand Header matching both reference mockups.
 */
@Composable
fun MeraKhanaBrandHeader(
    onOpenProfile: () -> Unit,
    onOpenNotifications: (() -> Unit)? = null,
    showUnreadDot: Boolean = false,
    profileSolidGreen: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            MeraKhanaAppleLogo(size = 44.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                val isDark = LocalAppDarkTheme.current
                Text(
                    text = "Mera Khana AI",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        letterSpacing = (-0.4).sp
                    ),
                    color = if (isDark) Color(0xFFECFDF5) else EmeraldDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Eat Smart • Live Healthy",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = if (isDark) Color(0xFF86EFAC).copy(alpha = 0.85f) else EmeraldDark.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onOpenNotifications != null) {
                val isDarkBell = LocalAppDarkTheme.current
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenNotifications)
                        .testTag("header_notifications_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsNone,
                        contentDescription = "Alarms & Reminders",
                        tint = if (isDarkBell) Color(0xFFDCFCE7) else EmeraldDeep,
                        modifier = Modifier.size(28.dp)
                    )
                    if (showUnreadDot) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-10).dp, y = 10.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                        )
                    }
                }
            }

            if (profileSolidGreen) {
                Surface(
                    shape = CircleShape,
                    color = EmeraldPrimary,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile)
                        .testTag("dashboard_profile_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Profile & Settings",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(2.dp, EmeraldPrimary),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile)
                        .testTag("dashboard_profile_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Profile & Settings",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Glossy rounded hero banner used consistently across all tabs and secondary pages.
 */
@Composable
fun BrandHeroBanner(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientColors: List<Color> = listOf(Color(0xFF00B83E), Color(0xFF0A6B2C)),
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = gradientColors.first().copy(alpha = 0.25f),
                spotColor = gradientColors.first().copy(alpha = 0.25f)
            )
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.horizontalGradient(gradientColors))
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        // Subtle glossy diagonal curve decoration
        Canvas(modifier = Modifier.matchParentSize()) {
            val path = Path().apply {
                moveTo(size.width * 0.55f, 0f)
                quadraticTo(size.width * 0.72f, size.height * 0.65f, size.width, size.height * 0.25f)
                lineTo(size.width, size.height)
                lineTo(size.width * 0.45f, size.height)
                close()
            }
            drawPath(path, color = Color.White.copy(alpha = 0.08f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

/**
 * Crisp elevated white card container with soft emerald border matching the mockups.
 */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
    cornerRadius: Dp = 22.dp,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = EmeraldDark.copy(alpha = 0.08f),
                spotColor = EmeraldDark.copy(alpha = 0.08f)
            ),
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

/**
 * Tactile rounded tile with crisp hairline border and optional shadow.
 */
@Composable
fun BentoTile(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
    cornerRadius: Dp = 20.dp,
    padding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickableMod = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(onClick = onClick)
    } else {
        Modifier
    }
    Surface(
        modifier = modifier
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = EmeraldDark.copy(alpha = 0.08f),
                spotColor = EmeraldDark.copy(alpha = 0.08f)
            )
            .then(clickableMod),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

/**
 * Soft pastel macro card with icon, bold value, and matching progress bar.
 */
@Composable
fun MacroBentoBlock(
    label: String,
    consumedG: Double,
    targetG: Int,
    accentColor: Color,
    tintColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    borderColor: Color = accentColor.copy(alpha = 0.25f)
) {
    val isDark = LocalAppDarkTheme.current
    val resolvedTint = if (isDark) accentColor.copy(alpha = 0.16f) else tintColor
    val resolvedBorder = if (isDark) accentColor.copy(alpha = 0.35f) else borderColor
    val resolvedText = if (isDark) Color(0xFFF3F6F4) else EmeraldDeep
    val progress = (consumedG / targetG.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = resolvedTint,
        border = BorderStroke(1.dp, resolvedBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = resolvedText,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${consumedG.roundToInt()}g",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = resolvedText,
                    maxLines = 1
                )
                Text(
                    text = " / ${targetG}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 1.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.18f)
            )
        }
    }
}

@Composable
fun CalorieRing(
    consumed: Double,
    target: Int,
    modifier: Modifier = Modifier,
    size: Dp = 124.dp,
    strokeWidth: Dp = 13.dp
) {
    val isDark = LocalAppDarkTheme.current
    val progress = (consumed / target.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    val trackColor = if (isDark) Color(0xFF23382C) else Color(0xFFE5ECE7)
    val activeColor = if (isDark) Color(0xFF22C55E) else EmeraldPrimary
    val overColor = MaterialTheme.colorScheme.error
    val strokeColor = if (consumed > target && target > 0) overColor else activeColor
    val pct = ((consumed / target.coerceAtLeast(1)) * 100).roundToInt().coerceAtMost(999)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = strokeColor,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp),
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) Color(0xFFECFDF5) else EmeraldDeep
            )
            Text(
                text = if (consumed > target) "over goal" else "of goal",
                style = MaterialTheme.typography.labelSmall,
                color = if (isDark) Color(0xFFB4C5BA) else EmeraldDark.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
fun MacroProgressBar(
    label: String,
    consumedG: Double,
    targetG: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val progress = (consumedG / targetG.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "${consumedG.roundToInt()}g",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "of ${targetG}g",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.16f)
        )
    }
}

@Composable
fun EmptyStateBox(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppDarkTheme.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 22.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDark) Color(0xFF1A3A27) else EmeraldLight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun StatBadge(
    label: String,
    value: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.72f),
                maxLines = 1
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreenTopBar(
    title: String,
    onBack: () -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) Color(0xFFECFDF5) else EmeraldDeep,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .testTag("subscreen_back_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF1A3A27) else EmeraldLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = if (isDark) Color(0xFF86EFAC) else EmeraldDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Composable
fun TagPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = contentColor
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
