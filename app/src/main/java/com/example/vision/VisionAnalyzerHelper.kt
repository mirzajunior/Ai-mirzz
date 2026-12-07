package com.example.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import android.util.Log
import com.example.domain.model.DetectedObjectInfo
import com.example.domain.model.DetectionSource
import com.example.domain.model.SceneLabelInfo
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.ObjectDetector
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.coroutines.resume

data class StaticImageAnalysisResult(
    val bitmap: Bitmap?,
    val objects: List<DetectedObjectInfo>,
    val sceneLabels: List<SceneLabelInfo>,
    val error: String? = null
)

class VisionAnalyzerHelper {
    fun createStreamObjectDetector(): ObjectDetector {
        val options = ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
            .enableMultipleObjects()
            .enableClassification()
            .build()
        return ObjectDetection.getClient(options)
    }

    fun createStreamImageLabeler(): ImageLabeler {
        val options = ImageLabelerOptions.Builder()
            .setConfidenceThreshold(0.45f)
            .build()
        return ImageLabeling.getClient(options)
    }

    private val singleImageDetector: ObjectDetector by lazy {
        val options = ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
            .enableMultipleObjects()
            .enableClassification()
            .build()
        ObjectDetection.getClient(options)
    }

    private val singleImageLabeler: ImageLabeler by lazy {
        val options = ImageLabelerOptions.Builder()
            .setConfidenceThreshold(0.40f)
            .build()
        ImageLabeling.getClient(options)
    }

    suspend fun analyzePickedUri(context: Context, uri: Uri): StaticImageAnalysisResult {
        val bitmap = withContext(Dispatchers.IO) {
            decodeScaledBitmap(context, uri, 1280)
        } ?: return StaticImageAnalysisResult(
            bitmap = null,
            objects = emptyList(),
            sceneLabels = emptyList(),
            error = "Could not load selected image."
        )

        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val detectedObjects = detectObjectsOnce(inputImage)
        val labels = labelImageOnce(inputImage)

        // If ML Kit ObjectDetector returned an unlabeled bounding box, enrich its label with top ImageLabel
        val enrichedObjects = if (detectedObjects.isNotEmpty()) {
            detectedObjects.mapIndexed { idx, obj ->
                if (obj.label == "Unclassified Object" && labels.isNotEmpty()) {
                    val fallbackLabel = labels[idx % labels.size]
                    obj.copy(
                        label = fallbackLabel.text,
                        confidence = maxOf(obj.confidence, fallbackLabel.confidence)
                    )
                } else {
                    obj
                }
            }
        } else if (labels.isNotEmpty()) {
            // Create centered focus detections from scene labels so the user always gets actionable targets
            labels.take(3).mapIndexed { index, scene ->
                val inset = 0.14f + index * 0.08f
                DetectedObjectInfo(
                    id = UUID.randomUUID().toString(),
                    label = scene.text,
                    confidence = scene.confidence,
                    boundingBox = RectF(
                        bitmap.width * inset,
                        bitmap.height * inset,
                        bitmap.width * (1f - inset),
                        bitmap.height * (1f - inset)
                    ),
                    category = "Scene Focus",
                    source = DetectionSource.GALLERY_IMAGE
                )
            }
        } else {
            emptyList()
        }

        return StaticImageAnalysisResult(
            bitmap = bitmap,
            objects = enrichedObjects,
            sceneLabels = labels
        )
    }

    private suspend fun detectObjectsOnce(image: InputImage): List<DetectedObjectInfo> =
        suspendCancellableCoroutine { cont ->
            singleImageDetector.process(image)
                .addOnSuccessListener { results ->
                    val mapped = results.mapIndexed { index, obj ->
                        val topCat = obj.labels.maxByOrNull { it.confidence }
                        DetectedObjectInfo(
                            id = "static_${obj.trackingId ?: index}_${System.nanoTime()}",
                            label = topCat?.text ?: "Unclassified Object",
                            confidence = topCat?.confidence ?: 0.72f,
                            boundingBox = RectF(obj.boundingBox),
                            trackingId = obj.trackingId,
                            category = topCat?.text ?: "Detected Region",
                            source = DetectionSource.GALLERY_IMAGE
                        )
                    }
                    if (cont.isActive) cont.resume(mapped)
                }
                .addOnFailureListener { e ->
                    Log.e("VisionAnalyzerHelper", "Single image object detection failed", e)
                    if (cont.isActive) cont.resume(emptyList())
                }
        }

    private suspend fun labelImageOnce(image: InputImage): List<SceneLabelInfo> =
        suspendCancellableCoroutine { cont ->
            singleImageLabeler.process(image)
                .addOnSuccessListener { labels ->
                    val mapped = labels.map {
                        SceneLabelInfo(text = it.text, confidence = it.confidence)
                    }
                    if (cont.isActive) cont.resume(mapped)
                }
                .addOnFailureListener { e ->
                    Log.e("VisionAnalyzerHelper", "Single image labeling failed", e)
                    if (cont.isActive) cont.resume(emptyList())
                }
        }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim ||
                boundsOpts.outHeight / sampleSize > maxDim
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            if (raw.width > maxDim || raw.height > maxDim) {
                val scale = maxDim.toFloat() / maxOf(raw.width, raw.height)
                val matrix = Matrix().apply { postScale(scale, scale) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            } else {
                raw
            }
        }.getOrNull()
    }
}
