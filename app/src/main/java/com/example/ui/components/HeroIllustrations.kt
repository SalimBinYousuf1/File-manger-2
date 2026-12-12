package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FileManagerThemeTokens

enum class EmptyIllustrationType {
    FOLDER,
    RECENT,
    STAR,
    TRASH,
    SEARCH,
    ERROR_FOLDER,
    LOCK
}

@Composable
fun WaveBackground(modifier: Modifier = Modifier) {
    val colors = FileManagerThemeTokens.colors
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = colors.background)

        val w = size.width
        val h = size.height

        // Wave 1 (Section 5.1): rising from left y~14% to right y~4%, fill white 60% (or #1C1C1E 60% dark)
        val upperWave = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.24f)
            cubicTo(
                w * 0.72f, h * 0.10f,
                w * 0.36f, h * 0.30f,
                0f, h * 0.16f
            )
            close()
        }
        drawPath(
            path = upperWave,
            brush = Brush.verticalGradient(
                colors = listOf(
                    colors.wavePrimary,
                    colors.wavePrimary.copy(alpha = 0.28f)
                )
            )
        )

        // Mid subtle wave highlight
        val middleWave = Path().apply {
            moveTo(0f, h * 0.40f)
            cubicTo(
                w * 0.30f, h * 0.30f,
                w * 0.68f, h * 0.54f,
                w, h * 0.42f
            )
            lineTo(w, h * 0.78f)
            cubicTo(
                w * 0.68f, h * 0.86f,
                w * 0.30f, h * 0.68f,
                0f, h * 0.74f
            )
            close()
        }
        drawPath(
            path = middleWave,
            brush = Brush.linearGradient(
                colors = listOf(
                    colors.wavePrimary.copy(alpha = 0.75f),
                    colors.waveAccent
                ),
                start = Offset(0f, h * 0.34f),
                end = Offset(w, h * 0.80f)
            )
        )
    }
}

@Composable
fun HeroOrangeFolder(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 220.dp
) {
    val colors = FileManagerThemeTokens.colors
    Canvas(modifier = modifier.size(width = sizeDp, height = sizeDp * 0.91f)) {
        val w = size.width
        val h = size.height

        // Soft ground shadow ellipse (Section 5.1: #FF9500 at 14%)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.accent.copy(alpha = 0.20f),
                    colors.accent.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.90f),
                radius = w * 0.46f
            ),
            topLeft = Offset(w * 0.05f, h * 0.80f),
            size = Size(w * 0.90f, h * 0.18f)
        )

        // Back folder tab & body (#FFB347 to #FF9500)
        val backPath = Path().apply {
            val left = w * 0.12f
            val right = w * 0.88f
            val top = h * 0.10f
            val bodyTop = h * 0.21f
            val bottom = h * 0.84f
            val r = w * 0.075f
            moveTo(left + r, top)
            lineTo(w * 0.38f, top)
            cubicTo(w * 0.43f, top, w * 0.46f, bodyTop, w * 0.52f, bodyTop)
            lineTo(right - r, bodyTop)
            quadraticTo(right, bodyTop, right, bodyTop + r)
            lineTo(right, bottom - r)
            quadraticTo(right, bottom, right - r, bottom)
            lineTo(left + r, bottom)
            quadraticTo(left, bottom, left, bottom - r)
            lineTo(left, top + r)
            quadraticTo(left, top, left + r, top)
            close()
        }
        drawPath(
            path = backPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFB347), Color(0xFFFF9500))
            )
        )

        // Back sheet (rounded rectangle white at 75%, stroke 0.5 divider)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.78f),
            topLeft = Offset(w * 0.15f, h * 0.22f),
            size = Size(w * 0.70f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        drawRoundRect(
            color = colors.divider.copy(alpha = 0.6f),
            topLeft = Offset(w * 0.15f, h * 0.22f),
            size = Size(w * 0.70f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
            style = Stroke(width = 1f)
        )

        // Front sheet (white at 55% with top edge highlight)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.58f),
            topLeft = Offset(w * 0.14f, h * 0.27f),
            size = Size(w * 0.72f, h * 0.26f),
            cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
        )

        // Front folder body (#FFB648 top-left to #FF8A00 bottom-right)
        val frontTop = h * 0.33f
        val frontBottom = h * 0.85f
        val frontLeft = w * 0.11f
        val frontRight = w * 0.89f
        val cr = w * 0.08f

        val frontBody = Path().apply {
            moveTo(frontLeft + cr, frontTop)
            lineTo(frontRight - cr, frontTop)
            quadraticTo(frontRight, frontTop, frontRight, frontTop + cr)
            lineTo(frontRight, frontBottom - cr)
            quadraticTo(frontRight, frontBottom, frontRight - cr, frontBottom)
            lineTo(frontLeft + cr, frontBottom)
            quadraticTo(frontLeft, frontBottom, frontLeft, frontBottom - cr)
            lineTo(frontLeft, frontTop + cr)
            quadraticTo(frontLeft, frontTop, frontLeft + cr, frontTop)
            close()
        }
        drawPath(
            path = frontBody,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFD085), Color(0xFFFFB648), Color(0xFFFF8A00)),
                start = Offset(frontLeft, frontTop),
                end = Offset(frontRight, frontBottom)
            )
        )

        // Inner curve highlight rising from lower left (Section 5.1)
        val innerWave = Path().apply {
            moveTo(frontLeft, frontBottom - cr * 1.2f)
            cubicTo(
                w * 0.36f, h * 0.74f,
                w * 0.49f, h * 0.43f,
                frontRight, h * 0.41f
            )
            lineTo(frontRight, frontBottom - cr)
            quadraticTo(frontRight, frontBottom, frontRight - cr, frontBottom)
            lineTo(frontLeft + cr, frontBottom)
            quadraticTo(frontLeft, frontBottom, frontLeft, frontBottom - cr)
            close()
        }
        drawPath(
            path = innerWave,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFA828), Color(0xFFFF7D00))
            )
        )

        // Crisp 1dp top rim highlight
        drawLine(
            color = Color.White.copy(alpha = 0.65f),
            start = Offset(frontLeft + cr, frontTop + 1.5f),
            end = Offset(frontRight - cr, frontTop + 1.5f),
            strokeWidth = 2f
        )
    }
}

@Composable
fun HeroAllowAccessShield(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 200.dp
) {
    val colors = FileManagerThemeTokens.colors
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height

        // Soft shadow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x1E000000), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.85f),
                radius = w * 0.42f
            ),
            topLeft = Offset(w * 0.08f, h * 0.75f),
            size = Size(w * 0.84f, h * 0.16f)
        )

        // Back grey folder (#D7D7DE to #C7C7CF per Section 5.4)
        val folderPath = Path().apply {
            val l = w * 0.10f
            val r = w * 0.82f
            val t = h * 0.12f
            val b = h * 0.74f
            val cr = w * 0.075f
            moveTo(l + cr, t)
            lineTo(w * 0.36f, t)
            cubicTo(w * 0.41f, t, w * 0.44f, h * 0.19f, w * 0.50f, h * 0.19f)
            lineTo(r - cr, h * 0.19f)
            quadraticTo(r, h * 0.19f, r, h * 0.19f + cr)
            lineTo(r, b - cr)
            quadraticTo(r, b, r - cr, b)
            lineTo(l + cr, b)
            quadraticTo(l, b, l, b - cr)
            lineTo(l, t + cr)
            quadraticTo(l, t, l + cr, t)
            close()
        }
        drawPath(
            path = folderPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE4E4EC), Color(0xFFC7C7CF))
            )
        )

        // Translucent front sheet on folder
        drawRoundRect(
            color = Color.White.copy(alpha = 0.65f),
            topLeft = Offset(w * 0.14f, h * 0.25f),
            size = Size(w * 0.72f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.085f, w * 0.085f)
        )

        // White 96x96 rounded square shield container (radius 26)
        drawRoundRect(
            color = Color(0x18141428),
            topLeft = Offset(w * 0.35f, h * 0.32f),
            size = Size(w * 0.48f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.13f, w * 0.13f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.35f, h * 0.30f),
            size = Size(w * 0.48f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.13f, w * 0.13f)
        )

        // Dark shield (#0B0B0F) with white keyhole
        val sx = w * 0.59f
        val sy = h * 0.54f
        val sw = w * 0.24f
        val sh = h * 0.28f
        val shield = Path().apply {
            moveTo(sx, sy - sh * 0.52f)
            lineTo(sx + sw * 0.52f, sy - sh * 0.32f)
            cubicTo(
                sx + sw * 0.54f, sy + sh * 0.20f,
                sx + sw * 0.22f, sy + sh * 0.46f,
                sx, sy + sh * 0.56f
            )
            cubicTo(
                sx - sw * 0.22f, sy + sh * 0.46f,
                sx - sw * 0.54f, sy + sh * 0.20f,
                sx - sw * 0.52f, sy - sh * 0.32f
            )
            close()
        }
        drawPath(path = shield, color = Color(0xFF0B0B0F))

        drawCircle(
            color = Color.White,
            radius = w * 0.028f,
            center = Offset(sx, sy - h * 0.025f)
        )
        val keyholeStem = Path().apply {
            moveTo(sx - w * 0.015f, sy - h * 0.01f)
            lineTo(sx + w * 0.015f, sy - h * 0.01f)
            lineTo(sx + w * 0.023f, sy + h * 0.055f)
            lineTo(sx - w * 0.023f, sy + h * 0.055f)
            close()
        }
        drawPath(path = keyholeStem, color = Color.White)

        // Orange circle 36dp badge with white check
        val badgeCenter = Offset(w * 0.78f, h * 0.72f)
        val badgeRadius = w * 0.092f
        drawCircle(color = Color.White, radius = badgeRadius + 3.5f, center = badgeCenter)
        drawCircle(color = colors.accent, radius = badgeRadius, center = badgeCenter)

        val check = Path().apply {
            moveTo(badgeCenter.x - badgeRadius * 0.42f, badgeCenter.y)
            lineTo(badgeCenter.x - badgeRadius * 0.12f, badgeCenter.y + badgeRadius * 0.32f)
            lineTo(badgeCenter.x + badgeRadius * 0.44f, badgeCenter.y - badgeRadius * 0.28f)
        }
        drawPath(
            path = check,
            color = Color.White,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun HeroSearchFiles(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 200.dp
) {
    val colors = FileManagerThemeTokens.colors
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height

        // Three stacked file cards (Section 5.2)
        drawRoundRect(
            color = Color(0xFFDCDCE4),
            topLeft = Offset(w * 0.26f, h * 0.12f),
            size = Size(w * 0.50f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.075f, w * 0.075f)
        )
        drawRoundRect(
            color = Color(0xFFECECF2),
            topLeft = Offset(w * 0.21f, h * 0.17f),
            size = Size(w * 0.50f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.075f, w * 0.075f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.16f, h * 0.22f),
            size = Size(w * 0.52f, h * 0.62f),
            cornerRadius = CornerRadius(w * 0.075f, w * 0.075f)
        )
        // Document lines
        drawRoundRect(
            color = colors.accent.copy(alpha = 0.28f),
            topLeft = Offset(w * 0.23f, h * 0.32f),
            size = Size(w * 0.28f, h * 0.045f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = Color(0xFFE5E5EA),
            topLeft = Offset(w * 0.23f, h * 0.42f),
            size = Size(w * 0.36f, h * 0.035f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = Color(0xFFE5E5EA),
            topLeft = Offset(w * 0.23f, h * 0.50f),
            size = Size(w * 0.30f, h * 0.035f),
            cornerRadius = CornerRadius(8f, 8f)
        )

        // Magnifier with gradient orange ring
        val lensCenter = Offset(w * 0.63f, h * 0.55f)
        val lensRadius = w * 0.18f
        drawCircle(
            color = colors.accent.copy(alpha = 0.16f),
            radius = lensRadius,
            center = lensCenter
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(colors.accentGradientStart, colors.accentGradientEnd)
            ),
            radius = lensRadius,
            center = lensCenter,
            style = Stroke(width = w * 0.055f)
        )
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(colors.accentGradientStart, colors.accentGradientEnd)
            ),
            start = Offset(lensCenter.x + lensRadius * 0.72f, lensCenter.y + lensRadius * 0.72f),
            end = Offset(w * 0.87f, h * 0.81f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun HeroSafeFolderLock(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 200.dp
) {
    val colors = FileManagerThemeTokens.colors
    Canvas(modifier = modifier.size(width = sizeDp, height = sizeDp * 0.78f)) {
        val w = size.width
        val h = size.height

        // Soft ambient shadow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(colors.accent.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.90f),
                radius = w * 0.42f
            ),
            topLeft = Offset(w * 0.10f, h * 0.78f),
            size = Size(w * 0.80f, h * 0.18f)
        )

        // Folder base (180x130 ratio, accent gradient)
        val folderPath = Path().apply {
            val l = w * 0.10f
            val r = w * 0.90f
            val t = h * 0.12f
            val b = h * 0.86f
            val cr = w * 0.075f
            moveTo(l + cr, t)
            lineTo(w * 0.38f, t)
            cubicTo(w * 0.43f, t, w * 0.46f, h * 0.22f, w * 0.52f, h * 0.22f)
            lineTo(r - cr, h * 0.22f)
            quadraticTo(r, h * 0.22f, r, h * 0.22f + cr)
            lineTo(r, b - cr)
            quadraticTo(r, b, r - cr, b)
            lineTo(l + cr, b)
            quadraticTo(l, b, l, b - cr)
            lineTo(l, t + cr)
            quadraticTo(l, t, l + cr, t)
            close()
        }
        drawPath(
            path = folderPath,
            brush = Brush.linearGradient(
                colors = listOf(colors.accentGradientStart, colors.accentGradientEnd)
            )
        )

        // Top edge inner highlight
        drawLine(
            color = Color.White.copy(alpha = 0.38f),
            start = Offset(w * 0.16f, h * 0.24f),
            end = Offset(w * 0.84f, h * 0.24f),
            strokeWidth = 2f
        )

        // Padlock shackle
        val cx = w * 0.5f
        drawArc(
            color = Color.White,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.105f, h * 0.31f),
            size = Size(w * 0.21f, h * 0.26f),
            style = Stroke(width = w * 0.044f, cap = StrokeCap.Round)
        )

        // Padlock body
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(cx - w * 0.16f, h * 0.46f),
            size = Size(w * 0.32f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
        )
        drawCircle(
            color = colors.accent,
            radius = w * 0.032f,
            center = Offset(cx, h * 0.585f)
        )
        drawLine(
            color = colors.accent,
            start = Offset(cx, h * 0.59f),
            end = Offset(cx, h * 0.66f),
            strokeWidth = w * 0.028f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun FolderVectorIcon(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 56.dp
) {
    val colors = FileManagerThemeTokens.colors
    // Spec Section 4.9: 56 wide x 52 high
    val heightDp = sizeDp * (52f / 56f)
    Canvas(modifier = modifier.size(width = sizeDp, height = heightDp)) {
        val w = size.width
        val h = size.height

        // Back tab (Section 2.1 folder.tab #F5A623)
        val tabPath = Path().apply {
            val l = w * 0.04f
            val r = w * 0.96f
            val t = h * 0.08f
            val b = h * 0.92f
            val cr = w * 0.10f
            moveTo(l + cr, t)
            lineTo(w * 0.37f, t)
            cubicTo(w * 0.42f, t, w * 0.45f, h * 0.20f, w * 0.50f, h * 0.20f)
            lineTo(r - cr, h * 0.20f)
            quadraticTo(r, h * 0.20f, r, h * 0.20f + cr)
            lineTo(r, b - cr)
            quadraticTo(r, b, r - cr, b)
            lineTo(l + cr, b)
            quadraticTo(l, b, l, b - cr)
            lineTo(l, t + cr)
            quadraticTo(l, t, l + cr, t)
            close()
        }
        drawPath(path = tabPath, color = colors.folderYellowDark)

        // Front yellow body gradient (#FFCB45 -> #F7AE1C)
        val bodyTop = h * 0.26f
        val bodyHeight = h * 0.66f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(colors.folderYellow, colors.folderYellowBottom)
            ),
            topLeft = Offset(w * 0.04f, bodyTop),
            size = Size(w * 0.92f, bodyHeight),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
        )

        // 1dp inner highlight along top edge at white 35% (Section 4.9)
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(w * 0.13f, bodyTop + 1.dp.toPx()),
            end = Offset(w * 0.87f, bodyTop + 1.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Composable
fun PdfSheetIcon(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 56.dp
) {
    val colors = FileManagerThemeTokens.colors
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val l = w * 0.12f
        val r = w * 0.88f
        val t = h * 0.08f
        val b = h * 0.92f
        val fold = w * 0.24f
        val cr = w * 0.11f

        // Folded orange sheet
        val sheetPath = Path().apply {
            moveTo(l + cr, t)
            lineTo(r - fold, t)
            lineTo(r, t + fold)
            lineTo(r, b - cr)
            quadraticTo(r, b, r - cr, b)
            lineTo(l + cr, b)
            quadraticTo(l, b, l, b - cr)
            lineTo(l, t + cr)
            quadraticTo(l, t, l + cr, t)
            close()
        }
        drawPath(path = sheetPath, color = colors.typePdf)

        // Folded top-right corner flap
        val flapPath = Path().apply {
            moveTo(r - fold, t)
            lineTo(r - fold, t + fold - cr * 0.4f)
            quadraticTo(r - fold, t + fold, r - fold + cr * 0.4f, t + fold)
            lineTo(r, t + fold)
            close()
        }
        drawPath(path = flapPath, color = Color.White.copy(alpha = 0.42f))
    }
}

@Composable
fun DocxFileIcon(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 56.dp
) {
    val colors = FileManagerThemeTokens.colors
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val l = w * 0.12f
        val r = w * 0.88f
        val t = h * 0.08f
        val b = h * 0.92f
        val fold = w * 0.22f
        val cr = w * 0.11f

        val docPath = Path().apply {
            moveTo(l + cr, t)
            lineTo(r - fold, t)
            lineTo(r, t + fold)
            lineTo(r, b - cr)
            quadraticTo(r, b, r - cr, b)
            lineTo(l + cr, b)
            quadraticTo(l, b, l, b - cr)
            lineTo(l, t + cr)
            quadraticTo(l, t, l + cr, t)
            close()
        }
        drawPath(path = docPath, color = colors.typeDocument)

        // White corner fold hint
        val foldPath = Path().apply {
            moveTo(r - fold, t)
            lineTo(r - fold, t + fold)
            lineTo(r, t + fold)
            close()
        }
        drawPath(path = foldPath, color = Color.White.copy(alpha = 0.35f))

        // Three horizontal white document lines (Section 4.9)
        val lineX1 = w * 0.26f
        val lineX2 = w * 0.74f
        val lineStroke = (w * 0.065f).coerceAtLeast(2f)
        drawLine(Color.White, Offset(lineX1, h * 0.44f), Offset(lineX2, h * 0.44f), strokeWidth = lineStroke, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(lineX1, h * 0.58f), Offset(lineX2, h * 0.58f), strokeWidth = lineStroke, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(lineX1, h * 0.72f), Offset(w * 0.58f, h * 0.72f), strokeWidth = lineStroke, cap = StrokeCap.Round)
    }
}

@Composable
fun CleanUpBroomIcon(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 48.dp
) {
    val colors = FileManagerThemeTokens.colors
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height

        // Handle angled
        drawLine(
            color = Color(0xFF2C2C2E),
            start = Offset(w * 0.78f, h * 0.14f),
            end = Offset(w * 0.48f, h * 0.46f),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round
        )
        // Collar
        drawRoundRect(
            color = Color(0xFF1C1C1E),
            topLeft = Offset(w * 0.36f, h * 0.40f),
            size = Size(w * 0.22f, h * 0.11f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Bristles fan
        val bristles = Path().apply {
            moveTo(w * 0.36f, h * 0.48f)
            lineTo(w * 0.58f, h * 0.50f)
            lineTo(w * 0.54f, h * 0.86f)
            lineTo(w * 0.16f, h * 0.76f)
            close()
        }
        drawPath(
            path = bristles,
            brush = Brush.verticalGradient(
                colors = listOf(colors.accentGradientStart, colors.accentGradientEnd)
            )
        )
    }
}

@Composable
fun AppLauncherBadgeIcon(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 96.dp,
    cornerRadiusDp: Dp = 22.dp
) {
    val colors = FileManagerThemeTokens.colors
    val shape = RoundedCornerShape(cornerRadiusDp)
    Box(
        modifier = modifier
            .size(sizeDp)
            .then(
                if (colors.isDark) {
                    Modifier.border(0.5.dp, colors.divider, shape)
                } else {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = shape,
                        ambientColor = Color(0x18141428),
                        spotColor = Color(0x18141428)
                    )
                }
            )
            .clip(shape)
            .background(colors.surface),
        contentAlignment = Alignment.Center
    ) {
        HeroOrangeFolder(sizeDp = sizeDp * 0.72f)
    }
}

@Composable
fun EmptyStateVectorIllustration(
    type: EmptyIllustrationType,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 160.dp
) {
    val colors = FileManagerThemeTokens.colors
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val greyTop = if (colors.isDark) Color(0xFF3A3A3E) else Color(0xFFE5E5EC)
        val greyBottom = if (colors.isDark) Color(0xFF28282C) else Color(0xFFD0D0DA)
        val cardFill = if (colors.isDark) Color(0xFF1C1C1E) else Color.White

        // Soft ground shadow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(colors.accent.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.84f),
                radius = w * 0.36f
            ),
            topLeft = Offset(w * 0.14f, h * 0.76f),
            size = Size(w * 0.72f, h * 0.14f)
        )

        when (type) {
            EmptyIllustrationType.FOLDER, EmptyIllustrationType.ERROR_FOLDER, EmptyIllustrationType.RECENT, EmptyIllustrationType.LOCK -> {
                val folderPath = Path().apply {
                    val l = w * 0.18f
                    val r = w * 0.82f
                    val t = h * 0.24f
                    val b = h * 0.76f
                    val cr = w * 0.065f
                    moveTo(l + cr, t)
                    lineTo(w * 0.42f, t)
                    cubicTo(w * 0.46f, t, w * 0.49f, h * 0.32f, w * 0.54f, h * 0.32f)
                    lineTo(r - cr, h * 0.32f)
                    quadraticTo(r, h * 0.32f, r, h * 0.32f + cr)
                    lineTo(r, b - cr)
                    quadraticTo(r, b, r - cr, b)
                    lineTo(l + cr, b)
                    quadraticTo(l, b, l, b - cr)
                    lineTo(l, t + cr)
                    quadraticTo(l, t, l + cr, t)
                    close()
                }
                drawPath(
                    path = folderPath,
                    brush = Brush.verticalGradient(listOf(greyTop, greyBottom))
                )

                val badgeCenter = Offset(w * 0.68f, h * 0.66f)
                val badgeR = w * 0.135f
                drawCircle(color = cardFill, radius = badgeR + 4f, center = badgeCenter)
                when (type) {
                    EmptyIllustrationType.FOLDER -> {
                        drawCircle(color = colors.accent.copy(alpha = 0.16f), radius = badgeR, center = badgeCenter)
                        drawLine(colors.accent, Offset(badgeCenter.x - badgeR * 0.4f, badgeCenter.y), Offset(badgeCenter.x + badgeR * 0.4f, badgeCenter.y), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawLine(colors.accent, Offset(badgeCenter.x, badgeCenter.y - badgeR * 0.4f), Offset(badgeCenter.x, badgeCenter.y + badgeR * 0.4f), strokeWidth = 5f, cap = StrokeCap.Round)
                    }
                    EmptyIllustrationType.ERROR_FOLDER -> {
                        drawCircle(color = colors.destructive, radius = badgeR, center = badgeCenter)
                        drawLine(Color.White, Offset(badgeCenter.x, badgeCenter.y - badgeR * 0.40f), Offset(badgeCenter.x, badgeCenter.y + badgeR * 0.12f), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawCircle(Color.White, radius = 3.2f, center = Offset(badgeCenter.x, badgeCenter.y + badgeR * 0.38f))
                    }
                    EmptyIllustrationType.RECENT -> {
                        drawCircle(color = colors.accent, radius = badgeR, center = badgeCenter)
                        drawLine(Color.White, badgeCenter, Offset(badgeCenter.x, badgeCenter.y - badgeR * 0.45f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                        drawLine(Color.White, badgeCenter, Offset(badgeCenter.x + badgeR * 0.38f, badgeCenter.y + badgeR * 0.15f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                    }
                    else -> {
                        drawCircle(color = colors.accent, radius = badgeR, center = badgeCenter)
                        drawCircle(Color.White, radius = badgeR * 0.28f, center = badgeCenter)
                    }
                }
            }

            EmptyIllustrationType.STAR -> {
                val cx = w * 0.5f
                val cy = h * 0.48f
                val outerR = w * 0.28f
                val innerR = w * 0.125f
                val star = Path().apply {
                    for (i in 0 until 10) {
                        val angle = Math.toRadians((-90 + i * 36).toDouble())
                        val r = if (i % 2 == 0) outerR else innerR
                        val x = cx + (r * kotlin.math.cos(angle)).toFloat()
                        val y = cy + (r * kotlin.math.sin(angle)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(
                    path = star,
                    brush = Brush.verticalGradient(listOf(colors.accentGradientStart, colors.accentGradientEnd))
                )
            }

            EmptyIllustrationType.TRASH -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(greyTop, greyBottom)),
                    topLeft = Offset(w * 0.30f, h * 0.34f),
                    size = Size(w * 0.40f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )
                drawRoundRect(
                    color = colors.accent,
                    topLeft = Offset(w * 0.24f, h * 0.25f),
                    size = Size(w * 0.52f, h * 0.07f),
                    cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
                )
                drawRoundRect(
                    color = colors.accent,
                    topLeft = Offset(w * 0.41f, h * 0.19f),
                    size = Size(w * 0.18f, h * 0.06f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                for (dx in listOf(0.41f, 0.50f, 0.59f)) {
                    drawLine(
                        color = cardFill,
                        start = Offset(w * dx, h * 0.43f),
                        end = Offset(w * dx, h * 0.68f),
                        strokeWidth = w * 0.032f,
                        cap = StrokeCap.Round
                    )
                }
            }

            EmptyIllustrationType.SEARCH -> {
                val lensCenter = Offset(w * 0.46f, h * 0.44f)
                val lensR = w * 0.22f
                drawCircle(color = colors.accent.copy(alpha = 0.14f), radius = lensR, center = lensCenter)
                drawCircle(color = colors.accent, radius = lensR, center = lensCenter, style = Stroke(width = w * 0.055f))
                drawLine(
                    color = colors.accent,
                    start = Offset(lensCenter.x + lensR * 0.72f, lensCenter.y + lensR * 0.72f),
                    end = Offset(w * 0.76f, h * 0.75f),
                    strokeWidth = w * 0.065f,
                    cap = StrokeCap.Round
                )
                // Question mark hook inside lens
                drawArc(
                    color = colors.accent,
                    startAngle = 190f,
                    sweepAngle = 230f,
                    useCenter = false,
                    topLeft = Offset(lensCenter.x - w * 0.055f, lensCenter.y - w * 0.085f),
                    size = Size(w * 0.11f, w * 0.10f),
                    style = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
                )
                drawCircle(color = colors.accent, radius = w * 0.018f, center = Offset(lensCenter.x, lensCenter.y + w * 0.075f))
            }
        }
    }
}
