# 掼蛋 AI 眼镜助手 - 构建与部署指南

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

```bash
# 启用开发者模式
设置 → 关于设备 → 连续点击「版本号」7 次

# 启用 USB 调试
设置 → 开发者选项 → USB 调试（开启）

# 连接电脑
adb devices  # 应显示设备序列号
```

---

## 🔨 构建方式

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