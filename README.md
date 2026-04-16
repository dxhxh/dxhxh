# 掼蛋 AI 眼镜助手

一款专为雷鸟 X3 Pro AI 眼镜设计的掼蛋游戏辅助应用，通过摄像头实时识别牌面并提供最佳出牌策略建议。

## 🎯 核心功能

- **实时牌面识别**：通过眼镜摄像头捕捉手牌和桌面出牌
- **智能出牌建议**：基于掼蛋规则引擎计算最优出牌策略
- **HUD 悬浮窗提示**：在眼镜透显上叠加半透明提示信息
- **语音播报**：支持 TTS 语音提示，减少视觉干扰
- **历史记录**：完整记录对局过程，支持赛后复盘
- **离线运行**：本地 MLKit OCR + 云端 API fallback，确保低延迟

## 🏗️ 技术架构

```
┌─────────────────────────────────────────────────────────────┐
│                      UI Layer (Jetpack Compose)              │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │ MainActivity│  │HistoryActivity│  │ HUDOverlayService  │  │
│  └─────────────┘  └─────────────┘  └─────────────────────┘  │
├─────────────────────────────────────────────────────────────┤
│                    Service Layer                             │
│  ┌──────────────────────────┐  ┌──────────────────────────┐ │
│  │ GameAssistantService     │  │ HUDOverlayService        │ │
│  │ - CameraX 采集           │  │ - 悬浮窗显示             │ │
│  │ - 帧处理 & OCR           │  │ - TTS 语音播报           │ │
│  │ - 策略计算               │  │ - 实时更新               │ │
│  └──────────────────────────┘  └──────────────────────────┘ │
├─────────────────────────────────────────────────────────────┤
│                    Vision Layer                              │
│  ┌──────────────────────────┐  ┌──────────────────────────┐ │
│  │ CameraAnalyzer           │  │ CardRecognizer           │ │
│  │ - 帧分析                 │  │ - TFLite 模型推理        │ │
│  │ - ROI 裁剪               │  │ - 牌面分类               │ │
│  └──────────────────────────┘  └──────────────────────────┘ │
├─────────────────────────────────────────────────────────────┤
│                    Logic Layer                               │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │ Card        │  │ CardType    │  │ PlayStrategy        │  │
│  │ GuandanRule │  │CardTypeRecog│  │ - 最佳出牌计算      │  │
│  └─────────────┘  └─────────────┘  └─────────────────────┘  │
├─────────────────────────────────────────────────────────────┤
│                    Data Layer (Room)                         │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │ CardEntity  │  │ GameEntity  │  │ PlayRecordEntity    │  │
│  │ CardDao     │  │GameRecordDao│  │ CardRepository      │  │
│  └─────────────┘  └─────────────┘  └─────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

## 📁 项目结构

```
app/src/main/java/com/example/guandanassistant/
├── MainActivity.kt              # 主界面：服务控制、权限管理
├── GuandanApplication.kt        # Application 初始化
├── database/
│   ├── AppDatabase.kt           # Room 数据库
│   ├── CardDao.kt               # 牌数据访问接口
│   ├── CardEntity.kt            # 牌实体类
│   └── GameRecordDao.kt         # 游戏记录 DAO
├── logic/
│   ├── Card.kt                  # 扑克牌数据类
│   ├── CardType.kt              # 牌型枚举
│   ├── CardTypeRecognizer.kt    # 牌型识别器
│   ├── GuandanRule.kt           # 掼蛋规则引擎
│   └── PlayStrategy.kt          # 出牌策略计算器
├── network/
│   └── OcrApiService.kt         # OCR 识别服务（本地 + 云端）
├── repository/
│   └── CardRepository.kt        # 数据仓库
├── service/
│   ├── GameAssistantService.kt  # 后台游戏辅助服务
│   └── HUDOverlayService.kt     # HUD 悬浮窗服务
├── ui/
│   ├── CameraPreview.kt         # 相机预览组件
│   └── HistoryActivity.kt       # 历史记录页面
└── vision/
    ├── CameraAnalyzer.kt        # 摄像头帧分析器
    └── CardRecognizer.kt        # 扑克牌识别器（TFLite）
```

## 🔧 技术栈

| 模块 | 技术 |
|------|------|
| UI 框架 | Jetpack Compose + Material 3 |
| 相机 | CameraX (ImageAnalysis) |
| OCR | MLKit Text Recognition + CSDN OCR API |
| 数据库 | Room Persistence Library |
| 异步 | Kotlin Coroutines + Flow |
| 机器学习 | TensorFlow Lite |
| 语音 | Android TTS |
| 悬浮窗 | SYSTEM_ALERT_WINDOW |

## 🚀 快速开始

### 1. 环境要求

- Android Studio Hedgehog (2023.1.1) 或更高版本
- JDK 17
- Android SDK 28+ (推荐 34)
- 雷鸟 X3 Pro 眼镜设备

### 2. 构建项目

```bash
# 克隆项目
git clone <repository-url>
cd GuandanAssistant

# 使用 Gradle 构建
./gradlew assembleDebug
```

### 3. 安装到眼镜

```bash
# 通过 ADB 安装
adb install app/build/outputs/apk/debug/app-debug.apk

# 或直接拖拽 APK 到眼镜进行安装
```

### 4. 使用说明

1. **首次启动**：授予相机权限和悬浮窗权限
2. **开始游戏**：点击「开始游戏辅助」按钮
3. **佩戴眼镜**：确保摄像头对准牌桌
4. **查看提示**：HUD 悬浮窗将实时显示最佳出牌建议
5. **语音播报**：可选开启 TTS 语音提示
6. **历史记录**：赛后点击「查看出牌记录」复盘

## 🎮 掼蛋规则支持

### 支持的牌型

- ✅ 单张、对子、三张
- ✅ 三带一、三带二
- ✅ 顺子（5 张以上连续）
- ✅ 连对（3 对以上连续）
- ✅ 木板（两连三）
- ✅ 钢板（三连三）
- ✅ 炸弹（四张）
- ✅ 王炸（双王）
- ✅ 四带二、四带两对

### 特殊规则

- **级牌（逢人配）**：红心级牌可当作任意牌使用
- **进贡规则**：支持双下进贡、还贡逻辑
- **升级规则**：头游升 2 级，双下升 3 级

## ⚙️ 配置说明

### OCR API 配置

在 `app/build.gradle.kts` 中配置：

```kotlin
buildConfigField("String", "OCR_API_KEY", "\"your-api-key\"")
buildConfigField("String", "OCR_API_URL", "\"https://models.csdn.net/v1/images/ocr\"")
```

### 相机参数

- 分辨率：640×360（适配眼镜）
- 帧率：5-8 FPS（限流省电）
- 格式：YUV_420_888 / RGBA_8888
- 自动对焦：关闭（减少抖动）

## 📊 性能优化

1. **帧率控制**：500ms 间隔分析，避免过度消耗 CPU
2. **ROI 裁剪**：仅识别手掌/桌面区域，减少处理量
3. **结果投票**：多次识别取众数，提高准确率
4. **离线优先**：MLKit 本地识别，失败时 fallback 到云端
5. **后台服务**：Foreground Service 保证持续运行

## 🔒 权限说明

| 权限 | 用途 |
|------|------|
| CAMERA | 摄像头采集牌面图像 |
| SYSTEM_ALERT_WINDOW | HUD 悬浮窗显示 |
| FOREGROUND_SERVICE | 后台持续运行 |
| INTERNET | 云端 OCR 备用接口 |

## 📝 TODO

- [ ] 添加手势控制（挥手切换模式）
- [ ] 支持多人牌局识别（4 家位置检测）
- [ ] 增加记牌器功能（剩余牌概率统计）
- [ ] 优化 TFLite 模型精度（自定义训练）
- [ ] 添加蓝牙连接手机同步数据
- [ ] 支持其他扑克游戏（斗地主、跑得快等）

## 📄 许可证

MIT License

## 👥 贡献

欢迎提交 Issue 和 Pull Request！

---

**注意**：本应用仅供学习和个人娱乐使用，请勿用于赌博或其他非法活动。