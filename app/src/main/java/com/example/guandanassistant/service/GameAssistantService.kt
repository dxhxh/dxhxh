package com.example.guandanassistant.service

import android.app.*
import android.content.Intent
import android.graphics.Bitmap
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.example.guandanassistant.GuandanApplication
import com.example.guandanassistant.database.AppDatabase
import com.example.guandanassistant.database.CardEntity
import com.example.guandanassistant.logic.Card
import com.example.guandanassistant.logic.CardTypeRecognizer
import com.example.guandanassistant.logic.PlayStrategy
import com.example.guandanassistant.network.OcrApiService
import com.example.guandanassistant.service.HUDOverlayService
import com.example.guandanassistant.vision.CameraAnalyzer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * 游戏辅助服务 - 后台运行，负责摄像头采集和牌面识别
 */
class GameAssistantService : LifecycleService() {

    private val binder = LocalBinder()
    
    private lateinit var cameraExecutor: ExecutorService
    private var imageAnalysis: ImageAnalysis? = null
    private var preview: Preview? = null
    private var camera: Camera? = null
    private var cameraProvider: ProcessCameraProvider? = null
    
    private val ocrApiService = OcrApiService()
    private lateinit var database: AppDatabase
    
    // 当前识别到的手牌
    private val _currentHand = MutableStateFlow<List<Card>>(emptyList())
    val currentHand: StateFlow<List<Card>> = _currentHand
    
    // 出牌建议
    private val _suggestion = MutableStateFlow<String>("等待识别...")
    val suggestion: StateFlow<String> = _suggestion
    
    // 已出牌记录
    private val _playedCards = MutableStateFlow<List<CardEntity>>(emptyList())
    val playedCards: StateFlow<List<CardEntity>> = _playedCards
    
    private var isAnalyzing = false
    private val analysisLock = Any()
    
    inner class LocalBinder : Binder() {
        fun getService(): GameAssistantService = this@GameAssistantService
    }
    
    override fun onCreate() {
        super.onCreate()
        
        database = AppDatabase.getDatabase(this)
        cameraExecutor = Executors.newSingleThreadExecutor()
        
        createNotificationChannel()
        startForeground()
        
        // 加载已出牌记录
        lifecycleScope.launch {
            _playedCards.value = database.cardDao().getAllPlayedCards()
        }
    }
    
    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_STICKY
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                GuandanApplication.CHANNEL_ID,
                "掼蛋助手服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "游戏辅助后台服务"
                setShowBadge(false)
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun startForeground() {
        val notification = NotificationCompat.Builder(this, GuandanApplication.CHANNEL_ID)
            .setContentTitle("掼蛋 AI 助手")
            .setContentText("正在运行...")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .build()
        
        startForeground(1, notification)
    }
    
    /**
     * 启动摄像头分析
     */
    fun startCameraAnalysis() {
        if (cameraProvider != null) {
            return
        }
        
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                
                preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(null) // 后台服务不需要预览
                }
                
                imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            processFrame(imageProxy)
                        }
                    }
                
                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                
                cameraProvider?.unbindAll()
                camera = cameraProvider?.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageAnalysis
                )
                
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(this))
    }
    
    /**
     * 停止摄像头分析
     */
    fun stopCameraAnalysis() {
        cameraProvider?.unbindAll()
        cameraProvider = null
        camera = null
    }
    
    @androidx.camera.core.ExperimentalGetImage
    private fun processFrame(imageProxy: ImageProxy) {
        synchronized(analysisLock) {
            if (isAnalyzing) {
                imageProxy.close()
                return
            }
            isAnalyzing = true
        }
        
        lifecycleScope.launch(Dispatchers.Default) {
            try {
                val bitmap = imageProxy.toBitmap()
                
                // 使用 OCR API 识别牌面
                val cards = ocrApiService.recognizeCardsFromBitmap(bitmap)
                
                if (cards.isNotEmpty()) {
                    _currentHand.value = cards
                    
                    // 计算最佳出牌建议
                    val suggestionText = calculateSuggestion(cards)
                    _suggestion.value = suggestionText
                    
                    // 更新 HUD 显示并语音播报
                    HUDOverlayService.updateSuggestion(suggestionText)
                    HUDOverlayService.speak(suggestionText)
                }
                
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                imageProxy.close()
                synchronized(analysisLock) {
                    isAnalyzing = false
                }
            }
        }
    }
    
    @androidx.camera.core.ExperimentalGetImage
    private fun ImageProxy.toBitmap(): Bitmap {
        val image = image ?: return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        
        val buffer = planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        
        // 对于 RGBA_8888 格式，直接使用字节数组创建 Bitmap
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            copyPixelsFromBuffer(java.nio.ByteBuffer.wrap(bytes))
        }
    }
    
    private suspend fun calculateSuggestion(hand: List<Card>): String {
        return withContext(Dispatchers.Default) {
            if (hand.isEmpty()) {
                return@withContext "等待识别..."
            }
            
            if (hand.size < 5) {
                return@withContext "手牌不足，等待发牌"
            }
            
            try {
                // 使用策略引擎计算最佳出牌
                val lastPlayedCards = _playedCards.value.takeLast(5).map { 
                    Card(it.rank, it.suit) 
                }
                
                val lastPlayResult = if (lastPlayedCards.isNotEmpty()) {
                    CardTypeRecognizer.recognize(lastPlayedCards)
                } else {
                    null
                }
                
                val bestPlay = PlayStrategy.calculateBestPlay(
                    handCards = hand,
                    lastPlayed = lastPlayResult,
                    playedHistory = _playedCards.value,
                    isMyTurn = true
                )
                
                if (bestPlay.isEmpty()) {
                    // 无法管牌或自由出牌
                    val handType = CardTypeRecognizer.recognize(hand)
                    return@withContext buildSuggestionText(hand, handType, null)
                } else {
                    val playType = CardTypeRecognizer.recognize(bestPlay)
                    return@withContext buildSuggestionText(bestPlay, playType, lastPlayResult)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                return@withContext "建议：${getSimpleSuggestion(hand)}"
            }
        }
    }
    
    /**
     * 构建建议文本
     */
    private fun buildSuggestionText(
        cards: List<Card>,
        playType: com.example.guandanassistant.logic.CardTypeResult?,
        lastPlay: com.example.guandanassistant.logic.CardTypeResult?
    ): String {
        if (playType == null || cards.isEmpty()) {
            return "建议过牌"
        }
        
        val cardNames = cards.joinToString(" ") { it.toString() }
        val typeName = getPlayTypeName(playType.type)
        
        return if (lastPlay != null && lastPlay.type != com.example.guandanassistant.logic.CardType.UNKNOWN) {
            "管牌：$cardNames（$typeName）"
        } else {
            "出牌：$cardNames（$typeName）"
        }
    }
    
    /**
     * 获取牌型名称
     */
    private fun getPlayTypeName(type: com.example.guandanassistant.logic.CardType): String {
        return when (type) {
            com.example.guandanassistant.logic.CardType.SINGLE -> "单张"
            com.example.guandanassistant.logic.CardType.PAIR -> "对子"
            com.example.guandanassistant.logic.CardType.TRIPLE -> "三张"
            com.example.guandanassistant.logic.CardType.BOMB -> "炸弹"
            com.example.guandanassistant.logic.CardType.KING_BOMB -> "王炸"
            com.example.guandanassistant.logic.CardType.TRIPLE_WITH_ONE -> "三带一"
            com.example.guandanassistant.logic.CardType.TRIPLE_WITH_PAIR -> "三带二"
            com.example.guandanassistant.logic.CardType.TWO_TRIPLES -> "木板"
            com.example.guandanassistant.logic.CardType.STEEL_PLATE -> "钢板"
            com.example.guandanassistant.logic.CardType.STRAIGHT -> "顺子"
            com.example.guandanassistant.logic.CardType.CONSECUTIVE_PAIRS -> "连对"
            com.example.guandanassistant.logic.CardType.FOUR_WITH_TWO -> "四带二"
            com.example.guandanassistant.logic.CardType.FOUR_WITH_TWO_PAIRS -> "四带两对"
            else -> "未知"
        }
    }
    
    /**
     * 简单建议（fallback）
     */
    private fun getSimpleSuggestion(hand: List<Card>): String {
        val sorted = hand.sortedBy { it.rank }
        val rankCount = sorted.groupingBy { it.rank }.eachCount()
        
        // 找最小的单张
        val singleMin = rankCount.entries.find { it.value == 1 }?.key
        if (singleMin != null) {
            val card = sorted.first { it.rank == singleMin }
            return "建议出 $card"
        }
        
        // 找最小的对子
        val pairMin = rankCount.entries.find { it.value == 2 }?.key
        if (pairMin != null) {
            return "建议出对$pairMin"
        }
        
        // 找最小的三张
        val tripleMin = rankCount.entries.find { it.value == 3 }?.key
        if (tripleMin != null) {
            return "建议出三张$tripleMin"
        }
        
        // 检查是否有炸弹
        val bombRank = rankCount.entries.find { it.value == 4 }?.key
        if (bombRank != null) {
            return "有炸弹！建议保留"
        }
        
        return "建议出最小牌"
    }
    
    /**
     * 记录打出的牌
     */
    suspend fun recordPlayedCards(cards: List<Card>) {
        withContext(Dispatchers.IO) {
            val entities = cards.map { card ->
                CardEntity(
                    rank = card.rank,
                    suit = card.suit,
                    timestamp = System.currentTimeMillis()
                )
            }
            
            database.cardDao().insertCards(entities)
            _playedCards.value = database.cardDao().getRecentCards(100)
        }
    }
    
    /**
     * 清空出牌记录
     */
    suspend fun clearPlayedCards() {
        withContext(Dispatchers.IO) {
            database.cardDao().deleteAll()
            _playedCards.value = emptyList()
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        stopCameraAnalysis()
    }
}