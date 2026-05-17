package com.example.handspeak.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark

class HandOverlayView(
    context: Context,
    attrs: AttributeSet?
) : View(context, attrs) {

    private var landmarks: List<List<NormalizedLandmark>> = emptyList()

    // ROTACIÓN DE LA CÁMARA
    private var rotationDegrees: Int = 0

    fun setRotation(rotation: Int) {
        rotationDegrees = rotation
        invalidate()
    }

    // PUNTOS
    private val pointPaint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    // LÍNEAS
    private val linePaint = Paint().apply {
        color = Color.WHITE
        strokeWidth = 5f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    fun setHands(newHands: List<List<NormalizedLandmark>>) {
        post {
            landmarks = newHands
            invalidate()
        }
    }

    // =========================
    // TRANSFORMACIONES
    // =========================

    private fun transformX(x: Float): Float {

        return when (rotationDegrees) {

            // Portrait
            0 -> (1f - x) * width

            // Landscape izquierda
            90 -> x * width

            // Portrait invertido
            180 -> x * width

            // Landscape derecha
            270 -> (1f - x) * width

            else -> (1f - x) * width
        }
    }

    private fun transformY(y: Float): Float {

        return when (rotationDegrees) {

            0 -> y * height

            90 -> (1f - y) * height

            180 -> (1f - y) * height

            270 -> y * height

            else -> y * height
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val connections = listOf(
            0 to 1, 1 to 2, 2 to 3, 3 to 4,
            0 to 5, 5 to 6, 6 to 7, 7 to 8,
            5 to 9, 9 to 10, 10 to 11, 11 to 12,
            9 to 13, 13 to 14, 14 to 15, 15 to 16,
            13 to 17, 17 to 18, 18 to 19, 19 to 20,
            0 to 17
        )

        for (hand in landmarks) {

            // =========================
            // DIBUJAR LÍNEAS
            // =========================

            for ((start, end) in connections) {

                if (start < hand.size && end < hand.size) {

                    val p1 = hand[start]
                    val p2 = hand[end]

                    val x1 = transformX(p1.x())
                    val y1 = transformY(p1.y())

                    val x2 = transformX(p2.x())
                    val y2 = transformY(p2.y())

                    canvas.drawLine(x1, y1, x2, y2, linePaint)
                }
            }

            // =========================
            // DIBUJAR PUNTOS
            // =========================

            for (point in hand) {

                val x = transformX(point.x())
                val y = transformY(point.y())

                canvas.drawCircle(x, y, 12f, pointPaint)
            }
        }
    }
}