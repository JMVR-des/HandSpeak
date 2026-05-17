package com.example.handspeak.detector

class WordBuilder {

    private var currentWord = ""
    private var lastLetter = ""
    private var lastTime = 0L
    private val delayMs = 700 // Tiempo de espera para confirmar la letra (puedes ajustarlo)

    // Candado para controlar el gesto continuo actual
    private var isLetterAddedForCurrentGesture = false

    fun process(letter: String): String {
        val currentTime = System.currentTimeMillis()

        // Si la mano desaparece, se mueve o no está clara, abrimos el candado
        if (letter == "?") {
            lastLetter = ""
            isLetterAddedForCurrentGesture = false
            return currentWord
        }

        // Si cambia la letra (o regresa tras un "?")
        if (letter != lastLetter) {
            lastLetter = letter
            lastTime = currentTime
            isLetterAddedForCurrentGesture = false
            return currentWord
        }

        // Si mantiene la misma letra el tiempo suficiente y NO ha sido añadida en este intento
        if (currentTime - lastTime > delayMs && !isLetterAddedForCurrentGesture) {
            currentWord += letter
            isLetterAddedForCurrentGesture = true // Bloquea más adiciones hasta que levante o cambie la mano
        }

        return currentWord
    }

    fun clear() {
        currentWord = ""
        lastLetter = ""
        isLetterAddedForCurrentGesture = false
    }

    fun deleteLast() {
        if (currentWord.isNotEmpty()) {
            currentWord = currentWord.dropLast(1)
        }
        resetGestureState()
    }

    fun deleteLastWord() {
        if (currentWord.isNotEmpty()) {
            val trimmed = currentWord.trimEnd()
            val lastSpaceIndex = trimmed.lastIndexOf(" ")
            currentWord = if (lastSpaceIndex == -1) {
                ""
            } else {
                currentWord.substring(0, lastSpaceIndex + 1)
            }
        }
        resetGestureState()
    }

    fun addSpace() {
        if (currentWord.isNotEmpty() && !currentWord.endsWith(" ")) {
            currentWord += " "
        }
        resetGestureState()
    }

    fun getText(): String {
        return currentWord
    }

    // Función auxiliar para resetear estados tras un comando externo
    private fun resetGestureState() {
        lastLetter = ""
        isLetterAddedForCurrentGesture = false
    }
}