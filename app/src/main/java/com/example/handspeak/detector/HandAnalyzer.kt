package com.example.handspeak

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.handspeak.detector.HandDetector
import com.example.handspeak.utils.toBitmap

class HandAnalyzer(
    private val detector: HandDetector
) : ImageAnalysis.Analyzer {

    override fun analyze(image: ImageProxy) {

        val bitmap = image.toBitmap()
        val timestamp = System.currentTimeMillis()

        detector.detect(bitmap, timestamp)

        image.close()
    }
}