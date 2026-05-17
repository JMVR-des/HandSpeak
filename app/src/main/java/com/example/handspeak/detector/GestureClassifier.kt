package com.example.handspeak.detector

import android.content.Context
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class GestureClassifier(context: Context) {

    private var interpreter: Interpreter? = null
    private var labels: List<String> = emptyList()

    init {
        try {
            // 1. Cargar el modelo .tflite desde la carpeta assets
            val modelBuffer = loadModelFile(context, "modelo_lsec.tflite")
            interpreter = Interpreter(modelBuffer)

            // 2. Cargar las etiquetas de texto
            labels = context.assets.open("labels.txt").bufferedReader().readLines()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun classify(
        hand: List<NormalizedLandmark>,
        handType: String
    ): String {
        if (interpreter == null || labels.isEmpty() || hand.size < 21) return "?"

        // 3. Convertir los 21 puntos de la mano en un arreglo plano de 63 números (X, Y, Z)
        val inputFlat = FloatArray(63)
        for (i in 0 until 21) {
            inputFlat[i * 3] = hand[i].x()
            inputFlat[i * 3 + 1] = hand[i].y()
            inputFlat[i * 3 + 2] = hand[i].z()
        }

        // 4. Preparar el contenedor donde la IA dejará las probabilidades
        // Será una matriz de 1 fila por la cantidad de letras que entrenaron
        val output = Array(1) { FloatArray(labels.size) }

        // 5. Ejecutar la IA
        interpreter?.run(inputFlat, output)

        // 6. Buscar cuál de todas las opciones tiene la probabilidad más alta
        val probabilities = output[0]
        var maxIndex = 0
        var maxProbability = probabilities[0]

        for (i in probabilities.indices) {
            if (probabilities[i] > maxProbability) {
                maxProbability = probabilities[i]
                maxIndex = i
            }
        }

        // 7. Filtro de confianza: Si la IA está menos de 75% segura, mejor devuelve "?"
        if (maxProbability < 0.75f) {
            return "?"
        }

        return labels[maxIndex]
    }

    // Función auxiliar para leer el archivo del modelo en memoria de forma ultra rápida
    private fun loadModelFile(context: Context, modelPath: String): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(modelPath)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }
}