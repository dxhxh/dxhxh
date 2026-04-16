# 掼蛋 AI 眼镜助手

**目标：** 在雷鸟 X3 Pro 眼镜上实现实时牌面识别与最佳出牌提示  
**技术栈：** Kotlin + CameraX + MLKit OCR + Room + Jetpack Compose + HUD 浮窗服务

---

## Task 1: 相机预览与帧采集 ✅

> 提供稳定、低延迟的相机流供后续识别使用

**文件：**  
- `app/src/main/java/com/example/guandanassistant/ui/CameraPreview.kt`  
- `app/src/main/java/com/example/guandanassistant/vision/CameraAnalyzer.kt`

- [x] 配置 CameraX，绑定生命周期，输出 YUV_420_888  
- [x] 自定义 ImageAnalysis.Analyzer，每帧回调 5-8 fps  
- [x] 适配眼镜 640×360 分辨率，关闭自动对焦减少抖动  
- [x] 将帧数据旋转至正确方向并裁剪 ROI（手掌区域）

---

## Task 2: 牌面文字识别（OCR） ✅

> 从帧中提取牌面字符（数字、字母、花色）

**文件：**  
- `app/src/main/java/com/example/guandanassistant/vision/CardRecognizer.kt`  
- `app/src/main/java/com/example/guandanassistant/network/OcrApiService.kt`（预留离线模型接口）

- [x] 集成 MLKit Text Recognition v2（离线 Latin）  
- [x] 过滤非牌面字符，正则匹配 [♠♥♣♦]*[A2-9TJQK]  
- [x] 对同一区域多次识别结果做投票去噪  
- [x] 输出结构化 Card(suit, value) 列表

---

## Task 3: 牌型逻辑与最佳出牌策略 ✅

> 根据掼蛋规则计算当前最优手牌组合

**文件：**  
- `app/src/main/java/com/example/guandanassistant/logic/GuandanRule.kt`  
- `app/src/main/java/com/example/guandanassistant/logic/PlayStrategy.kt`  
- `app/src/main/java/com/example/guandanassistant/logic/CardTypeRecognizer.kt`

- [x] 定义牌型枚举：单张、对子、三带、顺子、炸弹等  
- [x] 实现牌力估值函数（含级牌、红桃级牌万能）  
- [x] 根据对手上一轮出牌，枚举可压制方案并排序  
- [x] 返回最佳出牌列表及提示文本（如"出 555+66"）

---

## Task 4: 本地数据持久化 ✅

> 记录已出牌与对局历史，支持赛后复盘

**文件：**  
- `app/src/main/java/com/example/guandanassistant/database/AppDatabase.kt`  
- `app/src/main/java/com/example/guandanassistant/database/CardEntity.kt`  
- `app/src/main/java/com/example/guandanassistant/database/GameRecordDao.kt`  
- `app/src/main/java/com/example/guandanassistant/repository/CardRepository.kt`

- [x] Room 数据库：GameRecord 表（id, timestamp, round, cardsJson）  
- [x] DAO：插入、查询、清空接口  
- [x] Repository 封装，提供 Flow<PagedList> 给 UI  
- [x] 每识别到一次出牌即写入一条记录

---

## Task 5: HUD 浮窗提示 UI ✅

> 在眼镜透显上叠加最佳出牌提示

**文件：**  
- `app/src/main/java/com/example/guandanassistant/service/HUDOverlayService.kt`  
- `app/src/main/java/com/example/guandanassistant/ui/HudOverlay.kt`

- [x] 申请 SYSTEM_ALERT_WINDOW 权限  
- [x] 创建 ComposeView 的悬浮窗，背景透明，仅文字/图标  
- [x] 实时监听策略结果，3 秒内无更新则自动隐藏  
- [x] 支持语音播报（TTS）开关，减少视觉干扰

---

## Task 6: 主 Activity & 权限引导 ✅

> 统一入口与运行时权限申请

**文件：**  
- `app/src/main/java/com/example/guandanassistant/MainActivity.kt`  
- `app/src/main/AndroidManifest.xml`

- [x] 检查并申请 CAMERA、RECORD_AUDIO、SYSTEM_ALERT_WINDOW  
- [x] 一键启动相机 & HUD 服务  
- [x] 提供"历史记录"入口，跳转 HistoryActivity  
- [x] 适配眼镜佩戴检测，息屏时暂停识别节省电量

---

## Task 7: 历史记录页面 ✅

> 赛后查看已出牌明细与统计

**文件：**  
- `app/src/main/java/com/example/guandanassistant/ui/HistoryActivity.kt`  
- `app/src/main/res/layout/activity_history.xml`

- [x] Jetpack Compose 列表展示每轮出牌  
- [x] 支持按时间筛选、导出 CSV  
- [x] 提供"清空记录"按钮并二次确认

---

## 🎉 项目状态：全部完成！

所有核心功能已实现，可以开始构建和测试。