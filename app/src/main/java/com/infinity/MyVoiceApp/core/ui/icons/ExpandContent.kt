package com.infinity.MyVoiceApp.core.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// Material Symbols Rounded — Expand Content (fill=0, wght=400, grad=0, opsz=24, rond=50).
// Exported from fonts.google.com/icons via the "Compose" option.
@Suppress("CheckReturnValue")
val MyVoiceIcons.ExpandContent: ImageVector
    get() {
        _ExpandContent?.let { return it }
        _ExpandContent = ImageVector.Builder(
            name = "MyVoiceIcons.ExpandContent",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.Companion.NonZero,
            ) {
                moveTo(7f, 17f)
                horizontalLineToRelative(3f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(11f, 18f)
                reflectiveQuadToRelative(-0.29f, 0.71f)
                reflectiveQuadTo(10f, 19f)
                horizontalLineTo(6f)
                quadTo(5.58f, 19f, 5.29f, 18.71f)
                quadTo(5f, 18.43f, 5f, 18f)
                verticalLineTo(14f)
                quadTo(5f, 13.58f, 5.29f, 13.29f)
                reflectiveQuadTo(6f, 13f)
                reflectiveQuadToRelative(0.71f, 0.29f)
                reflectiveQuadTo(7f, 14f)
                verticalLineToRelative(3f)
                close()
                moveTo(17f, 7f)
                horizontalLineTo(14f)
                quadTo(13.58f, 7f, 13.29f, 6.71f)
                quadTo(13f, 6.43f, 13f, 6f)
                reflectiveQuadTo(13.29f, 5.29f)
                reflectiveQuadTo(14f, 5f)
                horizontalLineToRelative(4f)
                quadToRelative(0.43f, 0f, 0.71f, 0.29f)
                reflectiveQuadTo(19f, 6f)
                verticalLineToRelative(4f)
                quadToRelative(0f, 0.42f, -0.29f, 0.71f)
                reflectiveQuadTo(18f, 11f)
                reflectiveQuadTo(17.29f, 10.71f)
                quadTo(17f, 10.43f, 17f, 10f)
                verticalLineTo(7f)
                close()
            }
        }.build()
        return _ExpandContent!!
    }

@Suppress("ObjectPropertyName")
private var _ExpandContent: ImageVector? = null
