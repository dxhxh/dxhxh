package com.example.guandanassistant

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.lifecycleScope
import com.example.guandanassistant.service.GameAssistantService
import com.example.guandanassistant.service.HUDOverlayService
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var isServiceRunning by mutableStateOf(false)
    private var hasOverlayPermission by mutableStateOf(false)
    private var showPermissionDialog by mutableStateOf(false)

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        hasOverlayPermission = Settings.canDrawOverlays(this)
        if (!hasOverlayPermission) {
            showPermissionDialog = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        checkOverlayPermission()
        
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF00E676),
                    secondary = Color(0xFF2979FF),
                    background = Color(0xFF121212),
                    surface = Color(0xFF1E1E1E)
                )
            ) {
                GuandanAssistantApp(
                    isServiceRunning = isServiceRunning,
                    hasOverlayPermission = hasOverlayPermission,
                    onStartService = { startAssistantService() },
                    onStopService = { stopAssistantService() },
                    onRequestOverlayPermission = { requestOverlayPermission() },
                    onShowHistory = { showCardHistory() }
                )
            }
        }
    }

    private fun checkOverlayPermission() {
        hasOverlayPermission = Settings.canDrawOverlays(this)
        if (!hasOverlayPermission) {
            showPermissionDialog = true
        }
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        overlayPermissionLauncher.launch(intent)
    }

    private fun startAssistantService() {
        if (!hasOverlayPermission) {
            showPermissionDialog = true
            return
        }

        // 启动后台游戏辅助服务（摄像头采集）
        val assistantIntent = Intent(this, GameAssistantService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(assistantIntent)
        } else {
            startService(assistantIntent)
        }

        // 启动悬浮窗服务
        val hudIntent = Intent(this, HUDOverlayService::class.java)
        startService(hudIntent)

        isServiceRunning = true
    }

    private fun stopAssistantService() {
        val assistantIntent = Intent(this, GameAssistantService::class.java)
        stopService(assistantIntent)

        val hudIntent = Intent(this, HUDOverlayService::class.java)
        stopService(hudIntent)

        isServiceRunning = false
    }

    private fun showCardHistory() {
        val intent = Intent(this, HistoryActivity::class.java)
        startActivity(intent)
    }

    @Composable
    private fun GuandanAssistantApp(
        isServiceRunning: Boolean,
        hasOverlayPermission: Boolean,
        onStartService: () -> Unit,
        onStopService: () -> Unit,
        onRequestOverlayPermission: () -> Unit,
        onShowHistory: () -> Unit
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // 标题
                Text(
                    text = "掼蛋 AI 助手",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00E676)
                )

                Text(
                    text = "雷鸟 X3 Pro 专用版",
                    fontSize = 14.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(32.dp))

                // 状态指示器
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "服务状态",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .padding(end = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isServiceRunning) 12.dp else 8.dp)
                                            .let {
                                                if (isServiceRunning) {
                                                    it.background(
                                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                                            listOf(Color(0xFF00E676), Color(0xFF00C853))
                                                        ),
                                                        shape = RoundedCornerShape(6.dp)
                                                    )
                                                } else {
                                                    it.background(Color.DarkGray, shape = RoundedCornerShape(4.dp))
                                                }
                                            }
                                    )
                                }
                                Text(
                                    text = if (isServiceRunning) "运行中" else "已停止",
                                    fontSize = 14.sp,
                                    color = if (isServiceRunning) Color(0xFF00E676) else Color.Gray
                                )
                            }
                        }

                        Divider(color = Color.DarkGray.copy(alpha = 0.5f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "悬浮窗权限",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (hasOverlayPermission) "已授权" else "未授权",
                                fontSize = 14.sp,
                                color = if (hasOverlayPermission) Color(0xFF00E676) else Color(0xFFFF5252)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 控制按钮
                if (!isServiceRunning) {
                    Button(
                        onClick = onStartService,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00E676)
                        )
                    ) {
                        Text(
                            text = "开始游戏辅助",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.Black
                        )
                    }
                } else {
                    Button(
                        onClick = onStopService,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF5252)
                        )
                    ) {
                        Text(
                            text = "停止游戏辅助",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }

                if (!hasOverlayPermission) {
                    OutlinedButton(
                        onClick = onRequestOverlayPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "授予悬浮窗权限",
                            fontSize = 16.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = onShowHistory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "查看出牌记录",
                        fontSize = 16.sp
                    )
                }

                // 使用说明
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1E1E1E).copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "使用说明：",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF00E676)
                        )
                        Text(
                            text = "1. 确保眼镜摄像头对准牌桌\n2. 点击「开始游戏辅助」启动识别\n3. AI 将实时分析牌面并给出建议\n4. 悬浮窗显示最佳出牌提示",
                            fontSize = 12.sp,
                            color = Color.LightGray
                        )
                    }
                }
            }
        }

        // 权限提示对话框
        if (showPermissionDialog) {
            Dialog(onDismissRequest = { showPermissionDialog = false }) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "需要悬浮窗权限",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "为了在眼镜上显示出牌提示，需要授予悬浮窗权限。请在设置中找到「掼蛋 AI 助手」并允许「显示在其他应用上层」。",
                            fontSize = 14.sp,
                            color = Color.LightGray
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showPermissionDialog = false }) {
                                Text("取消")
                            }
                            Button(
                                onClick = {
                                    showPermissionDialog = false
                                    onRequestOverlayPermission()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF00E676)
                                )
                            ) {
                                Text("去授权", color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}