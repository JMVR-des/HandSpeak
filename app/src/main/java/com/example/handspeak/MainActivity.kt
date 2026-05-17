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
import android.view.View
import android.widget.Button
import android.widget.ImageView
import com.google.android.material.card.MaterialCardView
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var handOverlay: HandOverlayView
    private lateinit var txtGesture: TextView
    private lateinit var detector: HandDetector
    private val wordBuilder = WordBuilder()
    private lateinit var imgAlphabetGuide: ImageView
    private lateinit var cardCommandsGuide: MaterialCardView
    private lateinit var btnToggleAlphabet: Button
    private lateinit var btnToggleCommands: Button
    private lateinit var textToSpeech: TextToSpeech
    private var lastSpokenWord = ""
    private val CAMERA_REQUEST_CODE = 100

    private var lastLeftCommand = "" // Rastrea el último comando ejecutado para evitar bucles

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
        imgAlphabetGuide = findViewById(R.id.imgAlphabetGuide)
        cardCommandsGuide = findViewById(R.id.cardCommandsGuide)
        btnToggleAlphabet = findViewById(R.id.btnToggleAlphabet)
        btnToggleCommands = findViewById(R.id.btnToggleCommands)


        btnToggleAlphabet.setOnClickListener {
            if (imgAlphabetGuide.visibility == View.VISIBLE) {
                imgAlphabetGuide.visibility = View.GONE
                btnToggleAlphabet.text = "Ver Abecedario"
            } else {
                imgAlphabetGuide.visibility = View.VISIBLE
                btnToggleAlphabet.text = "Ocultar Abecedario"

                // Retoque UX: Si abres el abecedario, ocultamos los comandos para que no se estorben
                cardCommandsGuide.visibility = View.GONE
                btnToggleCommands.text = "Ver Comandos"
            }
        }

// Acción del Botón "Ver Comandos"
        btnToggleCommands.setOnClickListener {
            if (cardCommandsGuide.visibility == View.VISIBLE) {
                cardCommandsGuide.visibility = View.GONE
                btnToggleCommands.text = "Ver Comandos"
            } else {
                cardCommandsGuide.visibility = View.VISIBLE
                btnToggleCommands.text = "Ocultar Comandos"

                // Retoque UX: Si abres los comandos, ocultamos el abecedario
                imgAlphabetGuide.visibility = View.GONE
                btnToggleAlphabet.text = "Ver Abecedario"
            }
        }

        detector = HandDetector(this) { hands, letter, handType ->

            runOnUiThread {
                handOverlay.setHands(hands)

                // =========================================
                // MANO IZQUIERDA = COMANDOS REQUERIDOS
                // =========================================
                if (handType == "Left") {
                    // Si la IA no detecta nada pones el candado en blanco y sales
                    if (letter == "?") {
                        lastLeftCommand = ""
                        txtGesture.text = "Texto: ${wordBuilder.getText()}"
                        return@runOnUiThread
                    }

                    // [PROBLEMA 1] CANDADO: Si el gesto es el mismo del fotograma anterior, no hace nada
                    if (letter == lastLeftCommand) {
                        return@runOnUiThread
                    }

                    // Guardamos el gesto actual para bloquear el siguiente fotograma idéntico
                    lastLeftCommand = letter

                    // Ejecutar la acción una sola vez por aparición
                    when (letter) {
                        "DELETE" -> {
                            wordBuilder.deleteLast()
                            textToSpeech.speak("Borrado", TextToSpeech.QUEUE_FLUSH, null, null) // [PROBLEMA 4]
                        }
                        "DELETE_WORD" -> {
                            wordBuilder.deleteLastWord()
                            textToSpeech.speak("Palabra borrada", TextToSpeech.QUEUE_FLUSH, null, null) // [PROBLEMA 4]
                        }
                        "DELETE_ALL" -> { // [PROBLEMA 2] Corregido el nombre aquí
                            wordBuilder.clear()
                            textToSpeech.speak("Todo borrado", TextToSpeech.QUEUE_FLUSH, null, null) // [PROBLEMA 4]
                        }
                        "SPACE" -> {
                            wordBuilder.addSpace()
                            textToSpeech.speak("Espacio", TextToSpeech.QUEUE_FLUSH, null, null) // [PROBLEMA 4]
                        }
                        "COPY" -> {
                            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            val clip = android.content.ClipData.newPlainText("LSEC_Text", wordBuilder.getText())
                            clipboard.setPrimaryClip(clip)
                            textToSpeech.speak("Copiado", TextToSpeech.QUEUE_FLUSH, null, null)
                        }
                        "READ_ALL" -> { // [PROBLEMA 5] Gesto para leer todo el texto
                            val todoElTexto = wordBuilder.getText()
                            if (todoElTexto.isNotEmpty()) {
                                textToSpeech.speak(todoElTexto, TextToSpeech.QUEUE_FLUSH, null, null)
                            } else {
                                textToSpeech.speak("Texto vacío", TextToSpeech.QUEUE_FLUSH, null, null)
                            }
                        }
                    }

                    txtGesture.text = "Texto: ${wordBuilder.getText()}"
                    return@runOnUiThread // [PROBLEMA 2] Corta el flujo aquí para que la mano izquierda NUNCA intente escribir en el wordBuilder
                } else {
                    // Si la mano en pantalla no es la izquierda, liberamos el candado de comandos
                    lastLeftCommand = ""
                }

                // =========================================
                // MANO DERECHA = ESCRIBIR
                // =========================================
                val oldWord = wordBuilder.getText() // Guardamos cómo estaba el texto antes
                val word = wordBuilder.process(letter)

                // [PROBLEMA 4] TTS inteligente: Solo habla si el tamaño del texto aumentó (se agregó una letra nueva)
                if (word.length > oldWord.length) {
                    val ultimaLetra = word.last().toString()
                    textToSpeech.speak(ultimaLetra, TextToSpeech.QUEUE_FLUSH, null, null)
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
        //        detector.isTrainingMode = true  // Activa la grabadora de datos
        //        detector.targetLabel = "Z"      // Asigna la letra que vas a registrar en esta sesión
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