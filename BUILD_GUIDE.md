# 掼蛋 AI 眼镜助手 - 构建与部署指南

## 🚀 快速开始（5 分钟部署）

### 完整操作流程

```bash
# 步骤 1：启用雷鸟 X3 Pro 开发者模式
# 在眼镜上：设置 → 关于设备 → 连续点击「版本号」7 次 → 返回设置 → 开发者选项 → 开启 USB 调试

# 步骤 2：连接眼镜到电脑
# 使用 USB-C 数据线连接眼镜和电脑

# 步骤 3：验证设备连接
adb devices
# 应输出：序列号    device

# 步骤 4：构建 APK
./gradlew clean assembleDebug

# 步骤 5：安装到眼镜
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 步骤 6：授予必要权限
adb shell appops set com.example.guandanassistant CAMERA allow
adb shell appops set com.example.guandanassistant SYSTEM_ALERT_WINDOW allow
adb shell appops set com.example.guandanassistant RECORD_AUDIO allow

# 步骤 7：启动应用
adb shell am start -n com.example.guandanassistant/.MainActivity

# 步骤 8：验证运行
adb logcat | grep GuandanAssistant
```

---

## 📋 前置准备

### 1. 开发环境

```bash
# 安装 JDK 17
sudo apt install openjdk-17-jdk

# 验证 Java 版本
java -version  # 应显示 17.x.x
```

### 2. Android Studio

- 下载：https://developer.android.com/studio
- 推荐版本：Android Studio Hedgehog (2023.1.1) 或更新
- 安装后配置：
  - SDK Platform: Android 14 (API 34)
  - Build Tools: 34.0.0
  - NDK (可选): 25.2.9519653

### 3. 雷鸟 X3 Pro 设备准备

#### 启用开发者模式（详细步骤）

1. **佩戴眼镜**并确保已开机
2. **进入设置**：通过语音指令"打开设置"或手势操作
3. **找到关于设备**：设置 → 系统 → 关于设备
4. **激活开发者模式**：连续点击「版本号」7 次，会提示"您已成为开发者"
5. **返回设置主菜单**，找到新出现的「开发者选项」
6. **开启 USB 调试**：勾选确认

#### 连接设备

```bash
# 使用 USB-C 数据线连接眼镜和电脑

# 验证连接
adb devices

# 预期输出示例：
# List of devices attached
# X3PRO20240101    device

# 如果显示 unauthorized，请在眼镜上确认授权弹窗
```

#### 雷鸟 X3 Pro 特定配置

```bash
# 检查设备型号
adb shell getprop ro.product.model

# 检查 Android 版本（应为 Android 10+）
adb shell getprop ro.build.version.release

# 检查屏幕分辨率（用于 UI 适配）
adb shell wm size
# 雷鸟 X3 Pro 典型值：等效 1920x720（双目合计）
```

---

## 🔨 构建方式

### ⚡ 推荐：命令行快速构建

```bash
# 清理并构建 Debug 版（最常用）
./gradlew clean assembleDebug

# 构建产物位置
ls -lh app/build/outputs/apk/debug/app-debug.apk

# 预计大小：15-25 MB（取决于是否包含 ML 模型）
```

### 方式一：Android Studio 图形化构建

1. **打开项目**
   ```
   File → Open → 选择项目根目录
   ```

2. **同步 Gradle**
   ```
   File → Sync Project with Gradle Files
   ```

3. **构建 Debug 版**
   ```
   Build → Build Bundle(s) / APK(s) → Build APK(s)
   ```

4. **构建 Release 版**
   ```
   Build → Generate Signed Bundle / APK
   → 选择 APK
   → 创建/选择密钥
   → 选择 release 构建类型
   → 完成
   ```

### 方式二：命令行构建

```bash
# 进入项目目录
cd /path/to/GuandanAssistant

# 赋予 Gradle 执行权限
chmod +x gradlew

# 清理并构建 Debug 版
./gradlew clean assembleDebug

# 构建 Release 版（需要先配置签名）
./gradlew assembleRelease

# 查看构建输出
ls -lh app/build/outputs/apk/
```

### 方式三：使用 Inscode 平台

在 Inscode IDE 中：
1. 打开项目
2. 右侧面板点击「构建」
3. 等待构建完成
4. 下载生成的 APK

---

## 📲 安装到设备

### 🎯 雷鸟 X3 Pro 专用安装流程

#### 方式一：ADB 一键安装（推荐）

```bash
# 完整安装脚本
#!/bin/bash

echo "🔍 检测设备..."
adb devices | grep device

if [ $? -ne 0 ]; then
    echo "❌ 未检测到设备，请检查 USB 连接和开发者模式"
    exit 1
fi

echo "🔨 构建 APK..."
./gradlew clean assembleDebug

if [ $? -ne 0 ]; then
    echo "❌ 构建失败"
    exit 1
fi

echo "📲 安装应用..."
adb install -r app/build/outputs/apk/debug/app-debug.apk

echo "🔐 授予权限..."
adb shell appops set com.example.guandanassistant CAMERA allow
adb shell appops set com.example.guandanassistant SYSTEM_ALERT_WINDOW allow
adb shell appops set com.example.guandanassistant RECORD_AUDIO allow
adb shell appops set com.example.guandanassistant POST_NOTIFICATIONS allow

echo "🚀 启动应用..."
adb shell am start -n com.example.guandanassistant/.MainActivity

echo "✅ 完成！请在眼镜上查看应用"
```

保存为 `deploy_to_x3.sh`，执行：
```bash
chmod +x deploy_to_x3.sh
./deploy_to_x3.sh
```

### 方式一：ADB 直接安装

```bash
# 安装 Debug 版
adb install app/build/outputs/apk/debug/app-debug.apk

# 安装 Release 版
adb install app/build/outputs/apk/release/app-release.apk

# 如果已安装，覆盖安装
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 方式二：通过文件传输

1. 将 APK 复制到眼镜存储
   ```bash
   adb push app/build/outputs/apk/debug/app-debug.apk /sdcard/Download/
   ```

2. 在眼镜上使用文件管理器找到 APK 并点击安装

### 方式三：无线安装（需在同一网络）

```bash
# 切换到无线调试模式
adb tcpip 5555

# 断开 USB
adb disconnect

# 获取眼镜 IP 地址
# 在眼镜上：设置 → 关于设备 → 状态信息 → IP 地址

# 无线连接
adb connect <眼镜 IP 地址>:5555

# 安装应用
adb install app/build/outputs/apk/debug/app-debug.apk

# 恢复 USB 调试
adb usb
```

---

## 🧪 调试指南

### 雷鸟 X3 Pro 专属调试命令

```bash
# 查看眼镜电池状态
adb shell dumpsys battery

# 查看眼镜温度（防止过热降频）
adb shell cat /sys/class/thermal/thermal_zone*/temp

# 监控应用 CPU 占用
watch -n 1 'adb shell top -b -n 1 | grep com.example.guandanassistant'

# 抓取崩溃日志
adb logcat -d > crash_$(date +%Y%m%d_%H%M%S).log

# 截屏（用于问题复现）
adb shell screencap -p /sdcard/screenshot.png
adb pull /sdcard/screenshot.png
```

### 查看日志

```bash
# 实时查看应用日志
adb logcat | grep GuandanAssistant

# 过滤特定标签
adb logcat -s OcrApiService CameraAnalyzer PlayStrategy

# 保存日志到文件
adb logcat -d > crash_log.txt
```

### 断点调试

1. **Android Studio 中设置断点**
   - 在代码行号左侧点击添加断点

2. **以 Debug 模式启动**
   ```
   Run → Debug 'app'
   ```

3. **附加到运行中的进程**
   ```
   Run → Attach Debugger to Android Process
   → 选择 com.guandan.assistant
   ```

### 性能分析

```bash
# 查看 CPU 使用率
adb shell top | grep com.guandan.assistant

# 查看内存使用
adb shell dumpsys meminfo com.guandan.assistant

# 抓取堆栈跟踪
adb shell am dumpheap com.guandan.assistant /sdcard/heap.hprof
adb pull /sdcard/heap.hprof
```

---

## ⚙️ 配置说明

### 雷鸟 X3 Pro 特定优化

#### 1. 显示适配

雷鸟 X3 Pro 采用光波导显示方案，需注意：

```kotlin
// MainActivity.kt - 调整 UI 亮度和对比度
window.attributes = window.attributes.apply {
    screenBrightness = 0.8f  // 提高亮度（0.0-1.0）
}

// 使用高对比度配色
// 推荐：白底黑字或黑底黄字，避免低对比度颜色
```

#### 2. 交互适配

```kotlin
// 支持语音控制入口
// 在 AndroidManifest.xml 中添加
<intent-filter>
    <action android:name="android.intent.action.VOICE_COMMAND" />
</intent-filter>

// 支持手势操作
// 使用 MotionEvent 检测头部姿态变化
override fun onTouchEvent(event: MotionEvent): Boolean {
    // 实现简单的手势识别
}
```

#### 3. 功耗优化

```kotlin
// CameraAnalyzer.kt - 根据电量动态调整
val batteryLevel = context.registerReceiver(
    null, 
    IntentFilter(Intent.ACTION_BATTERY_CHANGED)
)?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100

private val ANALYSIS_INTERVAL = when {
    batteryLevel < 20 -> 2000L  // 低电量模式
    batteryLevel < 50 -> 1000L  // 节能模式
    else -> 500L                // 正常模式
}
```

### 1. OCR API 密钥配置

编辑 `app/build.gradle.kts`：

```kotlin
defaultConfig {
    // 替换为你的 CSDN OCR API 密钥
    buildConfigField("String", "OCR_API_KEY", "\"sk-your-api-key\"")
    buildConfigField("String", "OCR_API_URL", "\"https://models.csdn.net/v1/images/ocr\"")
}
```

重新构建：
```bash
./gradlew clean assembleDebug
```

### 2. 相机参数调整

编辑 `CameraPreview.kt`：

```kotlin
// 调整分辨率（根据眼镜摄像头规格）
val targetResolution = Size(1280, 720)  // 或 640x360

// 调整帧率间隔（CameraAnalyzer.kt）
private val ANALYSIS_INTERVAL = 500L  // 毫秒，值越大越省电
```

### 3. 数据库重置

```bash
# 清除应用数据（包括数据库）
adb shell pm clear com.guandan.assistant
```

---

## 🐛 常见问题排查

### 雷鸟 X3 Pro 特有問題

#### 问题 1：眼镜无法被 ADB 识别

```bash
# 解决方案
# 1. 重新插拔 USB-C 数据线
# 2. 尝试不同的 USB 端口（优先使用 USB 3.0）
# 3. 在眼镜上重新确认 USB 调试授权
# 4. 重启 ADB 服务
adb kill-server
adb start-server
adb devices

# 5. 如仍无效，重启眼镜
adb reboot
```

#### 问题 2：应用安装后无法启动

```bash
# 查看启动日志
adb logcat | grep -E "(GuandanAssistant|AndroidRuntime)"

# 清除应用数据重试
adb shell pm clear com.example.guandanassistant

# 卸载后重新安装
adb uninstall com.example.guandanassistant
adb install app/build/outputs/apk/debug/app-debug.apk
```

#### 问题 3：悬浮窗在眼镜上显示异常

```bash
# 雷鸟 X3 Pro 的悬浮窗需要特殊适配
# 检查权限
adb shell dumpsys appops com.example.guandanassistant | grep SYSTEM_ALERT_WINDOW

# 重新授权
adb shell appops set com.example.guandanassistant SYSTEM_ALERT_WINDOW allow

# 如仍无效，尝试调整悬浮窗类型
# 在 HUDOverlayService.kt 中修改：
# overlayParams.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
```

#### 问题 4：相机画面方向不正确

```bash
# 雷鸟 X3 Pro 相机可能需要旋转适配
# 查看相机信息
adb shell dumpsys media.camera

# 在 CameraPreview.kt 中调整：
val rotation = when (display.rotation) {
    Surface.ROTATION_0 -> 0
    Surface.ROTATION_90 -> 90
    Surface.ROTATION_180 -> 180
    Surface.ROTATION_270 -> 270
    else -> 0
}
```

#### 问题 5：眼镜过热导致降频

```bash
# 监控温度
adb shell cat /sys/class/thermal/thermal_zone0/temp

# 降低分析频率
# 在 CameraAnalyzer.kt 中增加 ANALYSIS_INTERVAL

# 暂停非必要功能
# 暂时关闭语音播报、减少 HUD 刷新率
```

### 问题 1：无法识别到设备

```bash
# 检查 USB 连接
adb devices

# 如果无设备显示：
# 1. 重新插拔 USB 线
# 2. 确认眼镜已开启 USB 调试
# 3. 尝试更换 USB 端口或线缆

# Windows 可能需要安装 ADB 驱动
# https://developer.android.com/studio/run/oem-usb
```

### 问题 2：安装失败

```bash
# 错误：INSTALL_FAILED_VERSION_DOWNGRADE
# 解决：卸载旧版本后重新安装
adb uninstall com.guandan.assistant

# 错误：INSTALL_PARSE_FAILED_NO_CERTIFICATE
# 解决：重新构建 APK
./gradlew clean assembleDebug
```

### 问题 3：悬浮窗不显示

```bash
# 检查权限是否授予
adb shell appops get com.guandan.assistant SYSTEM_ALERT_WINDOW

# 手动授权
adb shell appops set com.guandan.assistant SYSTEM_ALERT_WINDOW allow

# 或在眼镜上：
# 设置 → 应用管理 → 掼蛋 AI 助手 → 权限 → 悬浮窗（允许）
```

### 问题 4：相机无法启动

```bash
# 检查相机权限
adb shell appops get com.guandan.assistant CAMERA

# 授权相机权限
adb shell appops set com.guandan.assistant CAMERA allow

# 查看相机相关日志
adb logcat | grep CameraX
```

### 问题 5：OCR 识别失败

```bash
# 查看 OCR 服务日志
adb logcat -s OcrApiService

# 测试 API 连接
curl -X POST https://models.csdn.net/v1/images/ocr \
  -H "Authorization: Bearer sk-bttyebavqpmmupsv" \
  -H "Content-Type: application/json" \
  -d '{"model":"default_ocr","url":"data:image/jpeg;base64,..."}'
```

---

## 📊 性能优化建议

### 雷鸟 X3 Pro 硬件特性

| 参数 | 规格 | 优化建议 |
|------|------|----------|
| 处理器 | 高通 XR1 平台 | 避免多线程过度竞争 |
| 内存 | 3GB LPDDR4X | 控制应用在 300MB 以内 |
| 存储 | 32GB UFS | 定期清理缓存 |
| 电池 | 约 4 小时续航 | 智能功耗管理 |
| 显示 | MicroLED 光波导 | 高对比度 UI 设计 |

#### 针对性优化

```kotlin
// 1. 内存优化
Runtime.getRuntime().let { runtime ->
    val maxMemory = runtime.maxMemory() / 1024 / 1024
    if (maxMemory < 256) {
        // 低内存模式：降低图片质量
        BitmapFactory.Options().apply {
            inSampleSize = 2  // 降采样
        }
    }
}

// 2. 功耗优化
val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
val isPowerSaveMode = powerManager.isPowerSaveMode

if (isPowerSaveMode) {
    // 省电模式：降低 OCR 频率
    ANALYSIS_INTERVAL = 2000L
}

// 3. 热管理
val thermalThrottling = object : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // 接收温度警告，降低负载
        ANALYSIS_INTERVAL *= 2
    }
}
registerReceiver(thermalThrottling, IntentFilter("android.os.action.DEVICE_IDLE_MODE_CHANGED"))
```

### 1. 降低功耗

```kotlin
// CameraAnalyzer.kt - 增加分析间隔
private val ANALYSIS_INTERVAL = 1000L  // 从 500ms 增加到 1000ms

// 仅在需要时启动相机
fun pauseAnalysis() { /* 停止采集 */ }
fun resumeAnalysis() { /* 恢复采集 */ }
```

### 2. 提高识别准确率

```kotlin
// CardRecognizer.kt - 调整置信度阈值
private const val CONFIDENCE_THRESHOLD = 0.6f  // 降低阈值

// 增加投票机制
fun recognizeWithVoting(frames: List<Bitmap>): List<Card> {
    // 多帧识别取众数
}
```

### 3. 减少内存占用

```kotlin
// 及时回收 Bitmap
bitmap.recycle()

// 使用 Glide 或 Coil 加载图片
implementation("io.coil-kt:coil-compose:2.5.0")
```

---

## 📦 发布准备

### 雷鸟 X3 Pro 兼容性测试清单

- [ ] **基础功能**
  - [ ] 应用正常安装
  - [ ] 应用正常启动
  - [ ] 主界面渲染正常
  - [ ] 导航交互流畅

- [ ] **相机功能**
  - [ ] 相机预览正常显示
  - [ ] 预览分辨率适配眼镜屏幕
  - [ ] 自动对焦工作正常
  - [ ] 长时间运行不发热

- [ ] **OCR 识别**
  - [ ] 卡牌识别准确率 > 90%
  - [ ] 识别延迟 < 500ms
  - [ ] 弱光环境可用
  - [ ] 不同角度可识别

- [ ] **HUD 悬浮窗**
  - [ ] 悬浮窗正常显示
  - [ ] 位置不遮挡关键视野
  - [ ] 透明度适中
  - [ ] 可手动关闭

- [ ] **语音功能**
  - [ ] 语音播报清晰
  - [ ] 音量适中
  - [ ] 支持静音模式

- [ ] **功耗测试**
  - [ ] 连续运行 1 小时电量消耗 < 25%
  - [ ] 待机功耗可接受
  - [ ] 充电时可正常使用

- [ ] **稳定性测试**
  - [ ] 连续运行 2 小时无崩溃
  - [ ] 内存无泄漏
  - [ ] 后台切换正常

---

## 📞 技术支持

### 雷鸟官方资源

- **开发者文档**：https://developer.tbh.com/
- **社区论坛**：https://community.tbh.com/
- **技术支持邮箱**：developer@tbh.com

### 本项目问题反馈

如遇到问题，请提供以下信息：

1. 设备型号和系统版本
   ```bash
   adb shell getprop ro.build.display.id
   ```
2. 应用版本号
   ```bash
   adb shell dumpsys package com.example.guandanassistant | grep versionName
   ```
3. 完整日志
   ```bash
   adb logcat -d > crash_log.txt
   ```
4. 问题复现步骤（越详细越好）

---

## 🎯 最佳实践总结

### 开发阶段
1. 始终使用 Debug 版本进行开发和测试
2. 保持 ADB 日志实时监控
3. 频繁在真机上测试，不要仅依赖模拟器

### 部署阶段
1. 使用自动化脚本一键部署
2. 确保所有必要权限已授予
3. 首次启动后验证所有核心功能

### 生产发布
1. 必须使用 Release 签名版本
2. 完成全部兼容性测试清单
3. 准备回滚方案（保留上一稳定版本 APK）

---

**祝使用愉快！** 🎉

### 1. 配置签名

创建 `keystore.properties`：

```properties
storePassword=your-store-password
keyPassword=your-key-password
storeFile=/path/to/keystore.jks
keyAlias=your-key-alias
```

修改 `app/build.gradle.kts`：

```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_PATH") ?: "keystore.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }
    
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            minifyEnabled(true)
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}
```

### 2. 混淆配置

编辑 `proguard-rules.pro`：

```proguard
# 保留 Room 实体类
-keep class com.example.guandanassistant.database.** { *; }

# 保留 TFLite 模型相关类
-keep class org.tensorflow.** { *; }

# 保留 MLKit 相关类
-keep class com.google.mlkit.** { *; }

# 保留 Compose
-keep class androidx.compose.** { *; }
```

### 3. 最终测试清单

- [ ] 相机预览正常
- [ ] OCR 识别准确
- [ ] 出牌建议正确
- [ ] HUD 悬浮窗显示
- [ ] 语音播报工作
- [ ] 历史记录保存
- [ ] 后台服务持续运行
- [ ] 电量消耗可接受
- [ ] 无崩溃和 ANR

---

## 📞 技术支持

如遇到问题，请提供以下信息：

1. 设备型号和系统版本
2. 应用版本号
3. 完整日志（`adb logcat -d`）
4. 问题复现步骤

---

**祝使用愉快！** 🎉