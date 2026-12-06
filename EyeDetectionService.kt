package com.eyescroll.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class EyeDetectionService : LifecycleService() {

    companion object {
        const val ACTION_STOP = "com.eyescroll.app.ACTION_STOP"
        private const val CHANNEL_ID = "eye_scroll_channel"
        private const val NOTIFICATION_ID = 1001

        private const val EYE_CLOSED_THRESHOLD = 0.35f
        private const val EYE_OPEN_THRESHOLD = 0.65f
        private const val CONSECUTIVE_FRAMES_REQUIRED = 2
    }

    private lateinit var cameraExecutor: ExecutorService
    private lateinit var faceDetector: FaceDetector
    private var cameraProvider: ProcessCameraProvider? = null

    private var leftWinkFrames = 0
    private var rightWinkFrames = 0
    private var lastScrollTimeMs = 0L

    override fun onCreate() {
        super.onCreate()
        cameraExecutor = Executors.newSingleThreadExecutor()

        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build()
        faceDetector = FaceDetection.getClient(options)

        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        EyeScrollState.updateRunning(true)
        startCamera()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val provider = providerFuture.get()
            cameraProvider = provider

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        processImageProxy(imageProxy)
                    }
                }

            try {
                provider.unbindAll()
                provider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    imageAnalysis
                )
            } catch (_: Exception) {
                stopSelf()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val inputImage = InputImage.fromMediaImage(
            mediaImage,
            imageProxy.imageInfo.rotationDegrees
        )

        faceDetector.process(inputImage)
            .addOnSuccessListener { faces ->
                val face = faces.firstOrNull()
                if (face == null) {
                    leftWinkFrames = 0
                    rightWinkFrames = 0
                    EyeScrollState.updateEyes(null, null)
                    return@addOnSuccessListener
                }

                val rawLeft = face.leftEyeOpenProbability
                val rawRight = face.rightEyeOpenProbability
                if (rawLeft == null || rawRight == null) return@addOnSuccessListener

                val swap = EyeScrollState.isSwapEyes(this)
                val leftOpen = if (swap) rawRight else rawLeft
                val rightOpen = if (swap) rawLeft else rawRight

                EyeScrollState.updateEyes(leftOpen, rightOpen)
                evaluateWink(leftOpen, rightOpen)
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun evaluateWink(leftOpen: Float, rightOpen: Float) {
        val now = SystemClock.elapsedRealtime()
        val cooldown = EyeScrollState.getCooldownMs(this)

        // İki göz de kapalıysa normal göz kırpmasıdır; kaydırma yapma
        if (leftOpen < EYE_CLOSED_THRESHOLD && rightOpen < EYE_CLOSED_THRESHOLD) {
            leftWinkFrames = 0
            rightWinkFrames = 0
            return
        }

        val isLeftWink = leftOpen < EYE_CLOSED_THRESHOLD && rightOpen > EYE_OPEN_THRESHOLD
        val isRightWink = rightOpen < EYE_CLOSED_THRESHOLD && leftOpen > EYE_OPEN_THRESHOLD

        if (isLeftWink) {
            leftWinkFrames++
            rightWinkFrames = 0
        } else if (isRightWink) {
            rightWinkFrames++
            leftWinkFrames = 0
        } else {
            leftWinkFrames = 0
            rightWinkFrames = 0
        }

        if (now - lastScrollTimeMs < cooldown) return

        val accessibility = EyeScrollAccessibilityService.instance ?: return

        if (leftWinkFrames >= CONSECUTIVE_FRAMES_REQUIRED) {
            lastScrollTimeMs = now
            leftWinkFrames = 0
            accessibility.scrollDown()
            EyeScrollState.updateLastAction("Sol göz kapandı → Sayfa aşağı kaydırıldı")
        } else if (rightWinkFrames >= CONSECUTIVE_FRAMES_REQUIRED) {
            lastScrollTimeMs = now
            rightWinkFrames = 0
            accessibility.scrollUp()
            EyeScrollState.updateLastAction("Sağ göz kapandı → Sayfa yukarı kaydırıldı")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Gözle Kaydır Servisi",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, EyeDetectionService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Gözle Kaydır Aktif")
            .setContentText("Sol göz: Aşağı | Sağ göz: Yukarı")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_media_pause, "Durdur", stopIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraProvider?.unbindAll()
        faceDetector.close()
        cameraExecutor.shutdown()
        EyeScrollState.updateRunning(false)
        EyeScrollState.updateEyes(null, null)
    }
}
