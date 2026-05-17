package com.example.handspeak.detector

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark

class GestureClassifier {

    fun classify(
        hand: List<NormalizedLandmark>,
        handType: String
    ): String {

        // =========================================
        // DEDOS ARRIBA / ABAJO
        // =========================================

        val thumbUp =
            hand[4].y() < hand[3].y()

        val indexUp =
            hand[8].y() < hand[6].y()

        val middleUp =
            hand[12].y() < hand[10].y()

        val ringUp =
            hand[16].y() < hand[14].y()

        val pinkyUp =
            hand[20].y() < hand[18].y()

        // =========================================
        // MANO IZQUIERDA = COMANDOS
        // =========================================

        if (handType == "Left") {

            return when {

                // 👍 DELETE
                thumbUp &&
                        !indexUp &&
                        !middleUp &&
                        !ringUp &&
                        !pinkyUp ->

                    "DELETE"

                // ✌️ CLEAR
                indexUp &&
                        middleUp &&
                        !ringUp &&
                        !pinkyUp ->

                    "CLEAR"

                // 🖐️ SPACE
                thumbUp &&
                        indexUp &&
                        middleUp &&
                        ringUp &&
                        pinkyUp ->

                    "SPACE"

                else -> "?"
            }
        }

        // =========================================
        // MANO DERECHA = LETRAS
        // =========================================

        return when {

            // =====================================
            // A -> puño cerrado
            // =====================================

            !indexUp &&
                    !middleUp &&
                    !ringUp &&
                    !pinkyUp ->

                "A"

            // =====================================
            // B -> mano abierta
            // =====================================

            indexUp &&
                    middleUp &&
                    ringUp &&
                    pinkyUp &&
                    !thumbUp &&

// dedos juntos
                    kotlin.math.abs(hand[8].x() - hand[12].x()) < 0.08f &&
                    kotlin.math.abs(hand[12].x() - hand[16].x()) < 0.08f &&
                    kotlin.math.abs(hand[16].x() - hand[20].x()) < 0.08f ->

                "B"

            // =====================================
            // D -> solo índice
            // =====================================

            indexUp &&
                    !middleUp &&
                    !ringUp &&
                    !pinkyUp ->

                "D"

            // =====================================
            // I -> solo meñique
            // =====================================

            !indexUp &&
                    !middleUp &&
                    !ringUp &&
                    pinkyUp ->

                "I"

            // =====================================
            // L -> pulgar + índice
            // =====================================

            thumbUp &&
                    indexUp &&
                    !middleUp &&
                    !ringUp &&
                    !pinkyUp &&

                    hand[4].x() < hand[3].x() ->

                "L"
            // =====================================
            // V -> índice y medio
            // =====================================

            indexUp &&
                    middleUp &&
                    !ringUp &&
                    !pinkyUp ->

                "V"

            // =====================================
            // Y -> pulgar + meñique
            // =====================================

            thumbUp &&
                    !indexUp &&
                    !middleUp &&
                    !ringUp &&
                    pinkyUp ->

                "Y"

            else -> "?"
        }
    }
}