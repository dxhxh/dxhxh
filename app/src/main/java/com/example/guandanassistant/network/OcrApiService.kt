package com.example.guandanassistant.network

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.guandanassistant.logic.Card
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * OCR API 服务 - 支持本地 MLKit 和云端 CSDN OCR 接口识别牌面
 */
class OcrApiService {
    
    companion object {
        private const val API_URL = "https://models.csdn.net/v1/images/ocr"
        private const val API_KEY = "sk-bttyebavqpmmupsv"
        private const val TAG = "OcrApiService"
        
        // 本地 OCR 置信度阈值，低于此值则使用云端 fallback
        private const val LOCAL_CONFIDENCE_THRESHOLD = 0.8f
    }
    
    /**
     * 通过 Bitmap 进行 OCR 识别
     * @param bitmap 待识别的图片
     * @return 识别出的文字内容
     */
    suspend fun recognize(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        try {
            // 将 Bitmap 转换为 Base64
            val byteArray = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArray)
            val base64Image = Base64.encodeToString(byteArray.toByteArray(), Base64.NO_WRAP)
            
            // 构建请求
            val url = URL(API_URL)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $API_KEY")
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            
            // 构建请求体
            val requestBody = JSONObject().apply {
                put("model", "default_ocr")
                put("url", "data:image/jpeg;base64,$base64Image")
            }
            
            connection.outputStream.use { os ->
                os.write(requestBody.toString().toByteArray())
            }
            
            // 读取响应
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(response)
                
                // 解析返回结果
                if (jsonResponse.has("data")) {
                    return@withContext jsonResponse.getString("data")
                } else {
                    return@withContext ""
                }
            } else {
                val errorResponse = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                println("OCR API Error: $responseCode - $errorResponse")
                return@withContext ""
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext ""
        }
    }
    
    /**
     * 从 Bitmap 识别牌面，返回 Card 对象列表
     * 优先使用本地 MLKit，失败或置信度低时使用云端 API
     */
    suspend fun recognizeCardsFromBitmap(bitmap: Bitmap): List<Card> = withContext(Dispatchers.IO) {
        try {
            // 先尝试本地 MLKit OCR
            val localResult = recognizeWithMLKit(bitmap)
            
            if (localResult.isNotEmpty() && localResult.confidence >= LOCAL_CONFIDENCE_THRESHOLD) {
                Log.d(TAG, "本地 OCR 成功，置信度：${localResult.confidence}")
                return@withContext localResult.cards
            } else {
                // 本地识别失败或置信度低，使用云端 API
                Log.d(TAG, "本地 OCR 置信度不足，使用云端 API")
                val cloudResult = recognizeWithCloud(bitmap)
                return@withContext cloudResult
            }
        } catch (e: Exception) {
            Log.e(TAG, "OCR 识别失败：${e.message}")
            // 失败时尝试云端 API
            try {
                return@withContext recognizeWithCloud(bitmap)
            } catch (e2: Exception) {
                Log.e(TAG, "云端 OCR 也失败：${e2.message}")
                return@withContext emptyList()
            }
        }
    }
    
    /**
     * 使用 MLKit 进行本地 OCR 识别
     */
    private fun recognizeWithMLKit(bitmap: Bitmap): OcrLocalResult {
        val recognizer = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        val image = InputImage.fromBitmap(bitmap, 0)
        
        val result = recognizer.process(image).result
        
        val recognizedCards = mutableListOf<Card>()
        var totalConfidence = 0f
        var blockCount = 0
        
        for (block in result.textBlocks) {
            val blockConfidence = block.confidence ?: 0f
            totalConfidence += blockConfidence
            blockCount++
            
            for (line in block.lines) {
                val text = line.text
                val cards = parseCardText(text)
                cards.forEach { cardText ->
                    val card = textToCard(cardText)
                    if (card != null) {
                        recognizedCards.add(card)
                    }
                }
            }
        }
        
        val avgConfidence = if (blockCount > 0) totalConfidence / blockCount else 0f
        
        return OcrLocalResult(recognizedCards, avgConfidence)
    }
    
    /**
     * 使用云端 API 进行 OCR 识别
     */
    private suspend fun recognizeWithCloud(bitmap: Bitmap): List<Card> {
        val ocrText = recognize(bitmap)
        return parseCardText(ocrText).mapNotNull { textToCard(it) }
    }
    
    /**
     * 解析 OCR 结果，提取扑克牌信息
     * @param ocrResult OCR 识别的原始文本
     * @return 识别出的牌的文本列表
     */
    fun parseCardText(ocrResult: String): List<String> {
        val cards = mutableListOf<String>()
        
        // 匹配模式：花色 + 点数，如 "红桃 A", "黑桃 10", "方片 K", "梅花 2"
        val patterns = listOf(
            Regex("(红桃 | 红心|♥)[A2-9JQK10]+"),
            Regex("(黑桃 | 黑尖|♠)[A2-9JQK10]+"),
            Regex("(方片 | 方块|♦)[A2-9JQK10]+"),
            Regex("(梅花 | 草花|♣)[A2-9JQK10]+"),
            Regex("(大王 | 小王)")
        )
        
        for (pattern in patterns) {
            val matches = pattern.findAll(ocrResult)
            matches.forEach { matchResult ->
                cards.add(matchResult.value)
            }
        }
        
        return cards
    }
    
    /**
     * 将牌面文本转换为 Card 对象
     */
    private fun textToCard(text: String): Card? {
        return when {
            // 大王
            text.contains("大王") -> Card(Card.RANK_BIG_JOKER, Card.SUIT_JOKER)
            // 小王
            text.contains("小王") -> Card(Card.RANK_SMALL_JOKER, Card.SUIT_JOKER)
            // 红桃/红心
            text.matches(Regex(".*(红桃 | 红心|♥).*")) -> {
                val rank = extractRank(text)
                if (rank != null) Card(rank, Card.SUIT_HEART) else null
            }
            // 黑桃/黑尖
            text.matches(Regex(".*(黑桃 | 黑尖|♠).*")) -> {
                val rank = extractRank(text)
                if (rank != null) Card(rank, Card.SUIT_SPADE) else null
            }
            // 方片/方块
            text.matches(Regex(".*(方片 | 方块|♦).*")) -> {
                val rank = extractRank(text)
                if (rank != null) Card(rank, Card.SUIT_DIAMOND) else null
            }
            // 梅花/草花
            text.matches(Regex(".*(梅花 | 草花|♣).*")) -> {
                val rank = extractRank(text)
                if (rank != null) Card(rank, Card.SUIT_CLUB) else null
            }
            else -> null
        }
    }
    
    /**
     * 从文本中提取点数
     */
    private fun extractRank(text: String): Int? {
        return when {
            text.contains("A") || text.contains("1") && !text.contains("10") -> Card.RANK_A
            text.contains("K") -> Card.RANK_K
            text.contains("Q") -> Card.RANK_Q
            text.contains("J") -> Card.RANK_J
            text.contains("10") -> 10
            text.contains("9") -> 9
            text.contains("8") -> 8
            text.contains("7") -> 7
            text.contains("6") -> 6
            text.contains("5") -> 5
            text.contains("4") -> 4
            text.contains("3") -> 3
            text.contains("2") -> 2
            else -> null
        }
    }
}

/**
 * 本地 OCR 识别结果
 */
data class OcrLocalResult(
    val cards: List<Card>,
    val confidence: Float
)