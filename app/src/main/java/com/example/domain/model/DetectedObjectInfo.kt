package com.example.domain.model

import android.graphics.RectF

enum class DetectionSource {
    LIVE_CAMERA,
    GALLERY_IMAGE
}

data class DetectedObjectInfo(
    val id: String,
    val label: String,
    val confidence: Float,
    val boundingBox: RectF,
    val trackingId: Int? = null,
    val category: String = "Object",
    val source: DetectionSource = DetectionSource.LIVE_CAMERA
)

data class SceneLabelInfo(
    val text: String,
    val confidence: Float
)
