package com.broeski.launcher.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val DogEaredPageIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "DogEaredPageIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7f, 3f)
            horizontalLineTo(14f)
            lineTo(19f, 8f)
            verticalLineTo(19f)
            quadTo(19f, 21f, 17f, 21f)
            horizontalLineTo(7f)
            quadTo(5f, 21f, 5f, 19f)
            verticalLineTo(5f)
            quadTo(5f, 3f, 7f, 3f)
            close()
        }
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(14f, 3f)
            verticalLineTo(7f)
            quadTo(14f, 8f, 15f, 8f)
            horizontalLineTo(19f)
        }
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(8.5f, 12.5f)
            horizontalLineTo(15.5f)
            moveTo(8.5f, 16f)
            horizontalLineTo(13.5f)
        }
    }.build()
}

val ManagePagesIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ManagePagesIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Front rounded sheet
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(9f, 3.5f)
            horizontalLineTo(17.5f)
            quadTo(19.5f, 3.5f, 19.5f, 5.5f)
            verticalLineTo(15.5f)
            quadTo(19.5f, 17.5f, 17.5f, 17.5f)
            horizontalLineTo(9f)
            quadTo(7f, 17.5f, 7f, 15.5f)
            verticalLineTo(5.5f)
            quadTo(7f, 3.5f, 9f, 3.5f)
            close()
        }
        // Subtle content lines inside front sheet
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(10.5f, 8.5f)
            horizontalLineTo(16f)
            moveTo(10.5f, 12f)
            horizontalLineTo(14.2f)
        }
        // Tucked back sheet peek along bottom-left
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4.5f, 7.5f)
            verticalLineTo(18.5f)
            quadTo(4.5f, 20.5f, 6.5f, 20.5f)
            horizontalLineTo(15.5f)
        }
    }.build()
}
