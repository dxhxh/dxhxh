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
import com.example.guandanassistant.network.OcrApiService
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
    
    private fun ImageProxy.toBitmap(): Bitmap {
        val buffer = planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        
        return Bitmap.createBitmap(
            width,
            height,
            Bitmap.Config.ARGB_8888
        ).apply {
            copyPixelsFromBuffer(java.nio.ByteBuffer.wrap(bytes))
        }
    }
    
    private suspend fun calculateSuggestion(hand: List<Card>): String {
        return withContext(Dispatchers.Default) {
            // TODO: 集成本地 AI 策略计算
            // 目前返回简单提示
            when {
                hand.isEmpty() -> "等待识别..."
                hand.size < 5 -> "手牌不足，等待发牌"
                else -> {
                    val hasBomb = hand.groupingBy { it.rank }.eachCount().any { it.value >= 4 }
                    if (hasBomb) "有炸弹！考虑保留" 
                    else "建议先出单张或小对子"
                }
            }
        }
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
            
            database.cardDao().insertAll(entities)
            _playedCards.value = database.cardDao().getAllPlayedCards()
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