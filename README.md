# 掼蛋 AI 助手 - 雷鸟 X3 Pro 专用版

一款专为雷鸟 X3 Pro AI 眼镜设计的掼蛋游戏辅助应用，通过摄像头实时识别牌面，AI 分析并给出最佳出牌建议。

## 🎯 核心功能

- **实时牌面识别**：通过眼镜摄像头捕捉用户手牌和桌面已出牌
- **AI 出牌建议**：基于掼蛋规则引擎计算最佳出牌策略
- **HUD 悬浮提示**：在眼镜光机上显示半透明提示层，不遮挡视线
- **出牌记录**：自动记录所有已打出的牌，支持历史查询
- **离线运行**：本地识别和计算，无需网络连接

## 📋 技术架构

### 技术栈
- **语言**：Kotlin 1.9.20
- **UI 框架**：Jetpack Compose + Material Design 3
- **相机处理**：CameraX
- **数据库**：Room
- **目标平台**：Android 9+ (API 28+)

### 项目结构
```
app/src/main/java/com/example/guandanassistant/
├── MainActivity.kt              # 主界面
├── GuandanApplication.kt        # Application 入口
├── database/                    # 数据层
│   ├── CardEntity.kt           # 牌面数据实体
│   ├── CardDao.kt              # 数据访问对象
│   └── AppDatabase.kt          # Room 数据库
├── logic/                       # 业务逻辑层
│   ├── Card.kt                 # 扑克牌数据类
│   ├── CardType.kt             # 牌型枚举与判断
│   ├── CardTypeRecognizer.kt   # 牌型识别器
│   └── PlayStrategy.kt         # 出牌策略计算
├── service/                     # 后台服务
│   ├── GameAssistantService.kt # 游戏辅助服务（摄像头）
│   └── HUDOverlayService.kt    # 悬浮窗服务
├── ui/                          # UI 组件
│   ├── CameraPreview.kt        # 相机预览
│   └── HistoryActivity.kt      # 历史记录页面
├── vision/                      # 视觉处理
│   ├── CameraAnalyzer.kt       # 相机帧分析
│   └── CardRecognizer.kt       # 牌面识别器
└── network/                     # 网络服务
    └── OcrApiService.kt        # OCR API 调用
```

## 🔧 构建指南

### 环境要求
- Android Studio Hedgehog (2023.1.1) 或更高版本
- JDK 17
- Android SDK 34
- Gradle 8.2

### 构建步骤

1. **克隆项目**
```bash
git clone <repository-url>
cd GuandanAssistant
```

2. **使用 Android Studio 打开项目**

3. **同步 Gradle 依赖**
   - 打开项目后等待 Gradle 自动同步
   - 或执行：`./gradlew build`

4. **构建 APK**
```bash
./gradlew assembleDebug
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`

5. **安装到设备**
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## 📱 使用说明

### 首次使用

1. **安装 APK**
   - 将 APK 文件传输到雷鸟 X3 Pro 眼镜
   - 在眼镜上安装应用

2. **授予权限**
   - 打开应用后授予相机权限
   - 授予悬浮窗权限（显示在其他应用上层）

3. **启动辅助**
   - 点击「开始游戏辅助」按钮
   - 确保眼镜摄像头对准牌桌

### 游戏过程中

- **实时提示**：HUD 悬浮窗显示当前最佳出牌建议
- **出牌记录**：自动记录所有已打出的牌
- **历史查询**：点击「查看出牌记录」浏览完整历史

### 掼蛋规则支持

- ✅ 单张、对子、三张、三带二
- ✅ 顺子、连对、钢板
- ✅ 炸弹、四王炸
- ✅ 逢人配（百搭牌）
- ✅ 同花顺

## ⚙️ 配置说明

### API 配置

OCR 识别使用 CSDN Models API：
- **接口地址**：`https://models.csdn.net/v1/images/ocr`
- **API Key**：已在代码中配置

### 相机设置

- **分辨率**：1920x1080
- **帧率**：30fps
- **格式**：YUV420 / NV21

### HUD 悬浮窗

- **位置**：屏幕顶部居中
- **透明度**：70% 黑色背景
- **刷新率**：实时更新

## 🛠️ 开发指南

### 添加新牌型

在 `CardType.kt` 中添加新的牌型枚举，然后在 `CardTypeRecognizer.kt` 中实现识别逻辑。

### 优化识别准确率

1. 调整相机曝光参数
2. 优化图像预处理算法
3. 训练专用的扑克牌检测模型

### 自定义 UI 主题

修改 `themes.xml` 和 `colors.xml` 中的颜色配置。

## 📄 许可证

MIT License

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

## 📞 技术支持

如有问题，请通过以下方式联系：
- GitHub Issues
- 邮件：support@example.com

---

**注意**：本应用仅供娱乐和学习使用，请勿用于赌博等非法活动。