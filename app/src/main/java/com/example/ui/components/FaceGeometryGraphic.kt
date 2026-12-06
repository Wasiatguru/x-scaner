package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.FaceShapeType

@Composable
fun FaceGeometryGraphic(
    faceShape: FaceShapeType,
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.secondary
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        val outlineStroke = Stroke(
            width = w * 0.045f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val guideStroke = Stroke(
            width = w * 0.018f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.04f, w * 0.03f), 0f)
        )

        val contourPath = Path().apply {
            when (faceShape) {
                FaceShapeType.OVAL -> {
                    moveTo(cx, h * 0.12f)
                    cubicTo(w * 0.78f, h * 0.12f, w * 0.80f, h * 0.48f, w * 0.74f, h * 0.68f)
                    cubicTo(w * 0.68f, h * 0.85f, w * 0.57f, h * 0.90f, cx, h * 0.90f)
                    cubicTo(w * 0.43f, h * 0.90f, w * 0.32f, h * 0.85f, w * 0.26f, h * 0.68f)
                    cubicTo(w * 0.20f, h * 0.48f, w * 0.22f, h * 0.12f, cx, h * 0.12f)
                }

                FaceShapeType.BULAT -> {
                    moveTo(cx, h * 0.16f)
                    cubicTo(w * 0.82f, h * 0.16f, w * 0.86f, h * 0.46f, w * 0.84f, h * 0.62f)
                    cubicTo(w * 0.80f, h * 0.82f, w * 0.65f, h * 0.87f, cx, h * 0.87f)
                    cubicTo(w * 0.35f, h * 0.87f, w * 0.20f, h * 0.82f, w * 0.16f, h * 0.62f)
                    cubicTo(w * 0.14f, h * 0.46f, w * 0.18f, h * 0.16f, cx, h * 0.16f)
                }

                FaceShapeType.PERSEGI -> {
                    moveTo(cx, h * 0.14f)
                    cubicTo(w * 0.74f, h * 0.14f, w * 0.80f, h * 0.18f, w * 0.80f, h * 0.34f)
                    lineTo(w * 0.79f, h * 0.72f)
                    cubicTo(w * 0.78f, h * 0.83f, w * 0.65f, h * 0.88f, cx, h * 0.88f)
                    cubicTo(w * 0.35f, h * 0.88f, w * 0.22f, h * 0.83f, w * 0.21f, h * 0.72f)
                    lineTo(w * 0.20f, h * 0.34f)
                    cubicTo(w * 0.20f, h * 0.18f, w * 0.26f, h * 0.14f, cx, h * 0.14f)
                }

                FaceShapeType.HATI -> {
                    moveTo(cx, h * 0.21f)
                    cubicTo(w * 0.64f, h * 0.11f, w * 0.84f, h * 0.18f, w * 0.82f, h * 0.40f)
                    cubicTo(w * 0.80f, h * 0.58f, w * 0.64f, h * 0.78f, cx, h * 0.90f)
                    cubicTo(w * 0.36f, h * 0.78f, w * 0.20f, h * 0.58f, w * 0.18f, h * 0.40f)
                    cubicTo(w * 0.16f, h * 0.18f, w * 0.36f, h * 0.11f, cx, h * 0.21f)
                }

                FaceShapeType.SEGITIGA -> {
                    moveTo(cx, h * 0.13f)
                    cubicTo(w * 0.62f, h * 0.13f, w * 0.69f, h * 0.24f, w * 0.73f, h * 0.44f)
                    lineTo(w * 0.82f, h * 0.72f)
                    cubicTo(w * 0.82f, h * 0.84f, w * 0.66f, h * 0.88f, cx, h * 0.88f)
                    cubicTo(w * 0.34f, h * 0.88f, w * 0.18f, h * 0.84f, w * 0.18f, h * 0.72f)
                    lineTo(w * 0.27f, h * 0.44f)
                    cubicTo(w * 0.31f, h * 0.24f, w * 0.38f, h * 0.13f, cx, h * 0.13f)
                }
            }
            close()
        }

        // Subtle filled tint inside face silhouette
        drawPath(
            path = contourPath,
            color = primaryColor.copy(alpha = 0.08f)
        )

        // Geometric proportion dashed lines (forehead, eyes, jawline)
        drawLine(
            color = accentColor.copy(alpha = 0.55f),
            start = Offset(cx, h * 0.10f),
            end = Offset(cx, h * 0.92f),
            strokeWidth = guideStroke.width,
            pathEffect = guideStroke.pathEffect
        )
        drawLine(
            color = accentColor.copy(alpha = 0.55f),
            start = Offset(w * 0.20f, h * 0.45f),
            end = Offset(w * 0.80f, h * 0.45f),
            strokeWidth = guideStroke.width,
            pathEffect = guideStroke.pathEffect
        )
        drawLine(
            color = accentColor.copy(alpha = 0.45f),
            start = Offset(w * 0.26f, h * 0.68f),
            end = Offset(w * 0.74f, h * 0.68f),
            strokeWidth = guideStroke.width,
            pathEffect = guideStroke.pathEffect
        )

        // Outer contour stroke
        drawPath(
            path = contourPath,
            color = primaryColor,
            style = outlineStroke
        )

        // Minimal eyes, nose, and mouth landmarks
        val landmarkRadius = w * 0.025f
        drawCircle(color = primaryColor, radius = landmarkRadius, center = Offset(w * 0.39f, h * 0.45f))
        drawCircle(color = primaryColor, radius = landmarkRadius, center = Offset(w * 0.61f, h * 0.45f))

        // Nose vertical line
        drawLine(
            color = primaryColor.copy(alpha = 0.75f),
            start = Offset(cx, h * 0.47f),
            end = Offset(cx, h * 0.60f),
            strokeWidth = w * 0.024f,
            cap = StrokeCap.Round
        )

        // Mouth gentle curve
        val mouthPath = Path().apply {
            moveTo(w * 0.41f, h * 0.70f)
            quadraticTo(cx, h * 0.74f, w * 0.59f, h * 0.70f)
        }
        drawPath(
            path = mouthPath,
            color = accentColor,
            style = Stroke(width = w * 0.028f, cap = StrokeCap.Round)
        )
    }
}
