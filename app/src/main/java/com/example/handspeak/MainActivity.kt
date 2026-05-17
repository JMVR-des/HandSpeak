package com.example.handspeak

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.handspeak.detector.HandDetector
import com.example.handspeak.overlay.HandOverlayView
import com.example.handspeak.detector.WordBuilder
import android.speech.tts.TextToSpeech
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var handOverlay: HandOverlayView
    private lateinit var txtGesture: TextView
    private lateinit var detector: HandDetector
    private val wordBuilder = WordBuilder()
    private lateinit var textToSpeech: TextToSpeech
    private var lastSpokenWord = ""
    private val CAMERA_REQUEST_CODE = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        textToSpeech = TextToSpeech(this) {

            if (it == TextToSpeech.SUCCESS) {

                textToSpeech.language = Locale("es", "ES")
            }
        }

        previewView = findViewById(R.id.previewView)
        handOverlay = findViewById(R.id.handOverlay)
        txtGesture = findViewById(R.id.txtGesture)

        detector = HandDetector(this) { hands, letter, handType ->

            runOnUiThread {

                handOverlay.setHands(hands)

                // =========================================
                // MANO IZQUIERDA = COMANDOS
                // =========================================

                if (handType == "Left") {
                    when (letter) {
                        "DELETE" -> {
                            wordBuilder.deleteLast()
                            txtGesture.text = "Texto: ${wordBuilder.getText()}"
                            return@runOnUiThread
                        }
                        "DELETE_WORD" -> {
                            wordBuilder.deleteLastWord() // Usamos la nueva función
                            txtGesture.text = "Texto: ${wordBuilder.getText()}"
                            return@runOnUiThread
                        }
                        "SPACE" -> {
                            wordBuilder.addSpace()
                            txtGesture.text = "Texto: ${wordBuilder.getText()}"
                            return@runOnUiThread
                        }
                        "COPY" -> {
                            // Lógica para copiar al portapapeles de Android
                            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            val clip = android.content.ClipData.newPlainText("LSEC_Text", wordBuilder.getText())
                            clipboard.setPrimaryClip(clip)
                            txtGesture.text = "¡Copiado al portapapeles!"
                            return@runOnUiThread
                        }
                    }
                }

                // =========================================
                // MANO DERECHA = ESCRIBIR
                // =========================================

                val word = wordBuilder.process(letter)

                // =========================================
                // VOZ
                // =========================================

                if (
                    word.isNotEmpty() &&
                    word != lastSpokenWord
                ) {

                    textToSpeech.speak(
                        word,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        null
                    )

                    lastSpokenWord = word
                }

                txtGesture.text =
                    "Letra: $letter\n" +
                            "Mano: $handType\n\n" +
                            "Texto: $word"
            }
        }

        // ========================================================
        // ⚡ MODIFICACIÓN PARA CAPTURAR EL DATASET ⚡
        // ========================================================
                detector.isTrainingMode = true  // Activa la grabadora de datos
                detector.targetLabel = "DELETE_ALL"      // Asigna la letra que vas a registrar en esta sesión
        // ========================================================

        if (hasCameraPermission()) {
            val preview = Preview.Builder().build()

            preview.setSurfaceProvider(previewView.surfaceProvider)
            startCamera()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_REQUEST_CODE
            )
        }
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun startCamera() {

        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({

            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageRotationEnabled(true)
                .build()

            imageAnalysis.setAnalyzer(
                ContextCompat.getMainExecutor(this),
                HandAnalyzer(detector)
            )

            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            cameraProvider.unbindAll()

            cameraProvider.bindToLifecycle(
                this,
                cameraSelector,
                preview,
                imageAnalysis
            )

        }, ContextCompat.getMainExecutor(this))
    }
    override fun onDestroy() {
        super.onDestroy()

        textToSpeech.stop()
        textToSpeech.shutdown()
    }
}