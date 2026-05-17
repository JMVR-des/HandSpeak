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

    // ========================================================
    // VARIABLES PARA EL ENTRENAMIENTO DEL DATASET
    // ========================================================
    var isTrainingMode: Boolean = false
    var targetLabel: String = "A" // La letra o comando que vas a registrar

    init {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("hand_landmarker.task")
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(2) // Mantenemos soporte para capturar comandos o señas
            .setResultListener { result, _ ->
                val hands = result.landmarks()
                var detectedLetter = "?"
                var handType = "Unknown"

                if (hands.isNotEmpty()) {
                    val hand = hands[0] // Tomamos la mano principal enfocada
                    handType = result.handedness()[0][0].categoryName()

                    // MODO ENTRENAMIENTO: Captura de coordenadas puras
                    if (isTrainingMode) {
                        exportLandmarksToCSV(hand, targetLabel)
                        detectedLetter = "GRABANDO... $targetLabel"
                    } else {
                        // MODO NORMAL: Clasificación por reglas actuales
                        detectedLetter = classifier.classify(hand, handType)
                    }
                }

                onResult(hands, detectedLetter, handType)
            }
            .build()

        landmarker = HandLandmarker.createFromOptions(context, options)
    }

    // ========================================================
    // FUNCIÓN DE CONVERSIÓN A CSV PARA LOGCAT
    // ========================================================
    private fun exportLandmarksToCSV(hand: List<NormalizedLandmark>, label: String) {
        val csvBuilder = StringBuilder()

        // Cada mano tiene 21 puntos. Recorremos cada punto e imprimimos su X, Y, Z
        for (landmark in hand) {
            csvBuilder.append(landmark.x()).append(",")
            csvBuilder.append(landmark.y()).append(",")
            csvBuilder.append(landmark.z()).append(",")
        }

        // Al final de las 63 coordenadas (21 puntos x 3 ejes), agregamos la etiqueta
        csvBuilder.append(label)

        // Imprimimos en el Logcat con una etiqueta única para filtrarlo fácilmente
        Log.i("DATASET_EXPORT", csvBuilder.toString())
    }

    fun detect(bitmap: Bitmap, timestamp: Long) {
        val mpImage = BitmapImageBuilder(bitmap).build()
        landmarker.detectAsync(mpImage, timestamp)
    }
}