# 雷鸟X3掼蛋助手

**目标：** 在雷鸟 X3 Pro AI 眼镜上运行，实时识别牌面并给出最佳出牌提示，同时记录完整牌谱。  
**技术栈：** Android Kotlin + CameraX + MLKit + Room + 本地策略引擎 + HUD 悬浮窗  

---

## Task 1: 视频流捕获与卡片检测模块

> 负责从眼镜摄像头拉流，逐帧检测并裁剪出“手牌区”与“出牌区”图像片段，为后续 OCR 做准备。

**文件：**  
`app/src/main/java/vision/CameraManager.kt`  
`app/src/main/java/vision/CardDetector.kt`

- [ ] 配置 CameraX 绑定生命周期，支持 1280×720 30 fps  
- [ ] 实现 ImageAnalysis 帧回调，转 Bitmap 供检测  
- [ ] 用 MLKit ObjectDetector（自定义 tflite 模型）框选手牌/出牌区域  
- [ ] 输出裁剪后 Bitmap 列表，回调到上层  

---

## Task 2: 本地 OCR 与云端 fallback

> 识别裁剪图中文字/花色，输出标准牌面字符串（如 "红桃A"）。

**文件：**  
`app/src/main/java/vision/OcrEngine.kt`  
`app/src/main/java/network/OcrApiService.kt`（已存在，补全实现）

- [ ] 封装 MLKit TextRecognizer，同步识别  
- [ ] 本地置信度 < 0.8 或失败时，自动转 CSDN OCR API（CPU）  
- [ ] 统一返回 `List<Card>`（Card.suit + Card.rank）  
- [ ] 单帧识别耗时 < 300 ms（目标）  

---

## Task 3: 掼蛋规则与策略引擎

> 根据已见牌面、当前轮次、主牌/副牌规则，计算合法出牌与最优策略。

**文件：**  
`app/src/main/java/logic/GuandanRule.kt`  
`app/src/main/java/logic/PlayStrategy.kt`（已存在，补全）  
`app/src/main/java/logic/CardTypeRecognizer.kt`（已存在，补全）

- [ ] 定义牌型枚举：单张、对子、三带、顺子、炸弹等  
- [ ] 实现 `isLegal(play: List<Card>, last: List<Card>?) : Boolean`  
- [ ] 实现 `bestPlay(hand: List<Card>, last: List<Card>?, seen: List<Card>) : List<Card>`  
- [ ] 支持逢人配、红心级牌逻辑  
- [ ] 纯 Kotlin 实现，零第三方 ML 框架，CPU 推理  

---

## Task 4: 牌谱数据层与历史记录

> 记录每局出牌序列，支持复盘与统计。

**文件：**  
`app/src/main/java/database/AppDatabase.kt`（已存在，补全）  
`app/src/main/java/database/CardEntity.kt`（已存在，补全）  
`app/src/main/java/database/GameRecordDao.kt`  

- [ ] 新增 Entity：Game / Round / PlayRecord  
- [ ] DAO 提供 insertPlay、getGameById、listHistory  
- [ ] 导出 JSON 牌谱文件到 Downloads，兼容网页复盘  
- [ ] 单局上限 1000 条记录，DB 大小 < 5 MB  

---

## Task 5: HUD 悬浮窗提示 & 语音播报

> 在不遮挡视野的角落叠加出牌建议，并用 TTS 朗读。

**文件：**  
`app/src/main/java/service/HUDOverlayService.kt`（已存在，补全）  
`app/src/main/res/layout/hud_overlay.xml`  

- [ ] 申请 SYSTEM_ALERT_WINDOW 权限 & 引导设置  
- [ ] 半透明黑色背景，底部 10% 区域显示建议牌型 + 图标  
- [ ] 支持 2 秒自动淡隐  
- [ ] TTS 朗读“建议出三带一对”  
- [ ] 适配雷鸟 X3 光机分辨率 1920×1080，字体 48 sp  

---

## Task 6: 主界面 & 设置页

> 启动/暂停识别、查看历史、配置云端开关、牌速等级。

**文件：**  
`app/src/main/java/MainActivity.kt`（已存在，补全）  
`app/src/main/res/layout/activity_main.xml`（已存在，补全）  
`app/src/main/java/ui/HistoryActivity.kt`（已存在，补全）  

- [ ] 大按钮“开始识别”/“暂停”  
- [ ] 实时日志 RecyclerView（最后 5 条）  
- [ ] 跳转历史记录页，支持按时间筛选  
- [ ] 设置项：云端 OCR 开关、语音播报开关、策略激进/保守  

---

## Task 7: 打包、权限与性能优化

> 确保 APK 能在雷鸟 X3 上稳定运行，帧率 ≥ 20 fps，内存 < 300 MB。

**文件：**  
`app/build.gradle.kts`（已存在，调优）  
`app/src/main/AndroidManifest.xml`（已存在，补全权限）

- [ ] 合并以上模块，ProGuard 开启混淆，剔除 debug 库  
- [ ] 权限：CAMERA、RECORD_AUDIO、SYSTEM_ALERT_WINDOW、INTERNET（可选）  
- [ ] 帧率监控与自动降采样（640×360）开关  
- [ ] 内存泄漏检测：HUD Service 及时释放 WindowManager  
- [ ] 输出 signed APK，版本号 1.0.0，targetSdk 34