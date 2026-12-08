package com.minimaltv.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.minimaltv.launcher.model.DeviceType

/**
 * Crisp custom vector emblems drawn in Compose Canvas for each hardware device profile.
 * Scales cleanly from small preview chips up to full Top Shelf ambient watermarks.
 */
@Composable
fun DeviceEmblemArtwork(
    deviceType: DeviceType,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    monochrome: Boolean = false
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val tint = if (monochrome) Color.White.copy(alpha = alpha) else Color.White.copy(alpha = 0.94f * alpha)
        val accent = if (monochrome) Color.White.copy(alpha = 0.55f * alpha) else deviceType.accentColor.copy(alpha = alpha)

        when (deviceType) {
            DeviceType.PLAYSTATION_5 -> drawPlayStationEmblem(tint, accent, alpha)
            DeviceType.NINTENDO_SWITCH -> drawNintendoSwitchEmblem(tint, alpha, monochrome)
            DeviceType.XBOX -> drawXboxEmblem(tint, accent, alpha)
            DeviceType.GAME_CONSOLE -> drawGameConsoleEmblem(tint, accent)
            DeviceType.APPLE_TV -> drawAppleTvEmblem(tint, alpha)
            DeviceType.PC_MAC -> drawMacPcEmblem(tint, accent)
            DeviceType.CABLE_IPTV -> drawCableBoxEmblem(tint, accent)
            DeviceType.BLURAY -> drawBluRayEmblem(tint, accent)
            DeviceType.SOUNDBAR_AVR -> drawSoundbarEmblem(tint, accent)
            DeviceType.RETRO_CONSOLE -> drawRetroEmblem(tint, accent)
            DeviceType.STREAMING_STICK -> drawStreamingEmblem(tint, accent)
            DeviceType.GENERIC_HDMI -> drawHdmiEmblem(tint, accent)
        }
    }
}

private fun DrawScope.drawPlayStationEmblem(tint: Color, accent: Color, alpha: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)
    val stroke = Stroke(width = unit * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Four iconic minimalist geometric symbols arranged cleanly: △ ○ × □
    val spacing = unit * 0.34f
    val r = unit * 0.105f
    val startX = cx - spacing * 1.5f

    // Triangle
    val tx = startX
    val triPath = Path().apply {
        moveTo(tx, cy - r)
        lineTo(tx + r * 1.08f, cy + r * 0.9f)
        lineTo(tx - r * 1.08f, cy + r * 0.9f)
        close()
    }
    drawPath(triPath, color = tint, style = stroke)

    // Circle
    val ox = startX + spacing
    drawCircle(color = tint, radius = r, center = Offset(ox, cy), style = stroke)

    // Cross
    val xx = startX + spacing * 2f
    val xr = r * 0.88f
    drawLine(accent, Offset(xx - xr, cy - xr), Offset(xx + xr, cy + xr), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(accent, Offset(xx + xr, cy - xr), Offset(xx - xr, cy + xr), strokeWidth = stroke.width, cap = StrokeCap.Round)

    // Square
    val sx = startX + spacing * 3f
    drawRoundRect(
        color = tint,
        topLeft = Offset(sx - r * 0.9f, cy - r * 0.9f),
        size = Size(r * 1.8f, r * 1.8f),
        cornerRadius = CornerRadius(unit * 0.025f),
        style = stroke
    )

    // Subtle light bar beneath (signature PS5 DualSense / console glow)
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, accent.copy(alpha = 0.85f * alpha), Color.Transparent)
        ),
        start = Offset(cx - unit * 0.65f, cy + unit * 0.28f),
        end = Offset(cx + unit * 0.65f, cy + unit * 0.28f),
        strokeWidth = unit * 0.032f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawNintendoSwitchEmblem(tint: Color, alpha: Float, monochrome: Boolean) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)

    val leftRed = if (monochrome) tint else Color(0xFFFF3B4E).copy(alpha = alpha)
    val rightBlue = if (monochrome) tint.copy(alpha = 0.72f) else Color(0xFF0AB9E6).copy(alpha = alpha)

    val halfW = unit * 0.34f
    val h = unit * 0.68f
    val gap = unit * 0.07f
    val cr = unit * 0.16f

    // Left Joy-Con (filled silhouette with dark analog stick cutout)
    val leftRect = Offset(cx - halfW - gap / 2f, cy - h / 2f)
    val leftPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = leftRect.x,
                top = leftRect.y,
                right = leftRect.x + halfW,
                bottom = leftRect.y + h,
                topLeftCornerRadius = CornerRadius(cr, cr),
                bottomLeftCornerRadius = CornerRadius(cr, cr),
                topRightCornerRadius = CornerRadius(unit * 0.035f, unit * 0.035f),
                bottomRightCornerRadius = CornerRadius(unit * 0.035f, unit * 0.035f)
            )
        )
    }
    drawPath(leftPath, color = leftRed)
    drawCircle(
        color = Color(0xFF140D12).copy(alpha = 0.88f * alpha),
        radius = unit * 0.072f,
        center = Offset(leftRect.x + halfW * 0.52f, cy - h * 0.17f)
    )

    // Right Joy-Con (sleek outline + analog stick dot)
    val rightRect = Offset(cx + gap / 2f, cy - h / 2f)
    val rightPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = rightRect.x,
                top = rightRect.y,
                right = rightRect.x + halfW,
                bottom = rightRect.y + h,
                topLeftCornerRadius = CornerRadius(unit * 0.035f, unit * 0.035f),
                bottomLeftCornerRadius = CornerRadius(unit * 0.035f, unit * 0.035f),
                topRightCornerRadius = CornerRadius(cr, cr),
                bottomRightCornerRadius = CornerRadius(cr, cr)
            )
        )
    }
    drawPath(rightPath, color = rightBlue)
    drawCircle(
        color = Color(0xFF0B141D).copy(alpha = 0.88f * alpha),
        radius = unit * 0.072f,
        center = Offset(rightRect.x + halfW * 0.48f, cy + h * 0.14f)
    )
}

private fun DrawScope.drawXboxEmblem(tint: Color, accent: Color, alpha: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)

    // Left: Iconic Xbox sphere with curved green X
    val sphereR = unit * 0.27f
    val sx = cx - unit * 0.44f
    val sw = sphereR * 0.22f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.34f * alpha), Color.Transparent),
            center = Offset(sx, cy),
            radius = sphereR * 1.65f
        ),
        radius = sphereR * 1.65f,
        center = Offset(sx, cy)
    )

    drawCircle(
        color = tint.copy(alpha = 0.94f * alpha),
        radius = sphereR,
        center = Offset(sx, cy),
        style = Stroke(width = sw * 0.85f)
    )

    val leftArc = Path().apply {
        moveTo(sx - sphereR * 0.58f, cy - sphereR * 0.56f)
        quadraticTo(sx, cy - sphereR * 0.06f, sx + sphereR * 0.62f, cy + sphereR * 0.58f)
    }
    val rightArc = Path().apply {
        moveTo(sx + sphereR * 0.58f, cy - sphereR * 0.56f)
        quadraticTo(sx, cy - sphereR * 0.06f, sx - sphereR * 0.62f, cy + sphereR * 0.58f)
    }
    drawPath(leftArc, color = accent, style = Stroke(width = sw, cap = StrokeCap.Round))
    drawPath(rightArc, color = accent, style = Stroke(width = sw, cap = StrokeCap.Round))

    // Right: Crisp explicit geometric "XBOX" wordmark
    val letterH = unit * 0.26f
    val letterW = unit * 0.16f
    val gap = unit * 0.065f
    val lStroke = Stroke(width = unit * 0.046f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val top = cy - letterH / 2f
    val bot = cy + letterH / 2f
    var x = cx - unit * 0.06f

    // X
    drawLine(tint, Offset(x, top), Offset(x + letterW, bot), strokeWidth = lStroke.width, cap = StrokeCap.Round)
    drawLine(tint, Offset(x + letterW, top), Offset(x, bot), strokeWidth = lStroke.width, cap = StrokeCap.Round)
    x += letterW + gap

    // B
    drawLine(tint, Offset(x, top), Offset(x, bot), strokeWidth = lStroke.width, cap = StrokeCap.Round)
    val bTop = Path().apply {
        moveTo(x, top)
        lineTo(x + letterW * 0.55f, top)
        cubicTo(x + letterW, top, x + letterW, cy, x + letterW * 0.55f, cy)
        lineTo(x, cy)
    }
    val bBot = Path().apply {
        moveTo(x, cy)
        lineTo(x + letterW * 0.62f, cy)
        cubicTo(x + letterW * 1.05f, cy, x + letterW * 1.05f, bot, x + letterW * 0.62f, bot)
        lineTo(x, bot)
    }
    drawPath(bTop, color = tint, style = lStroke)
    drawPath(bBot, color = tint, style = lStroke)
    x += letterW + gap

    // O
    drawRoundRect(
        color = tint,
        topLeft = Offset(x, top),
        size = Size(letterW, letterH),
        cornerRadius = CornerRadius(letterW * 0.48f, letterW * 0.48f),
        style = lStroke
    )
    x += letterW + gap

    // X
    drawLine(tint, Offset(x, top), Offset(x + letterW, bot), strokeWidth = lStroke.width, cap = StrokeCap.Round)
    drawLine(tint, Offset(x + letterW, top), Offset(x, bot), strokeWidth = lStroke.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawGameConsoleEmblem(tint: Color, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)
    val w = unit * 0.96f
    val h = unit * 0.50f
    val sw = unit * 0.055f

    // Sleek minimalist modern gamepad body
    drawRoundRect(
        color = tint,
        topLeft = Offset(cx - w / 2f, cy - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.48f),
        style = Stroke(width = sw)
    )

    // Left D-pad
    val lx = cx - w * 0.24f
    val arm = unit * 0.105f
    drawLine(tint, Offset(lx - arm, cy), Offset(lx + arm, cy), strokeWidth = sw * 0.95f, cap = StrokeCap.Round)
    drawLine(tint, Offset(lx, cy - arm), Offset(lx, cy + arm), strokeWidth = sw * 0.95f, cap = StrokeCap.Round)

    // Right diamond action buttons
    val rx = cx + w * 0.23f
    val br = unit * 0.042f
    val offset = unit * 0.095f
    drawCircle(accent, radius = br, center = Offset(rx, cy - offset))
    drawCircle(tint, radius = br, center = Offset(rx + offset, cy))
    drawCircle(accent, radius = br, center = Offset(rx, cy + offset))
    drawCircle(tint, radius = br, center = Offset(rx - offset, cy))
}

private fun DrawScope.drawAppleTvEmblem(tint: Color, alpha: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)
    val logoColor = tint.copy(alpha = 0.96f * alpha)

    // Proper Apple silhouette (smooth cubic Bezier outline with leaf + right-side bite)
    // Normalized in a 0..1 box, scaled to appleSize and placed left of "tv"
    val appleH = unit * 0.56f
    val appleW = appleH * 0.84f
    val ax = cx - unit * 0.50f
    val ay = cy - appleH * 0.48f

    fun pt(nx: Float, ny: Float) = Offset(ax + nx * appleW, ay + ny * appleH)

    // Apple leaf (top right of stem dip)
    val leafPath = Path().apply {
        val p0 = pt(0.50f, 0.21f)
        moveTo(p0.x, p0.y)
        val c1 = pt(0.51f, 0.08f)
        val c2 = pt(0.62f, 0.00f)
        val p1 = pt(0.73f, 0.00f)
        cubicTo(c1.x, c1.y, c2.x, c2.y, p1.x, p1.y)
        val c3 = pt(0.73f, 0.13f)
        val c4 = pt(0.62f, 0.22f)
        cubicTo(c3.x, c3.y, c4.x, c4.y, p0.x, p0.y)
        close()
    }
    drawPath(leafPath, color = logoColor)

    // Apple body with classic right bite & bottom twin lobes
    val bodyPath = Path().apply {
        val topDip = pt(0.50f, 0.30f)
        moveTo(topDip.x, topDip.y)

        // Right upper lobe to top of bite
        cubicTo(
            pt(0.62f, 0.22f).x, pt(0.62f, 0.22f).y,
            pt(0.84f, 0.23f).x, pt(0.84f, 0.23f).y,
            pt(0.92f, 0.37f).x, pt(0.92f, 0.37f).y
        )
        // Bite concave curve inward
        cubicTo(
            pt(0.77f, 0.44f).x, pt(0.77f, 0.44f).y,
            pt(0.77f, 0.67f).x, pt(0.77f, 0.67f).y,
            pt(0.94f, 0.73f).x, pt(0.94f, 0.73f).y
        )
        // Lower right curve to right bottom lobe
        cubicTo(
            pt(0.88f, 0.88f).x, pt(0.88f, 0.88f).y,
            pt(0.77f, 1.00f).x, pt(0.77f, 1.00f).y,
            pt(0.65f, 1.00f).x, pt(0.65f, 1.00f).y
        )
        // Bottom center dimple
        cubicTo(
            pt(0.57f, 1.00f).x, pt(0.57f, 1.00f).y,
            pt(0.55f, 0.95f).x, pt(0.55f, 0.95f).y,
            pt(0.50f, 0.95f).x, pt(0.50f, 0.95f).y
        )
        // Bottom left lobe
        cubicTo(
            pt(0.45f, 0.95f).x, pt(0.45f, 0.95f).y,
            pt(0.42f, 1.00f).x, pt(0.42f, 1.00f).y,
            pt(0.35f, 1.00f).x, pt(0.35f, 1.00f).y
        )
        // Left flank sweeping upward
        cubicTo(
            pt(0.18f, 1.00f).x, pt(0.18f, 1.00f).y,
            pt(0.02f, 0.76f).x, pt(0.02f, 0.76f).y,
            pt(0.02f, 0.54f).x, pt(0.02f, 0.54f).y
        )
        // Upper left shoulder back to stem dip
        cubicTo(
            pt(0.02f, 0.30f).x, pt(0.02f, 0.30f).y,
            pt(0.19f, 0.22f).x, pt(0.19f, 0.22f).y,
            pt(0.32f, 0.24f).x, pt(0.32f, 0.24f).y
        )
        cubicTo(
            pt(0.40f, 0.25f).x, pt(0.40f, 0.25f).y,
            pt(0.44f, 0.30f).x, pt(0.44f, 0.30f).y,
            topDip.x, topDip.y
        )
        close()
    }
    drawPath(bodyPath, color = logoColor)

    // Clean SF-style rounded "tv" wordmark right beside the Apple logo
    val sw = unit * 0.068f
    val tStroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val tvTop = cy - unit * 0.20f
    val tvMid = cy - unit * 0.08f
    val tvBot = cy + unit * 0.24f

    // 't' with subtle rounded bottom hook
    val tx = cx + unit * 0.08f
    val tPath = Path().apply {
        moveTo(tx, tvTop)
        lineTo(tx, tvBot - unit * 0.07f)
        quadraticTo(tx, tvBot, tx + unit * 0.07f, tvBot)
        lineTo(tx + unit * 0.10f, tvBot)
    }
    drawPath(tPath, color = logoColor, style = tStroke)
    drawLine(
        color = logoColor,
        start = Offset(tx - unit * 0.07f, tvMid),
        end = Offset(tx + unit * 0.10f, tvMid),
        strokeWidth = sw,
        cap = StrokeCap.Round
    )

    // 'v'
    val vx = cx + unit * 0.26f
    val vw = unit * 0.24f
    val vPath = Path().apply {
        moveTo(vx, tvMid)
        lineTo(vx + vw * 0.5f, tvBot)
        lineTo(vx + vw, tvMid)
    }
    drawPath(vPath, color = logoColor, style = tStroke)
}

private fun DrawScope.drawMacPcEmblem(tint: Color, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)
    val w = unit * 0.92f
    val h = unit * 0.56f
    val sw = unit * 0.052f

    // Thin-bezel Studio Display frame
    val top = cy - h * 0.58f
    drawRoundRect(
        color = tint,
        topLeft = Offset(cx - w / 2f, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(unit * 0.08f),
        style = Stroke(width = sw)
    )
    // Subtle screen sheen line
    drawLine(
        color = accent.copy(alpha = 0.7f),
        start = Offset(cx - w * 0.30f, top + h * 0.26f),
        end = Offset(cx - w * 0.06f, top + h * 0.26f),
        strokeWidth = sw * 0.75f,
        cap = StrokeCap.Round
    )
    // Stand neck & base
    val standTop = top + h
    drawLine(tint, Offset(cx, standTop), Offset(cx, standTop + unit * 0.16f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(
        tint,
        Offset(cx - unit * 0.22f, standTop + unit * 0.16f),
        Offset(cx + unit * 0.22f, standTop + unit * 0.16f),
        strokeWidth = sw,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawCableBoxEmblem(tint: Color, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)
    val w = unit * 0.94f
    val h = unit * 0.32f
    val sw = unit * 0.052f

    // Sleek set-top chassis
    drawRoundRect(
        color = tint,
        topLeft = Offset(cx - w / 2f, cy + unit * 0.02f),
        size = Size(w, h),
        cornerRadius = CornerRadius(unit * 0.09f),
        style = Stroke(width = sw)
    )
    // Front power LED dot
    drawCircle(color = accent, radius = unit * 0.045f, center = Offset(cx + w * 0.30f, cy + unit * 0.18f))
    // Subtle signal arcs rising above
    for (i in 1..2) {
        val arcR = unit * (0.14f + i * 0.12f)
        drawArc(
            color = accent.copy(alpha = 1f - i * 0.24f),
            startAngle = -140f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(cx - arcR, cy + unit * 0.02f - arcR),
            size = Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = sw * 0.8f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawBluRayEmblem(tint: Color, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(size.width, size.height) * 0.34f
    val sw = r * 0.16f

    drawCircle(color = tint, radius = r, center = Offset(cx, cy), style = Stroke(width = sw))
    drawCircle(color = tint, radius = r * 0.30f, center = Offset(cx, cy), style = Stroke(width = sw * 0.85f))
    // Optical sheen arc
    drawArc(
        color = accent,
        startAngle = -55f,
        sweepAngle = 65f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.65f, cy - r * 0.65f),
        size = Size(r * 1.3f, r * 1.3f),
        style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawSoundbarEmblem(tint: Color, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)
    val w = unit * 1.05f
    val h = unit * 0.22f
    val sw = unit * 0.052f

    // Horizontal soundbar body
    drawRoundRect(
        color = tint,
        topLeft = Offset(cx - w / 2f, cy + unit * 0.08f),
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f),
        style = Stroke(width = sw)
    )
    // Symmetrical EQ/acoustic bars above
    val heights = listOf(0.14f, 0.26f, 0.36f, 0.26f, 0.14f)
    val barSpacing = unit * 0.14f
    val startX = cx - barSpacing * 2f
    heights.forEachIndexed { idx, factor ->
        val bx = startX + idx * barSpacing
        drawLine(
            color = if (idx == 2) accent else tint.copy(alpha = 0.78f),
            start = Offset(bx, cy - unit * 0.04f),
            end = Offset(bx, cy - unit * (0.04f + factor)),
            strokeWidth = sw * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawRetroEmblem(tint: Color, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)
    val sw = unit * 0.065f

    // Classic D-pad on left
    val dx = cx - unit * 0.22f
    val arm = unit * 0.16f
    drawLine(tint, Offset(dx - arm, cy), Offset(dx + arm, cy), strokeWidth = sw * 1.35f, cap = StrokeCap.Round)
    drawLine(tint, Offset(dx, cy - arm), Offset(dx, cy + arm), strokeWidth = sw * 1.35f, cap = StrokeCap.Round)

    // Classic angled B / A buttons on right
    drawCircle(color = accent, radius = unit * 0.085f, center = Offset(cx + unit * 0.15f, cy + unit * 0.08f))
    drawCircle(color = tint, radius = unit * 0.085f, center = Offset(cx + unit * 0.33f, cy - unit * 0.08f))
}

private fun DrawScope.drawStreamingEmblem(tint: Color, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)
    val sw = unit * 0.055f

    // Minimalist cast / play waves
    val originX = cx - unit * 0.24f
    val originY = cy + unit * 0.22f
    drawCircle(color = accent, radius = unit * 0.065f, center = Offset(originX, originY))

    for (i in 1..3) {
        val r = unit * (0.16f * i)
        drawArc(
            color = if (i == 1) accent else tint.copy(alpha = 1f - i * 0.18f),
            startAngle = -90f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(originX - r, originY - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawHdmiEmblem(tint: Color, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minOf(size.width, size.height)
    val w = unit * 0.88f
    val h = unit * 0.36f
    val sw = unit * 0.052f

    // Precision HDMI trapezoid silhouette
    val path = Path().apply {
        moveTo(cx - w / 2f, cy - h / 2f)
        lineTo(cx + w / 2f, cy - h / 2f)
        lineTo(cx + w / 2f, cy + h * 0.12f)
        lineTo(cx + w * 0.34f, cy + h / 2f)
        lineTo(cx - w * 0.34f, cy + h / 2f)
        lineTo(cx - w / 2f, cy + h * 0.12f)
        close()
    }
    drawPath(path, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
    drawLine(
        color = accent,
        start = Offset(cx - w * 0.26f, cy),
        end = Offset(cx + w * 0.26f, cy),
        strokeWidth = sw * 0.9f,
        cap = StrokeCap.Round
    )
}
