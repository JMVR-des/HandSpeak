package com.example.handspeak.detector

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker

class HandDetector(
    context: Context,
    private val onResult: (
        List<List<NormalizedLandmark>>,
        String,
        String
    ) -> Unit
) {

    private val landmarker: HandLandmarker
    private val classifier = GestureClassifier(context)
    private var frameRotation: Int = 0

    var isTrainingMode: Boolean = false
    var targetLabel: String = "A"

    // Búfer exclusivo para Ñ, LL y RR
    private val rightHandHistory = mutableListOf<List<NormalizedLandmark>>()
    private val maxHistorySize = 22

    init {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("hand_landmarker.task")
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(2)
            .setResultListener { result, _ ->
                val hands = result.landmarks()
                var detectedLetter = "?"
                var handType = "Unknown"

                if (hands.isNotEmpty()) {
                    val hand = hands[0]
                    handType = result.handedness()[0][0].categoryName()

                    if (isTrainingMode) {
                        exportLandmarksToCSV(hand, targetLabel)
                        detectedLetter = "GRABANDO... $targetLabel"
                    } else {
                        // 1. La IA estática ahora predice TODO (incluyendo J y Z)
                        detectedLetter = classifier.classify(hand, handType)

                        // 2. Filtro dinámico solo para Ñ, LL y RR
                        if (handType == "Right") {
                            updateHistory(hand)
                            detectedLetter = checkForDynamicLetter(detectedLetter)
                        }
                    }
                } else {
                    rightHandHistory.clear()
                }

                onResult(hands, detectedLetter, handType)
            }
            .build()

        landmarker = HandLandmarker.createFromOptions(context, options)
    }

    private fun updateHistory(hand: List<NormalizedLandmark>) {
        rightHandHistory.add(hand)
        if (rightHandHistory.size > maxHistorySize) {
            rightHandHistory.removeAt(0)
        }
    }

    private fun checkForDynamicLetter(staticLetter: String): String {
        if (rightHandHistory.size < maxHistorySize) return staticLetter

        val xCoords = rightHandHistory.map { it[9].x() }
        val minX = xCoords.minOrNull() ?: return staticLetter
        val maxX = xCoords.maxOrNull() ?: return staticLetter
        val deltaX = maxX - minX

        var totalXDistance = 0f
        for (i in 1 until rightHandHistory.size) {
            totalXDistance += kotlin.math.abs(rightHandHistory[i][9].x() - rightHandHistory[i - 1][9].x())
        }

        return when (staticLetter) {
            // La Ñ, LL y RR se quedan porque su comportamiento físico es estable
            "N" -> {
                if (totalXDistance > 0.28f && deltaX > 0.08f) "Ñ" else "N"
            }
            "L" -> {
                if (deltaX > 0.12f && totalXDistance < 0.20f) "LL" else "L"
            }
            "R" -> {
                if (deltaX > 0.12f && totalXDistance < 0.20f) "RR" else "R"
            }
            // ⚡ J y Z fueron removidas de aquí. Entran limpio desde el clasificador de IA.
            else -> staticLetter
        }
    }

    private fun exportLandmarksToCSV(hand: List<NormalizedLandmark>, label: String) {
        val csvBuilder = StringBuilder()
        for (landmark in hand) {
            csvBuilder.append(landmark.x()).append(",")
            csvBuilder.append(landmark.y()).append(",")
            csvBuilder.append(landmark.z()).append(",")
        }
        csvBuilder.append(label)
        Log.i("DATASET_EXPORT", csvBuilder.toString())
    }

    fun detect(bitmap: Bitmap, timestamp: Long) {
        val mpImage = BitmapImageBuilder(bitmap).build()
        landmarker.detectAsync(mpImage, timestamp)
    }
}