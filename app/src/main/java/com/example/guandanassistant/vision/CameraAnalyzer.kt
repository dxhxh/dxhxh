package com.example.guandanassistant.vision

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.media.Image
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.guandanassistant.logic.Card
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.ByteArrayOutputStream

/**
 * 摄像头帧分析器 - 处理 CameraX 的视频流并进行牌面识别
 */
class CameraAnalyzer(
    private val cardRecognizer: CardRecognizer
) : ImageAnalysis.Analyzer {
    
    // 识别结果的状态流
    private val _handCards = MutableStateFlow<List<Card>>(emptyList())
    val handCardsFlow: StateFlow<List<Card>> = _handCards
    
    private val _playedCards = MutableStateFlow<List<Card>>(emptyList())
    val playedCardsFlow: StateFlow<List<Card>> = _playedCards
    
    // 分析模式
    enum class AnalysisMode {
        HAND_CARDS,      // 识别手牌
        PLAYED_CARDS,    // 识别桌面已出牌
        IDLE            // 空闲
    }
    
    private var currentMode = AnalysisMode.IDLE
    
    // 防抖：避免同一帧重复识别
    private var lastAnalysisTime = 0L
    private val ANALYSIS_INTERVAL = 500L // 500ms 间隔
    
    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val currentTime = System.currentTimeMillis()
        
        // 限流
        if (currentTime - lastAnalysisTime < ANALYSIS_INTERVAL) {
            imageProxy.close()
            return
        }
        
        lastAnalysisTime = currentTime
        
        try {
            when (currentMode) {
                AnalysisMode.HAND_CARDS -> analyzeHandCards(imageProxy)
                AnalysisMode.PLAYED_CARDS -> analyzePlayedCards(imageProxy)
                AnalysisMode.IDLE -> { /* 不处理 */ }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            imageProxy.close()
        }
    }
    
    /**
     * 分析手牌区域
     */
    private fun analyzeHandCards(imageProxy: ImageProxy) {
        val bitmap = imageProxy.toBitmap()
        
        // 定义手牌识别区域（假设用户将手牌举在特定位置）
        // 实际应用中可能需要更复杂的检测算法
        val handRoi = Rect(
            bitmap.width / 4,      // left
            bitmap.height * 2 / 3, // top
            bitmap.width * 3 / 4,  // right
            bitmap.height * 9 / 10 // bottom
        )
        
        val detectedCards = cardRecognizer.recognize(bitmap)
        
        // 更新手牌状态
        _handCards.value = detectedCards.map { it.toCard() }
        
        bitmap.recycle()
    }
    
    /**
     * 分析桌面已出牌区域
     */
    private fun analyzePlayedCards(imageProxy: ImageProxy) {
        val bitmap = imageProxy.toBitmap()
        
        // 定义桌面出牌识别区域
        val playedRoi = Rect(
            bitmap.width / 6,      // left
            bitmap.height / 4,     // top
            bitmap.width * 5 / 6,  // right
            bitmap.height * 3 / 4  // bottom
        )
        
        val detectedCards = cardRecognizer.recognize(bitmap)
        
        // 更新已出牌状态
        _playedCards.value = detectedCards.map { it.toCard() }
        
        bitmap.recycle()
    }
    
    /**
     * 设置分析模式
     */
    fun setMode(mode: AnalysisMode) {
        currentMode = mode
    }
    
    /**
     * 将 ImageProxy 转换为 Bitmap
     */
    private fun ImageProxy.toBitmap(): Bitmap {
        val buffer = planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        
        val yuvImage = YuvImage(
            bytes,
            ImageFormat.NV21,
            width,
            height,
            null
        )
        
        val outputStream = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, width, height), 80, outputStream)
        
        val jpegBytes = outputStream.toByteArray()
        
        return android.graphics.BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
            .let { bitmap ->
                // 旋转图像到正确方向
                val matrix = Matrix().apply {
                    postRotate(imageProxy.imageInfo.rotationDegrees.toFloat())
                }
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            }
    }
}