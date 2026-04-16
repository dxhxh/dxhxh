package com.example.guandanassistant.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.guandanassistant.logic.Card

/**
 * HUD 悬浮窗服务 - 在 AI 眼镜上显示半透明提示层
 */
class HUDOverlayService : Service(), TextToSpeech.OnInitListener {
    
    private var hudView: ComposeView? = null
    private var windowManager: WindowManager? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    
    companion object {
        var instance: HUDOverlayService? = null
            private set
        
        var suggestionText: String by mutableStateOf("等待识别...")
        var playedCardsList: List<Card> by mutableStateOf(emptyList())
        var isVoiceEnabled: Boolean = true
        
        fun updateSuggestion(text: String) {
            suggestionText = text
            instance?.refreshView()
        }
        
        fun updatePlayedCards(cards: List<Card>) {
            playedCardsList = cards
            instance?.refreshView()
        }
        
        fun speak(text: String) {
            instance?.speakText(text)
        }
        
        fun setVoiceEnabled(enabled: Boolean) {
            isVoiceEnabled = enabled
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        
        // 初始化 TTS
        tts = TextToSpeech(this, this)
        
        createHudOverlay()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(java.util.Locale.CHINESE)
            if (result == TextToSpeech.LANG_MISSING_DATA || 
                result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Toast.makeText(this, "TTS 语言不支持", Toast.LENGTH_SHORT).show()
            } else {
                isTtsReady = true
            }
        }
    }
    
    /**
     * 语音播报文本
     */
    private fun speakText(text: String) {
        if (!isVoiceEnabled || !isTtsReady) return
        
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }
    
    /**
     * 创建 HUD 悬浮窗
     */
    private fun createHudOverlay() {
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (50 * resources.displayMetrics.density).toInt() // 距离顶部 50dp
        }
        
        hudView = ComposeView(this).apply {
            setContent {
                MaterialTheme {
                    HudContent(
                        suggestion = suggestionText,
                        playedCards = playedCardsList
                    )
                }
            }
        }
        
        windowManager?.addView(hudView, layoutParams)
    }
    
    private fun refreshView() {
        hudView?.setContent {
            MaterialTheme {
                HudContent(
                    suggestion = suggestionText,
                    playedCards = playedCardsList
                )
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        instance = null
        
        // 释放 TTS 资源
        tts?.stop()
        tts?.shutdown()
        tts = null
        
        hudView?.let { windowManager?.removeView(it) }
        hudView = null
    }
}

/**
 * HUD 内容布局
 */
@Composable
fun HudContent(
    suggestion: String,
    playedCards: List<Card>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Black.copy(alpha = 0.8f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 出牌建议区域
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "💡 ",
                    fontSize = 18.sp
                )
                Column {
                    Text(
                        text = "建议出牌",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                    Text(
                        text = suggestion,
                        color = Color(0xFF00E676),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Divider(color = Color.White.copy(alpha = 0.3f))
            
            // 已出牌记录（滚动）
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📋 已出牌",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${playedCards.size}张",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                if (playedCards.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(playedCards.takeLast(30).reversed()) { card ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = card.toString(),
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "暂无出牌记录",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}