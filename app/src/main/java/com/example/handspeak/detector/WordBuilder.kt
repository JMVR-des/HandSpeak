package com.example.handspeak.detector

class WordBuilder {

    private var currentWord = ""

    // última letra detectada
    private var lastLetter = ""

    // tiempo del último cambio
    private var lastTime = 0L

    // tiempo mínimo para aceptar letra
    private val delayMs = 800

    fun process(letter: String): String {

        val currentTime = System.currentTimeMillis()

        // ignorar letras inválidas
        if (letter == "?") {
            return currentWord
        }

        // si cambia la letra
        if (letter != lastLetter) {

            lastLetter = letter
            lastTime = currentTime

            return currentWord
        }

        // si mantiene la misma letra cierto tiempo
        if (currentTime - lastTime > delayMs) {

            // evitar repetir infinitamente
            if (!currentWord.endsWith(letter)) {

                currentWord += letter
            }

            // reiniciar temporizador
            lastTime = currentTime
        }

        return currentWord
    }

    fun clear() {

        currentWord = ""
        lastLetter = ""
    }

// ======================================
// BORRAR ÚLTIMA LETRA
// ======================================

    fun deleteLast() {

        if (currentWord.isNotEmpty()) {

            currentWord =
                currentWord.dropLast(1)
        }
    }

// ======================================
// AGREGAR ESPACIO
// ======================================

    fun addSpace() {

        if (
            currentWord.isNotEmpty() &&
            !currentWord.endsWith(" ")
        ) {

            currentWord += " "
        }
    }

// ======================================
// OBTENER TEXTO ACTUAL
// ======================================

    fun getText(): String {

        return currentWord
    }
}