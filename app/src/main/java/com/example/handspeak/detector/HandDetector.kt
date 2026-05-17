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

    // landmarks + letra + tipo de mano
    private val onResult: (
        List<List<NormalizedLandmark>>,
        String,
        String
    ) -> Unit
) {

    private val landmarker: HandLandmarker

    // clasificador
    private val classifier = GestureClassifier()

    // rotación
    private var frameRotation: Int = 0

    init {

        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("hand_landmarker.task")
            .build()

        val options =
            HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumHands(2)

                .setResultListener { result, _ ->

                    val hands = result.landmarks()

                    Log.d(
                        "HAND_DETECTOR",
                        "Manos detectadas: ${hands.size}"
                    )

                    var detectedLetter = "?"
                    var handType = "Unknown"

                    // =====================================
                    // SI EXISTE UNA MANO
                    // =====================================

                    if (hands.isNotEmpty()) {

                        val hand = hands[0]

                        // LEFT / RIGHT
                        handType =
                            result.handedness()[0][0]
                                .categoryName()

                        // CLASIFICAR
                        detectedLetter =
                            classifier.classify(
                                hand,
                                handType
                            )

                        Log.d(
                            "LETTER",
                            "Letra: $detectedLetter"
                        )

                        Log.d(
                            "HAND_TYPE",
                            "Tipo: $handType"
                        )
                    }

                    // =====================================
                    // ENVIAR RESULTADOS
                    // =====================================

                    onResult(
                        hands,
                        detectedLetter,
                        handType
                    )
                }
                .build()

        landmarker =
            HandLandmarker.createFromOptions(
                context,
                options
            )
    }

    // =========================================
    // DETECCIÓN
    // =========================================

    fun detect(
        bitmap: Bitmap,
        timestamp: Long,
        rotation: Int
    ) {

        frameRotation = rotation

        val mpImage =
            BitmapImageBuilder(bitmap).build()

        landmarker.detectAsync(
            mpImage,
            timestamp
        )
    }

    // opcional
    fun detect(
        bitmap: Bitmap,
        timestamp: Long
    ) {

        val mpImage =
            BitmapImageBuilder(bitmap).build()

        landmarker.detectAsync(
            mpImage,
            timestamp
        )
    }
}