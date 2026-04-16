package com.example.guandanassistant.vision

import android.graphics.Bitmap
import android.graphics.Rect
import com.example.guandanassistant.logic.Card
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * 扑克牌识别器 - 使用 TensorFlow Lite 模型识别手牌
 */
class CardRecognizer(private val interpreter: Interpreter) {
    
    companion object {
        private const val INPUT_SIZE = 224
        private const val NUM_CLASSES = 15 // 2-10,J,Q,K,A,小王，大王
        private const val CONFIDENCE_THRESHOLD = 0.5f
    }
    
    /**
     * 从图像中识别扑克牌
     * @param bitmap 输入图像
     * @return 识别出的牌列表
     */
    fun recognize(bitmap: Bitmap): List<DetectedCard> {
        val results = mutableListOf<DetectedCard>()
        
        // 预处理图像
        val inputBuffer = preprocessImage(bitmap)
        
        // 运行推理
        val outputBuffer = Array(1) { FloatArray(NUM_CLASSES) }
        interpreter.run(inputBuffer, outputBuffer)
        
        // 解析结果
        val probabilities = outputBuffer[0]
        for (i in probabilities.indices) {
            if (probabilities[i] > CONFIDENCE_THRESHOLD) {
                val rank = indexToRank(i)
                if (rank != null) {
                    results.add(DetectedCard(rank, probabilities[i]))
                }
            }
        }
        
        return results
    }
    
    /**
     * 从图像区域识别单张牌
     */
    fun recognizeSingle(bitmap: Bitmap, roi: Rect): DetectedCard? {
        val cropped = Bitmap.createBitmap(bitmap, roi.left, roi.top, roi.width(), roi.height())
        val recognized = recognize(cropped)
        return recognized.maxByOrNull { it.confidence }
    }
    
    private fun preprocessImage(bitmap: Bitmap): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(4 * INPUT_SIZE * INPUT_SIZE * 3)
        buffer.order(ByteOrder.nativeOrder())
        
        val scaled = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)
        
        for (i in 0 until INPUT_SIZE) {
            for (j in 0 until INPUT_SIZE) {
                val pixel = scaled.getPixel(j, i)
                buffer.putFloat(((pixel shr 16 and 0xFF) - 127.0f) / 128.0f)
                buffer.putFloat(((pixel shr 8 and 0xFF) - 127.0f) / 128.0f)
                buffer.putFloat(((pixel and 0xFF) - 127.0f) / 128.0f)
            }
        }
        
        buffer.rewind()
        scaled.recycle()
        return buffer
    }
    
    private fun indexToRank(index: Int): Int? {
        return when (index) {
            in 0..7 -> index + 2  // 2-9
            8 -> 10
            9 -> 11  // J
            10 -> 12 // Q
            11 -> 13 // K
            12 -> 14 // A
            13 -> Card.RANK_SMALL_JOKER
            14 -> Card.RANK_BIG_JOKER
            else -> null
        }
    }
    
    /**
     * 加载 TFLite 模型
     */
    companion object {
        fun loadModel(filePath: String): Interpreter {
            val fileDescriptor = FileInputStream(filePath)
            val fileChannel = fileDescriptor.channel
            val mappedBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, 0, fileChannel.size())
            return Interpreter(mappedBuffer)
        }
    }
}

/**
 * 检测到的牌
 */
data class DetectedCard(
    val rank: Int,
    val confidence: Float,
    val suit: Int = Card.SUIT_HEART // 默认红心，实际应用中需要从图像识别花色
) {
    fun toCard(): Card {
        return Card(rank, suit)
    }
}