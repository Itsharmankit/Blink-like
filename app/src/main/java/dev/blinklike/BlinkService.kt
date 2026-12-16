package dev.blinklike

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleService
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors

/** Foreground service: watches the front camera on-device; a double blink likes the post, a single blink goes to the next one. */
class BlinkService : LifecycleService() {

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.3f) // your face fills the front camera; skipping small-face search is faster
            .enableTracking() // gives each face an ID, so a switch to another face is noticed
            .build()
    )
    private val blinks = BlinkCounter()
    private var faceId: Int? = null // main thread only (ML Kit listener)
    private val cameraThread = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val power by lazy { getSystemService(PowerManager::class.java) }

    override fun onCreate() {
        super.onCreate()
        startForeground(1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA)
        running = true

        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            if (lifecycle.currentState == Lifecycle.State.DESTROYED) return@addListener // stopped before the camera was ready
            val analysis = ImageAnalysis.Builder()
                // ML Kit's minimum for face detection; smaller frames mean more frames per second
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(480, 360),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            )
                        ).build()
                )
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(cameraThread, ::analyze)
            val provider = providerFuture.get()
            // Android won't let a camera service start from the background, so this one stays up
            // and only opens the camera while Instagram is the app in front.
            object : Runnable {
                override fun run() {
                    val inInstagram = !paused && power.isInteractive && // screen off without a lock still reports Instagram
                        TapService.instance?.isInstagramInFront() == true
                    if (inInstagram && !provider.isBound(analysis)) {
                        provider.bindToLifecycle(this@BlinkService, CameraSelector.DEFAULT_FRONT_CAMERA, analysis)
                    } else if (!inInstagram && provider.isBound(analysis)) {
                        provider.unbind(analysis)
                        blinks.reset()
                    }
                    mainHandler.postDelayed(this, 500)
                }
            }.run()
        }, mainExecutor)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            ACTION_PAUSE, ACTION_RESUME -> {
                // the notification button toggles; the app's circle only ever resumes, so a fast double tap can't re-pause
                paused = intent.action == ACTION_PAUSE && !paused
                getSystemService(NotificationManager::class.java).notify(1, notification())
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        paused = false
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy() // unbinds the camera first, so no new frame reaches the closed detector or thread
        detector.close()
        cameraThread.shutdown()
    }

    @OptIn(ExperimentalGetImage::class)
    private fun analyze(frame: ImageProxy) {
        val image = frame.image
        if (image == null) {
            frame.close()
            return
        }
        detector.process(InputImage.fromMediaImage(image, frame.imageInfo.rotationDegrees))
            .addOnSuccessListener { faces ->
                // the biggest face is the one holding the phone, not someone looking over a shoulder
                val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                if (face?.trackingId != faceId) { // a different person: don't mix their blinks with the last one's
                    faceId = face?.trackingId
                    blinks.reset()
                }
                val left = face?.leftEyeOpenProbability
                val right = face?.rightEyeOpenProbability
                if (left == null || right == null) {
                    blinks.reset()
                    return@addOnSuccessListener
                }
                // max(): both eyes must close, so a one-eye wink doesn't count
                when (blinks.update(maxOf(left, right), SystemClock.uptimeMillis())) {
                    BlinkCounter.Event.DOUBLE -> TapService.instance?.likeIfInstagram()
                    BlinkCounter.Event.SINGLE -> TapService.instance?.nextIfInstagram()
                    null -> Unit
                }
            }
            .addOnCompleteListener { frame.close() }
    }

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Blink Like", NotificationManager.IMPORTANCE_LOW)
        )
        fun action(requestCode: Int, action: String) = PendingIntent.getService(
            this, requestCode, Intent(this, BlinkService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle(if (paused) "Blink Like is paused" else "Blink Like is ready")
            .setContentText(
                if (paused) "Tap Resume to like with blinks again."
                else "Camera turns on only while Instagram is open."
            )
            .addAction(Notification.Action.Builder(null, if (paused) "Resume" else "Pause", action(1, ACTION_PAUSE)).build())
            .addAction(Notification.Action.Builder(null, "Stop", action(0, ACTION_STOP)).build())
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL = "blink"
        const val ACTION_STOP = "dev.blinklike.STOP"
        private const val ACTION_PAUSE = "dev.blinklike.PAUSE" // toggles pause and resume
        const val ACTION_RESUME = "dev.blinklike.RESUME"

        @Volatile
        var running = false
            private set

        /** Set from the notification; the service stays up so Resume works from anywhere. */
        @Volatile
        var paused = false
            private set
    }
}
