package com.example.guandanassistant.network

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * OCR API 服务 - 调用 CSDN OCR 接口识别牌面
 */
class OcrApiService {
    
    companion object {
        private const val API_URL = "https://models.csdn.net/v1/images/ocr"
        private const val API_KEY = "sk-bttyebavqpmmupsv"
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
     * 解析 OCR 结果，提取扑克牌信息
     * @param ocrResult OCR 识别的原始文本
     * @return 识别出的牌的列表（格式：["红桃 A", "方块 10", ...]）
     */
    fun parseCardText(ocrResult: String): List<String> {
        val cards = mutableListOf<String>()
        
        // 简单的正则匹配扑克牌表示
        // 匹配模式：花色 + 点数，如 "红桃A", "黑桃10", "方片K", "梅花2"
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
}