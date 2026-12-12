package com.aistudio.classroomlms.data.face

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import com.aistudio.classroomlms.domain.face.FaceEmbeddingMath
import com.aistudio.classroomlms.util.SafeLogger
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

data class DetectedFaceEmbedding(
    val boundingBox: Rect,
    val embedding: FloatArray?,
    val poseAcceptable: Boolean
)

@Singleton
class FaceEmbeddingEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val tag = "FaceEmbeddingEngine"

    @Volatile
    private var interpreter: Interpreter? = null
    private val interpreterLock = Any()

    private val detector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.15f)
            .build()
        FaceDetection.getClient(options)
    }

    private fun getOrLoadInterpreter(): Interpreter? {
        interpreter?.let { return it }
        synchronized(interpreterLock) {
            interpreter?.let { return it }
            return try {
                val model = loadModelFile(MODEL_ASSET_NAME)
                val opts = Interpreter.Options().apply { setNumThreads(4) }
                Interpreter(model, opts).also { interpreter = it }
            } catch (e: Exception) {
                SafeLogger.e(tag, "Failed to load $MODEL_ASSET_NAME", e)
                null
            }
        }
    }

    fun isModelAvailable(): Boolean = getOrLoadInterpreter() != null

    suspend fun embedPortrait(filePath: String): FloatArray? = withContext(Dispatchers.Default) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        val bitmap = decodeScaledBitmap(file, MAX_PORTRAIT_DIM) ?: return@withContext null
        try {
            val faces = detectFaces(bitmap)
            val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                ?: return@withContext null
            val crop = cropFace(bitmap, primaryFace.boundingBox) ?: return@withContext null
            try {
                runEmbedding(crop)
            } finally {
                if (crop !== bitmap) crop.recycle()
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            SafeLogger.e(tag, "Failed to embed portrait", e)
            null
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun detectAndEmbed(bitmap: Bitmap): List<DetectedFaceEmbedding> = withContext(Dispatchers.Default) {
        val faces = try {
            detectFaces(bitmap)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            SafeLogger.e(tag, "Face detection failed", e)
            return@withContext emptyList()
        }

        faces.map { face ->
            val poseOk = abs(face.headEulerAngleY) <= MAX_YAW_DEGREES &&
                abs(face.headEulerAngleX) <= MAX_PITCH_DEGREES &&
                face.boundingBox.width() >= MIN_FACE_PX &&
                face.boundingBox.height() >= MIN_FACE_PX
            if (!poseOk) {
                DetectedFaceEmbedding(face.boundingBox, null, poseAcceptable = false)
            } else {
                val crop = cropFace(bitmap, face.boundingBox)
                val embedding = if (crop != null) {
                    try {
                        runEmbedding(crop)
                    } finally {
                        if (crop !== bitmap) crop.recycle()
                    }
                } else {
                    null
                }
                DetectedFaceEmbedding(face.boundingBox, embedding, poseAcceptable = true)
            }
        }
    }

    private suspend fun detectFaces(bitmap: Bitmap): List<Face> =
        suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            detector.process(image)
                .addOnSuccessListener { faces ->
                    if (cont.isActive) cont.resume(faces)
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) cont.resumeWithException(error)
                }
        }

    private fun runEmbedding(faceBitmap: Bitmap): FloatArray? {
        val tflite = getOrLoadInterpreter() ?: return null
        val resized = Bitmap.createScaledBitmap(faceBitmap, INPUT_SIZE, INPUT_SIZE, true)
        return try {
            val inputBuffer = ByteBuffer.allocateDirect(INPUT_SIZE * INPUT_SIZE * 3 * 4)
                .order(ByteOrder.nativeOrder())
            val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
            resized.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
            for (pixel in pixels) {
                val r = ((pixel shr 16) and 0xFF)
                val g = ((pixel shr 8) and 0xFF)
                val b = (pixel and 0xFF)
                inputBuffer.putFloat((r - 127.5f) / 128.0f)
                inputBuffer.putFloat((g - 127.5f) / 128.0f)
                inputBuffer.putFloat((b - 127.5f) / 128.0f)
            }
            val outputSize = tflite.getOutputTensor(0).shape().lastOrNull() ?: DEFAULT_EMBEDDING_DIM
            val output = Array(1) { FloatArray(outputSize) }
            synchronized(interpreterLock) {
                tflite.run(inputBuffer, output)
            }
            FaceEmbeddingMath.l2Normalize(output[0])
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            SafeLogger.e(tag, "TFLite inference failed", e)
            null
        } finally {
            if (resized !== faceBitmap) resized.recycle()
        }
    }

    private fun cropFace(source: Bitmap, box: Rect): Bitmap? {
        val padX = (box.width() * 0.12f).toInt()
        val padY = (box.height() * 0.12f).toInt()
        val left = (box.left - padX).coerceIn(0, source.width - 1)
        val top = (box.top - padY).coerceIn(0, source.height - 1)
        val right = (box.right + padX).coerceIn(left + 1, source.width)
        val bottom = (box.bottom + padY).coerceIn(top + 1, source.height)
        val width = right - left
        val height = bottom - top
        if (width < 20 || height < 20) return null
        return try {
            Bitmap.createBitmap(source, left, top, width, height)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeScaledBitmap(file: File, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    fun release() {
        synchronized(interpreterLock) {
            try {
                interpreter?.close()
            } catch (_: Exception) {
            }
            interpreter = null
        }
        try {
            detector.close()
        } catch (_: Exception) {
        }
    }

    private fun loadModelFile(assetName: String): MappedByteBuffer {
        return context.assets.openFd(assetName).use { fd ->
            FileInputStream(fd.fileDescriptor).use { input ->
                input.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
            }
        }
    }

    companion object {
        const val MODEL_ASSET_NAME = "mobilefacenet.tflite"
        private const val INPUT_SIZE = 112
        private const val DEFAULT_EMBEDDING_DIM = 192
        private const val MAX_PORTRAIT_DIM = 960
        private const val MAX_YAW_DEGREES = 35f
        private const val MAX_PITCH_DEGREES = 30f
        private const val MIN_FACE_PX = 48
    }
}
