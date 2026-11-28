package com.streamcontrol.tvremote.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object RemoteIcons {

    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 1f,
                stroke = null,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.NonZero,
                pathBuilder = block
            )
        }.build()
    }

    val Tv: ImageVector = icon("Tv") {
        moveTo(21f, 3f); horizontalLineTo(3f)
        curveTo(1.9f, 3f, 1f, 3.9f, 1f, 5f); verticalLineTo(17f)
        curveTo(1f, 18.1f, 1.9f, 19f, 3f, 19f); horizontalLineTo(8f); verticalLineTo(21f)
        horizontalLineTo(16f); verticalLineTo(19f); horizontalLineTo(21f)
        curveTo(22.1f, 19f, 22.99f, 18.1f, 22.99f, 17f); lineTo(23f, 5f)
        curveTo(23f, 3.9f, 22.1f, 3f, 21f, 3f); close()
        moveTo(21f, 17f); horizontalLineTo(3f); verticalLineTo(5f); horizontalLineTo(21f); verticalLineTo(17f); close()
    }

    val ExpandMore: ImageVector = icon("ExpandMore") {
        moveTo(16.59f, 8.59f); lineTo(12f, 13.17f); lineTo(7.41f, 8.59f)
        lineTo(6f, 10f); lineTo(12f, 16f); lineTo(18f, 10f); close()
    }

    val Keyboard: ImageVector = icon("Keyboard") {
        moveTo(20f, 5f); horizontalLineTo(4f)
        curveTo(2.9f, 5f, 2.01f, 5.9f, 2.01f, 7f); lineTo(2f, 17f)
        curveTo(2f, 18.1f, 2.9f, 19f, 4f, 19f); horizontalLineTo(20f)
        curveTo(21.1f, 19f, 22f, 18.1f, 22f, 17f); verticalLineTo(7f)
        curveTo(22f, 5.9f, 21.1f, 5f, 20f, 5f); close()
        moveTo(11f, 8f); horizontalLineTo(13f); verticalLineTo(10f); horizontalLineTo(11f); verticalLineTo(8f); close()
        moveTo(11f, 11f); horizontalLineTo(13f); verticalLineTo(13f); horizontalLineTo(11f); verticalLineTo(11f); close()
        moveTo(8f, 8f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(8f); verticalLineTo(8f); close()
        moveTo(8f, 11f); horizontalLineTo(10f); verticalLineTo(13f); horizontalLineTo(8f); verticalLineTo(11f); close()
        moveTo(5f, 11f); horizontalLineTo(7f); verticalLineTo(13f); horizontalLineTo(5f); verticalLineTo(11f); close()
        moveTo(5f, 8f); horizontalLineTo(7f); verticalLineTo(10f); horizontalLineTo(5f); verticalLineTo(8f); close()
        moveTo(8f, 17f); verticalLineTo(15f); horizontalLineTo(16f); verticalLineTo(17f); horizontalLineTo(8f); close()
        moveTo(14f, 13f); verticalLineTo(11f); horizontalLineTo(16f); verticalLineTo(13f); horizontalLineTo(14f); close()
        moveTo(14f, 10f); verticalLineTo(8f); horizontalLineTo(16f); verticalLineTo(10f); horizontalLineTo(14f); close()
        moveTo(17f, 13f); verticalLineTo(11f); horizontalLineTo(19f); verticalLineTo(13f); horizontalLineTo(17f); close()
        moveTo(17f, 10f); verticalLineTo(8f); horizontalLineTo(19f); verticalLineTo(10f); horizontalLineTo(17f); close()
    }

    val Power: ImageVector = icon("Power") {
        moveTo(13f, 3f); horizontalLineTo(11f); verticalLineTo(13f); horizontalLineTo(13f); verticalLineTo(3f); close()
        moveTo(17.83f, 5.17f); lineTo(16.41f, 6.59f)
        curveTo(17.99f, 7.86f, 19f, 9.81f, 19f, 12f)
        curveTo(19f, 15.87f, 15.87f, 19f, 12f, 19f)
        curveTo(8.13f, 19f, 5f, 15.87f, 5f, 12f)
        curveTo(5f, 9.81f, 6.01f, 7.86f, 7.58f, 6.58f); lineTo(6.17f, 5.17f)
        curveTo(4.23f, 6.82f, 3f, 9.26f, 3f, 12f)
        curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
        curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
        curveTo(21f, 9.26f, 19.77f, 6.82f, 17.83f, 5.17f); close()
    }

    val MoreVert: ImageVector = icon("MoreVert") {
        moveTo(12f, 8f); curveTo(13.1f, 8f, 14f, 7.1f, 14f, 6f); curveTo(14f, 4.9f, 13.1f, 4f, 12f, 4f)
        curveTo(10.9f, 4f, 10f, 4.9f, 10f, 6f); curveTo(10f, 7.1f, 10.9f, 8f, 12f, 8f); close()
        moveTo(12f, 10f); curveTo(10.9f, 10f, 10f, 10.9f, 10f, 12f); curveTo(10f, 13.1f, 10.9f, 14f, 12f, 14f)
        curveTo(13.1f, 14f, 14f, 13.1f, 14f, 12f); curveTo(14f, 10.9f, 13.1f, 10f, 12f, 10f); close()
        moveTo(12f, 16f); curveTo(10.9f, 16f, 10f, 16.9f, 10f, 18f); curveTo(10f, 19.1f, 10.9f, 20f, 12f, 20f)
        curveTo(13.1f, 20f, 14f, 19.1f, 14f, 18f); curveTo(14f, 16.9f, 13.1f, 16f, 12f, 16f); close()
    }

    val Gamepad: ImageVector = icon("Gamepad") {
        moveTo(15f, 7.5f); verticalLineTo(2f); horizontalLineTo(9f); verticalLineTo(7.5f); lineTo(12f, 10.5f); lineTo(15f, 7.5f); close()
        moveTo(7.5f, 9f); horizontalLineTo(2f); verticalLineTo(15f); horizontalLineTo(7.5f); lineTo(10.5f, 12f); lineTo(7.5f, 9f); close()
        moveTo(9f, 16.5f); verticalLineTo(22f); horizontalLineTo(15f); verticalLineTo(16.5f); lineTo(12f, 13.5f); lineTo(9f, 16.5f); close()
        moveTo(16.5f, 9f); lineTo(13.5f, 12f); lineTo(16.5f, 15f); horizontalLineTo(22f); verticalLineTo(9f); horizontalLineTo(16.5f); close()
    }

    val TouchApp: ImageVector = icon("TouchApp") {
        moveTo(9f, 11.24f); verticalLineTo(7.5f)
        curveTo(9f, 6.12f, 10.12f, 5f, 11.5f, 5f)
        curveTo(12.88f, 5f, 14f, 6.12f, 14f, 7.5f); verticalLineTo(11.24f)
        curveTo(15.21f, 10.43f, 16f, 9.06f, 16f, 7.5f)
        curveTo(16f, 5.01f, 13.99f, 3f, 11.5f, 3f)
        curveTo(9.01f, 3f, 7f, 5.01f, 7f, 7.5f)
        curveTo(7f, 9.06f, 7.79f, 10.43f, 9f, 11.24f); close()
        moveTo(18.84f, 15.87f); lineTo(14.3f, 13.61f)
        curveTo(14.13f, 13.54f, 13.95f, 13.5f, 13.76f, 13.5f); horizontalLineTo(13f); verticalLineTo(7.5f)
        curveTo(13f, 6.67f, 12.33f, 6f, 11.5f, 6f)
        curveTo(10.67f, 6f, 10f, 6.67f, 10f, 7.5f); verticalLineTo(18.24f); lineTo(6.57f, 17.52f)
        curveTo(6.2f, 17.44f, 5.81f, 17.55f, 5.54f, 17.83f); lineTo(4.75f, 18.63f); lineTo(9.69f, 23.57f)
        curveTo(9.96f, 23.84f, 10.34f, 24f, 10.75f, 24f); horizontalLineTo(17.54f)
        curveTo(18.29f, 24f, 18.87f, 23.45f, 18.98f, 22.72f); lineTo(19.73f, 17.45f)
        curveTo(19.83f, 16.78f, 19.45f, 16.17f, 18.84f, 15.87f); close()
    }

    val ChevronUp: ImageVector = icon("ChevronUp") {
        moveTo(7.41f, 15.41f); lineTo(12f, 10.83f); lineTo(16.59f, 15.41f)
        lineTo(18f, 14f); lineTo(12f, 8f); lineTo(6f, 14f); close()
    }

    val ChevronDown: ImageVector = icon("ChevronDown") {
        moveTo(7.41f, 8.59f); lineTo(12f, 13.17f); lineTo(16.59f, 8.59f)
        lineTo(18f, 10f); lineTo(12f, 16f); lineTo(6f, 10f); close()
    }

    val ChevronLeft: ImageVector = icon("ChevronLeft") {
        moveTo(15.41f, 16.59f); lineTo(10.83f, 12f); lineTo(15.41f, 7.41f)
        lineTo(14f, 6f); lineTo(8f, 12f); lineTo(14f, 18f); close()
    }

    val ChevronRight: ImageVector = icon("ChevronRight") {
        moveTo(8.59f, 16.59f); lineTo(13.17f, 12f); lineTo(8.59f, 7.41f)
        lineTo(10f, 6f); lineTo(16f, 12f); lineTo(10f, 18f); close()
    }

    val ArrowBack: ImageVector = icon("ArrowBack") {
        moveTo(20f, 11f); horizontalLineTo(7.83f); lineTo(13.42f, 5.41f)
        lineTo(12f, 4f); lineTo(4f, 12f); lineTo(12f, 20f)
        lineTo(13.41f, 18.59f); lineTo(7.83f, 13f); horizontalLineTo(20f); verticalLineTo(11f); close()
    }

    val Home: ImageVector = icon("Home") {
        moveTo(10f, 20f); verticalLineTo(14f); horizontalLineTo(14f); verticalLineTo(20f)
        horizontalLineTo(19f); verticalLineTo(12f); horizontalLineTo(22f); lineTo(12f, 3f)
        lineTo(2f, 12f); horizontalLineTo(5f); verticalLineTo(20f); horizontalLineTo(10f); close()
    }

    val Mic: ImageVector = icon("Mic") {
        moveTo(12f, 14f); curveTo(13.66f, 14f, 14.99f, 12.66f, 14.99f, 11f); lineTo(15f, 5f)
        curveTo(15f, 3.34f, 13.66f, 2f, 12f, 2f); curveTo(10.34f, 2f, 9f, 3.34f, 9f, 5f); verticalLineTo(11f)
        curveTo(9f, 12.66f, 10.34f, 14f, 12f, 14f); close()
        moveTo(17.3f, 11f); curveTo(17.3f, 14f, 14.76f, 16.1f, 12f, 16.1f)
        curveTo(9.24f, 16.1f, 6.7f, 14f, 6.7f, 11f); horizontalLineTo(5f)
        curveTo(5f, 14.41f, 7.72f, 17.23f, 11f, 17.72f); verticalLineTo(21f); horizontalLineTo(13f); verticalLineTo(17.72f)
        curveTo(16.28f, 17.23f, 19f, 14.41f, 19f, 11f); horizontalLineTo(17.3f); close()
    }

    val Widgets: ImageVector = icon("Widgets") {
        moveTo(13f, 13f); verticalLineTo(21f); horizontalLineTo(21f); verticalLineTo(13f); horizontalLineTo(13f); close()
        moveTo(3f, 21f); horizontalLineTo(11f); verticalLineTo(13f); horizontalLineTo(3f); verticalLineTo(21f); close()
        moveTo(3f, 3f); verticalLineTo(11f); horizontalLineTo(11f); verticalLineTo(3f); horizontalLineTo(3f); close()
        moveTo(16.66f, 1.69f); lineTo(11f, 7.34f); lineTo(16.66f, 13f); lineTo(22.32f, 7.34f); lineTo(16.66f, 1.69f); close()
    }

    val VolumeUp: ImageVector = icon("VolumeUp") {
        moveTo(3f, 9f); verticalLineTo(15f); horizontalLineTo(7f); lineTo(12f, 20f); verticalLineTo(4f); lineTo(7f, 9f); horizontalLineTo(3f); close()
        moveTo(16.5f, 12f); curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f); verticalLineTo(16.02f)
        curveTo(15.48f, 15.29f, 16.5f, 13.77f, 16.5f, 12f); close()
        moveTo(14f, 3.23f); verticalLineTo(5.29f)
        curveTo(16.89f, 6.15f, 19f, 8.83f, 19f, 12f)
        curveTo(19f, 15.17f, 16.89f, 17.85f, 14f, 18.71f); verticalLineTo(20.77f)
        curveTo(18.01f, 19.86f, 21f, 16.28f, 21f, 12f)
        curveTo(21f, 7.72f, 18.01f, 4.14f, 14f, 3.23f); close()
    }

    val VolumeOff: ImageVector = icon("VolumeOff") {
        moveTo(16.5f, 12f); curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f); verticalLineTo(10.18f); lineTo(16.45f, 12.63f)
        curveTo(16.48f, 12.43f, 16.5f, 12.22f, 16.5f, 12f); close()
        moveTo(19f, 12f); curveTo(19f, 12.94f, 18.8f, 13.82f, 18.46f, 14.64f); lineTo(19.97f, 16.15f)
        curveTo(20.63f, 14.91f, 21f, 13.5f, 21f, 12f)
        curveTo(21f, 7.72f, 18.01f, 4.14f, 14f, 3.23f); verticalLineTo(5.29f)
        curveTo(16.89f, 6.15f, 19f, 8.83f, 19f, 12f); close()
        moveTo(4.27f, 3f); lineTo(3f, 4.27f); lineTo(7.73f, 9f); horizontalLineTo(3f); verticalLineTo(15f)
        horizontalLineTo(7f); lineTo(12f, 20f); verticalLineTo(13.27f); lineTo(16.25f, 17.52f)
        curveTo(15.58f, 18.04f, 14.83f, 18.45f, 14f, 18.7f); verticalLineTo(20.76f)
        curveTo(15.38f, 20.45f, 16.63f, 19.81f, 17.69f, 18.95f); lineTo(19.73f, 21f); lineTo(21f, 19.73f)
        lineTo(12f, 10.73f); lineTo(4.27f, 3f); close()
        moveTo(12f, 4f); lineTo(9.91f, 6.09f); lineTo(12f, 8.18f); verticalLineTo(4f); close()
    }

    val Brightness6: ImageVector = icon("Brightness6") {
        moveTo(20f, 8.69f); verticalLineTo(4f); horizontalLineTo(15.31f); lineTo(12f, 0.69f)
        lineTo(8.69f, 4f); horizontalLineTo(4f); verticalLineTo(8.69f); lineTo(0.69f, 12f)
        lineTo(4f, 15.31f); verticalLineTo(20f); horizontalLineTo(8.69f); lineTo(12f, 23.31f)
        lineTo(15.31f, 20f); horizontalLineTo(20f); verticalLineTo(15.31f); lineTo(23.31f, 12f)
        lineTo(20f, 8.69f); close()
        moveTo(12f, 18f); verticalLineTo(6f)
        curveTo(15.31f, 6f, 18f, 8.69f, 18f, 12f)
        curveTo(18f, 15.31f, 15.31f, 18f, 12f, 18f); close()
    }

    val Input: ImageVector = icon("Input") {
        moveTo(21f, 3.01f); horizontalLineTo(3f)
        curveTo(1.9f, 3.01f, 1f, 3.9f, 1f, 5f); verticalLineTo(9f); horizontalLineTo(3f); verticalLineTo(4.99f)
        horizontalLineTo(21f); verticalLineTo(19.02f); horizontalLineTo(3f); verticalLineTo(15f); horizontalLineTo(1f); verticalLineTo(19.01f)
        curveTo(1f, 20.1f, 1.9f, 20.99f, 3f, 20.99f); horizontalLineTo(21f)
        curveTo(22.1f, 20.99f, 23f, 20.1f, 23f, 19.01f); verticalLineTo(5f)
        curveTo(23f, 3.9f, 22.1f, 3.01f, 21f, 3.01f); close()
        moveTo(11f, 16f); lineTo(15f, 12f); lineTo(11f, 8f); verticalLineTo(11f); horizontalLineTo(1f); verticalLineTo(13f); horizontalLineTo(11f); verticalLineTo(16f); close()
    }

    val Close: ImageVector = icon("Close") {
        moveTo(19f, 6.41f); lineTo(17.59f, 5f); lineTo(12f, 10.59f); lineTo(6.41f, 5f)
        lineTo(5f, 6.41f); lineTo(10.59f, 12f); lineTo(5f, 17.59f); lineTo(6.41f, 19f)
        lineTo(12f, 13.41f); lineTo(17.59f, 19f); lineTo(19f, 17.59f); lineTo(13.41f, 12f); close()
    }

    val FastRewind: ImageVector = icon("FastRewind") {
        moveTo(11f, 18f); verticalLineTo(6f); lineTo(2.5f, 12f); lineTo(11f, 18f); close()
        moveTo(11.5f, 12f); lineTo(20f, 18f); verticalLineTo(6f); lineTo(11.5f, 12f); close()
    }

    val Pause: ImageVector = icon("Pause") {
        moveTo(6f, 19f); horizontalLineTo(10f); verticalLineTo(5f); horizontalLineTo(6f); verticalLineTo(19f); close()
        moveTo(14f, 5f); verticalLineTo(19f); horizontalLineTo(18f); verticalLineTo(5f); horizontalLineTo(14f); close()
    }

    val PlayArrow: ImageVector = icon("PlayArrow") {
        moveTo(8f, 5f); verticalLineTo(19f); lineTo(19f, 12f); close()
    }

    val FastForward: ImageVector = icon("FastForward") {
        moveTo(4f, 18f); lineTo(12.5f, 12f); lineTo(4f, 6f); verticalLineTo(18f); close()
        moveTo(13f, 6f); verticalLineTo(18f); lineTo(21.5f, 12f); lineTo(13f, 6f); close()
    }

    val Subtitles: ImageVector = icon("Subtitles") {
        moveTo(20f, 4f); horizontalLineTo(4f); curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f); verticalLineTo(18f)
        curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f); horizontalLineTo(20f)
        curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f); verticalLineTo(6f)
        curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f); close()
        moveTo(4f, 12f); horizontalLineTo(8f); verticalLineTo(14f); horizontalLineTo(4f); verticalLineTo(12f); close()
        moveTo(14f, 18f); horizontalLineTo(4f); verticalLineTo(16f); horizontalLineTo(14f); verticalLineTo(18f); close()
        moveTo(20f, 18f); horizontalLineTo(16f); verticalLineTo(16f); horizontalLineTo(20f); verticalLineTo(18f); close()
        moveTo(20f, 14f); horizontalLineTo(10f); verticalLineTo(12f); horizontalLineTo(20f); verticalLineTo(14f); close()
    }

    val SmartDisplay: ImageVector = icon("SmartDisplay") {
        moveTo(20f, 4f); horizontalLineTo(4f); curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f); verticalLineTo(18f)
        curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f); horizontalLineTo(20f)
        curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f); verticalLineTo(6f)
        curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f); close()
        moveTo(9.5f, 16.5f); verticalLineTo(7.5f); lineTo(16.5f, 12f); lineTo(9.5f, 16.5f); close()
    }

    val Movie: ImageVector = icon("Movie") {
        moveTo(18f, 4f); lineTo(20f, 8f); horizontalLineTo(17f); lineTo(15f, 4f); horizontalLineTo(13f)
        lineTo(15f, 8f); horizontalLineTo(12f); lineTo(10f, 4f); horizontalLineTo(8f); lineTo(10f, 8f)
        horizontalLineTo(7f); lineTo(5f, 4f); horizontalLineTo(4f)
        curveTo(2.9f, 4f, 2.01f, 4.9f, 2.01f, 6f); lineTo(2f, 18f)
        curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f); horizontalLineTo(20f)
        curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f); verticalLineTo(4f); horizontalLineTo(18f); close()
    }

    val PlayCircle: ImageVector = icon("PlayCircle") {
        moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
        curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
        curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
        curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
        moveTo(10f, 16.5f); verticalLineTo(7.5f); lineTo(16f, 12f); lineTo(10f, 16.5f); close()
    }

    val LiveTv: ImageVector = icon("LiveTv") {
        moveTo(21f, 6f); horizontalLineTo(13.41f); lineTo(16.7f, 2.71f); lineTo(16f, 2f)
        lineTo(12f, 6f); lineTo(8f, 2f); lineTo(7.29f, 2.71f); lineTo(10.59f, 6f); horizontalLineTo(3f)
        curveTo(1.9f, 6f, 1f, 6.89f, 1f, 8f); verticalLineTo(20f)
        curveTo(1f, 21.1f, 1.9f, 22f, 3f, 22f); horizontalLineTo(21f)
        curveTo(22.1f, 22f, 23f, 21.1f, 23f, 20f); verticalLineTo(8f)
        curveTo(23f, 6.89f, 22.1f, 6f, 21f, 6f); close()
        moveTo(21f, 20f); horizontalLineTo(3f); verticalLineTo(8f); horizontalLineTo(21f); verticalLineTo(20f); close()
        moveTo(9f, 10f); verticalLineTo(18f); lineTo(16f, 14f); close()
    }

    val Bedtime: ImageVector = icon("Bedtime") {
        moveTo(12.34f, 2.02f)
        curveTo(6.59f, 1.82f, 2f, 6.42f, 2f, 12f)
        curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
        curveTo(15.71f, 22f, 18.95f, 19.98f, 20.66f, 16.98f)
        curveTo(13.51f, 16.73f, 8.57f, 8.55f, 12.34f, 2.02f); close()
    }

    val Tune: ImageVector = icon("Tune") {
        moveTo(3f, 17f); verticalLineTo(19f); horizontalLineTo(9f); verticalLineTo(17f); horizontalLineTo(3f); close()
        moveTo(3f, 5f); verticalLineTo(7f); horizontalLineTo(13f); verticalLineTo(5f); horizontalLineTo(3f); close()
        moveTo(13f, 21f); verticalLineTo(19f); horizontalLineTo(21f); verticalLineTo(17f); horizontalLineTo(13f); verticalLineTo(15f); horizontalLineTo(11f); verticalLineTo(21f); horizontalLineTo(13f); close()
        moveTo(7f, 9f); verticalLineTo(11f); horizontalLineTo(3f); verticalLineTo(13f); horizontalLineTo(7f); verticalLineTo(15f); horizontalLineTo(9f); verticalLineTo(9f); horizontalLineTo(7f); close()
        moveTo(21f, 13f); verticalLineTo(11f); horizontalLineTo(11f); verticalLineTo(13f); horizontalLineTo(21f); close()
        moveTo(15f, 9f); horizontalLineTo(17f); verticalLineTo(7f); horizontalLineTo(21f); verticalLineTo(5f); horizontalLineTo(17f); verticalLineTo(3f); horizontalLineTo(15f); verticalLineTo(9f); close()
    }

    val Speaker: ImageVector = icon("Speaker") {
        moveTo(17f, 2f); horizontalLineTo(7f); curveTo(5.9f, 2f, 5f, 2.9f, 5f, 4f); verticalLineTo(20f)
        curveTo(5f, 21.1f, 5.9f, 21.99f, 7f, 21.99f); lineTo(17f, 22f)
        curveTo(18.1f, 22f, 19f, 21.1f, 19f, 20f); verticalLineTo(4f)
        curveTo(19f, 2.9f, 18.1f, 2f, 17f, 2f); close()
        moveTo(12f, 4f); curveTo(13.1f, 4f, 14f, 4.9f, 14f, 6f); curveTo(14f, 7.11f, 13.1f, 8f, 12f, 8f)
        curveTo(10.9f, 8f, 10f, 7.11f, 10f, 6f); curveTo(10f, 4.9f, 10.9f, 4f, 12f, 4f); close()
        moveTo(12f, 20f); curveTo(9.79f, 20f, 8f, 18.21f, 8f, 16f); curveTo(8f, 13.79f, 9.79f, 12f, 12f, 12f)
        curveTo(14.21f, 12f, 16f, 13.79f, 16f, 16f); curveTo(16f, 18.21f, 14.21f, 20f, 12f, 20f); close()
    }

    val Dialpad: ImageVector = icon("Dialpad") {
        moveTo(12f, 19f); curveTo(10.9f, 19f, 10f, 19.9f, 10f, 21f); curveTo(10f, 22.1f, 10.9f, 23f, 12f, 23f)
        curveTo(13.1f, 23f, 14f, 22.1f, 14f, 21f); curveTo(14f, 19.9f, 13.1f, 19f, 12f, 19f); close()
        moveTo(6f, 1f); curveTo(4.9f, 1f, 4f, 1.9f, 4f, 3f); curveTo(4f, 4.1f, 4.9f, 5f, 6f, 5f)
        curveTo(7.1f, 5f, 8f, 4.1f, 8f, 3f); curveTo(8f, 1.9f, 7.1f, 1f, 6f, 1f); close()
        moveTo(6f, 7f); curveTo(4.9f, 7f, 4f, 7.9f, 4f, 9f); curveTo(4f, 10.1f, 4.9f, 11f, 6f, 11f)
        curveTo(7.1f, 11f, 8f, 10.1f, 8f, 9f); curveTo(8f, 7.9f, 7.1f, 7f, 6f, 7f); close()
        moveTo(6f, 13f); curveTo(4.9f, 13f, 4f, 13.9f, 4f, 15f); curveTo(4f, 16.1f, 4.9f, 17f, 6f, 17f)
        curveTo(7.1f, 17f, 8f, 16.1f, 8f, 15f); curveTo(8f, 13.9f, 7.1f, 13f, 6f, 13f); close()
        moveTo(18f, 5f); curveTo(19.1f, 5f, 20f, 4.1f, 20f, 3f); curveTo(20f, 1.9f, 19.1f, 1f, 18f, 1f)
        curveTo(16.9f, 1f, 16f, 1.9f, 16f, 3f); curveTo(16f, 4.1f, 16.9f, 5f, 18f, 5f); close()
        moveTo(12f, 13f); curveTo(10.9f, 13f, 10f, 13.9f, 10f, 15f); curveTo(10f, 16.1f, 10.9f, 17f, 12f, 17f)
        curveTo(13.1f, 17f, 14f, 16.1f, 14f, 15f); curveTo(14f, 13.9f, 13.1f, 13f, 12f, 13f); close()
        moveTo(18f, 13f); curveTo(16.9f, 13f, 16f, 13.9f, 16f, 15f); curveTo(16f, 16.1f, 16.9f, 17f, 18f, 17f)
        curveTo(19.1f, 17f, 20f, 16.1f, 20f, 15f); curveTo(20f, 13.9f, 19.1f, 13f, 18f, 13f); close()
        moveTo(18f, 7f); curveTo(16.9f, 7f, 16f, 7.9f, 16f, 9f); curveTo(16f, 10.1f, 16.9f, 11f, 18f, 11f)
        curveTo(19.1f, 11f, 20f, 10.1f, 20f, 9f); curveTo(20f, 7.9f, 19.1f, 7f, 18f, 7f); close()
        moveTo(12f, 7f); curveTo(10.9f, 7f, 10f, 7.9f, 10f, 9f); curveTo(10f, 10.1f, 10.9f, 11f, 12f, 11f)
        curveTo(13.1f, 11f, 14f, 10.1f, 14f, 9f); curveTo(14f, 7.9f, 13.1f, 7f, 12f, 7f); close()
        moveTo(12f, 1f); curveTo(10.9f, 1f, 10f, 1.9f, 10f, 3f); curveTo(10f, 4.1f, 10.9f, 5f, 12f, 5f)
        curveTo(13.1f, 5f, 14f, 4.1f, 14f, 3f); curveTo(14f, 1.9f, 13.1f, 1f, 12f, 1f); close()
    }

    val Cast: ImageVector = icon("Cast") {
        moveTo(21f, 3f); horizontalLineTo(3f)
        curveTo(1.9f, 3f, 1f, 3.9f, 1f, 5f); verticalLineTo(8f); horizontalLineTo(3f); verticalLineTo(5f)
        horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(14f); verticalLineTo(21f); horizontalLineTo(21f)
        curveTo(22.1f, 21f, 23f, 20.1f, 23f, 19f); verticalLineTo(5f)
        curveTo(23f, 3.9f, 22.1f, 3f, 21f, 3f); close()
        moveTo(1f, 18f); verticalLineTo(21f); horizontalLineTo(4f)
        curveTo(4f, 19.34f, 2.66f, 18f, 1f, 18f); close()
        moveTo(1f, 14f); verticalLineTo(16f)
        curveTo(3.76f, 16f, 6f, 18.24f, 6f, 21f); horizontalLineTo(8f)
        curveTo(8f, 17.13f, 4.87f, 14f, 1f, 14f); close()
        moveTo(1f, 10f); verticalLineTo(12f)
        curveTo(5.97f, 12f, 10f, 16.03f, 10f, 21f); horizontalLineTo(12f)
        curveTo(12f, 14.92f, 7.07f, 10f, 1f, 10f); close()
    }

    val AddCircle: ImageVector = icon("AddCircle") {
        moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
        curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
        curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
        curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
        moveTo(17f, 13f); horizontalLineTo(13f); verticalLineTo(17f); horizontalLineTo(11f); verticalLineTo(13f)
        horizontalLineTo(7f); verticalLineTo(11f); horizontalLineTo(11f); verticalLineTo(7f); horizontalLineTo(13f)
        verticalLineTo(11f); horizontalLineTo(17f); verticalLineTo(13f); close()
    }

    val Lock: ImageVector = icon("Lock") {
        moveTo(18f, 8f); horizontalLineTo(17f); verticalLineTo(6f)
        curveTo(17f, 3.24f, 14.76f, 1f, 12f, 1f)
        curveTo(9.24f, 1f, 7f, 3.24f, 7f, 6f); verticalLineTo(8f); horizontalLineTo(6f)
        curveTo(4.9f, 8f, 4f, 8.9f, 4f, 10f); verticalLineTo(20f)
        curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f); horizontalLineTo(18f)
        curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); verticalLineTo(10f)
        curveTo(20f, 8.9f, 19.1f, 8f, 18f, 8f); close()
        moveTo(12f, 17f); curveTo(10.9f, 17f, 10f, 16.1f, 10f, 15f)
        curveTo(10f, 13.9f, 10.9f, 13f, 12f, 13f); curveTo(13.1f, 13f, 14f, 13.9f, 14f, 15f)
        curveTo(14f, 16.1f, 13.1f, 17f, 12f, 17f); close()
        moveTo(15.1f, 8f); horizontalLineTo(8.9f); verticalLineTo(6f)
        curveTo(8.9f, 4.29f, 10.29f, 2.9f, 12f, 2.9f)
        curveTo(13.71f, 2.9f, 15.1f, 4.29f, 15.1f, 6f); verticalLineTo(8f); close()
    }

    val LockOpen: ImageVector = icon("LockOpen") {
        moveTo(12f, 17f); curveTo(10.9f, 17f, 10f, 16.1f, 10f, 15f)
        curveTo(10f, 13.9f, 10.9f, 13f, 12f, 13f); curveTo(13.1f, 13f, 14f, 13.9f, 14f, 15f)
        curveTo(14f, 16.1f, 13.1f, 17f, 12f, 17f); close()
        moveTo(18f, 8f); horizontalLineTo(17f); verticalLineTo(6f)
        curveTo(17f, 3.24f, 14.76f, 1f, 12f, 1f)
        curveTo(9.72f, 1f, 7.8f, 2.53f, 7.2f, 4.62f); lineTo(9.12f, 5.18f)
        curveTo(9.49f, 3.92f, 10.64f, 3f, 12f, 3f)
        curveTo(13.66f, 3f, 15f, 4.34f, 15f, 6f); verticalLineTo(8f); horizontalLineTo(6f)
        curveTo(4.9f, 8f, 4f, 8.9f, 4f, 10f); verticalLineTo(20f)
        curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f); horizontalLineTo(18f)
        curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); verticalLineTo(10f)
        curveTo(20f, 8.9f, 19.1f, 8f, 18f, 8f); close()
    }

    val Settings: ImageVector = icon("Settings") {
        moveTo(19.14f, 12.94f); curveTo(19.18f, 12.64f, 19.2f, 12.33f, 19.2f, 12f)
        curveTo(19.2f, 11.68f, 19.18f, 11.36f, 19.13f, 11.06f); lineTo(21.16f, 9.48f)
        curveTo(21.34f, 9.34f, 21.39f, 9.07f, 21.28f, 8.87f); lineTo(19.36f, 5.55f)
        curveTo(19.24f, 5.33f, 18.99f, 5.26f, 18.77f, 5.33f); lineTo(16.38f, 6.29f)
        curveTo(15.88f, 5.91f, 15.35f, 5.59f, 14.76f, 5.35f); lineTo(14.4f, 2.81f)
        curveTo(14.36f, 2.57f, 14.16f, 2.4f, 13.92f, 2.4f); horizontalLineTo(10.08f)
        curveTo(9.84f, 2.4f, 9.65f, 2.57f, 9.61f, 2.81f); lineTo(9.25f, 5.35f)
        curveTo(8.66f, 5.59f, 8.12f, 5.92f, 7.63f, 6.29f); lineTo(5.24f, 5.33f)
        curveTo(5.02f, 5.25f, 4.77f, 5.33f, 4.65f, 5.55f); lineTo(2.74f, 8.87f)
        curveTo(2.62f, 9.08f, 2.66f, 9.34f, 2.86f, 9.48f); lineTo(4.89f, 11.06f)
        curveTo(4.84f, 11.36f, 4.8f, 11.69f, 4.8f, 12f)
        curveTo(4.8f, 12.31f, 4.82f, 12.64f, 4.87f, 12.94f); lineTo(2.84f, 14.52f)
        curveTo(2.66f, 14.66f, 2.61f, 14.93f, 2.72f, 15.13f); lineTo(4.64f, 18.45f)
        curveTo(4.76f, 18.67f, 5.01f, 18.74f, 5.23f, 18.67f); lineTo(7.62f, 17.71f)
        curveTo(8.12f, 18.09f, 8.65f, 18.41f, 9.24f, 18.65f); lineTo(9.6f, 21.19f)
        curveTo(9.65f, 21.43f, 9.84f, 21.6f, 10.08f, 21.6f); horizontalLineTo(13.92f)
        curveTo(14.16f, 21.6f, 14.36f, 21.43f, 14.39f, 21.19f); lineTo(14.75f, 18.65f)
        curveTo(15.34f, 18.41f, 15.88f, 18.09f, 16.37f, 17.71f); lineTo(18.76f, 18.67f)
        curveTo(18.98f, 18.75f, 19.23f, 18.67f, 19.35f, 18.45f); lineTo(21.27f, 15.13f)
        curveTo(21.39f, 14.91f, 21.34f, 14.66f, 21.15f, 14.52f); lineTo(19.14f, 12.94f); close()
        moveTo(12f, 15.6f); curveTo(10.01f, 15.6f, 8.4f, 13.99f, 8.4f, 12f)
        curveTo(8.4f, 10.01f, 10.01f, 8.4f, 12f, 8.4f)
        curveTo(13.99f, 8.4f, 15.6f, 10.01f, 15.6f, 12f)
        curveTo(15.6f, 13.99f, 13.99f, 15.6f, 12f, 15.6f); close()
    }

    val Bluetooth: ImageVector = icon("Bluetooth") {
        moveTo(17.71f, 7.71f); lineTo(12f, 2f); horizontalLineTo(11f); verticalLineTo(9.59f)
        lineTo(6.41f, 5f); lineTo(5f, 6.41f); lineTo(10.59f, 12f); lineTo(5f, 17.59f)
        lineTo(6.41f, 19f); lineTo(11f, 14.41f); verticalLineTo(22f); horizontalLineTo(12f)
        lineTo(17.71f, 16.29f); lineTo(13.41f, 12f); lineTo(17.71f, 7.71f); close()
        moveTo(13f, 5.83f); lineTo(14.88f, 7.71f); lineTo(13f, 9.59f); verticalLineTo(5.83f); close()
        moveTo(14.88f, 16.29f); lineTo(13f, 18.17f); verticalLineTo(14.41f); lineTo(14.88f, 16.29f); close()
    }

    val Wifi: ImageVector = icon("Wifi") {
        moveTo(1f, 9f); lineTo(3f, 11f); curveTo(7.97f, 6.03f, 16.03f, 6.03f, 21f, 11f); lineTo(23f, 9f)
        curveTo(16.93f, 2.93f, 7.08f, 2.93f, 1f, 9f); close()
        moveTo(9f, 17f); lineTo(12f, 20f); lineTo(15f, 17f)
        curveTo(13.35f, 15.34f, 10.66f, 15.34f, 9f, 17f); close()
        moveTo(5f, 13f); lineTo(7f, 15f)
        curveTo(9.76f, 12.24f, 14.24f, 12.24f, 17f, 15f); lineTo(19f, 13f)
        curveTo(15.14f, 9.14f, 8.87f, 9.14f, 5f, 13f); close()
    }
}
