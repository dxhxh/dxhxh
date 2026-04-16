package com.example.guandanassistant.ui

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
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
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.guandanassistant.logic.Card
import com.example.guandanassistant.logic.PlayStrategy
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * HUD 悬浮窗服务 - 在 AI 眼镜上显示半透明提示层
 */
class HudOverlayService : Service() {
    
    private var hudView: View? = null
    private var windowManager: WindowManager? = null
    
    // 状态数据
    var suggestionText by mutableStateOf("等待识别...")
    var playedCardsList by mutableStateOf<List<Card>>(emptyList())
    
    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createHudOverlay()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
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
            y = 50 // 距离顶部 50dp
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
    
    /**
     * 更新建议文本
     */
    fun updateSuggestion(text: String) {
        suggestionText = text
        refreshView()
    }
    
    /**
     * 更新已出牌列表
     */
    fun updatePlayedCards(cards: List<Card>) {
        playedCardsList = cards
        refreshView()
    }
    
    private fun refreshView() {
        // 重新组合内容以触发重组
        hudView?.let { view ->
            (view as ComposeView).setContent {
                MaterialTheme {
                    HudContent(
                        suggestion = suggestionText,
                        playedCards = playedCardsList
                    )
                }
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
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
            containerColor = Color.Black.copy(alpha = 0.7f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 出牌建议区域
            Text(
                text = "💡 建议：$suggestion",
                color = Color(0xFF4CAF50),
                fontSize = 16.sp,
                modifier = Modifier.fillMaxWidth()
            )
            
            Divider(color = Color.White.copy(alpha = 0.3f))
            
            // 已出牌记录（滚动）
            Text(
                text = "📋 已出牌 (${playedCards.size}张):",
                color = Color.White,
                fontSize = 12.sp
            )
            
            if (playedCards.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(playedCards.takeLast(20)) { card ->
                        Text(
                            text = card.toString(),
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                }
            } else {
                Text(
                    text = "暂无记录",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }
    }
}