# 视频自动切换插件 — 技术方案

## 一、需求本质

| 环节 | 说明 |
|------|------|
| 文字捕获 | 实时获取当前屏幕上的文字内容 |
| 关键词匹配 | 识别"请上滑切换视频"等广告结束提示 |
| 手势模拟 | 自动执行上滑操作切换视频 |

## 二、技术路线对比

| 方案 | 是否需要Root | 文字获取方式 | 手势模拟 | 推荐度 |
|------|-------------|-------------|---------|--------|
| **A. AccessibilityService（无障碍服务）** | ❌ 不需要 | 直接读取节点树 | dispatchGesture | ⭐⭐⭐⭐⭐ |
| B. Auto.js / Hamibot | ❌ 不需要 | OCR 或无障碍 | Gesture API | ⭐⭐⭐⭐ |
| C. Xposed / LSPosed 模块 | ✅ 需要Root | Hook TextView | 注入 MotionEvent | ⭐⭐⭐ |
| D. ADB + 脚本 | ⚠️ 需要电脑连接 | uiautomator dump | input swipe | ⭐⭐ |

**推荐方案 A：Android AccessibilityService**
- 无需 Root，普通安装即可
- 系统级权限，可读取所有 App 的界面文字
- 可全局 dispatchGesture 模拟滑动
- 支持前台服务保活

## 三、方案 A 详细设计

### 3.1 架构

```
┌─────────────────────────────────────┐
│         用户配置界面 (Activity)        │
│  - 启用/禁用开关                       │
│  - 关键词管理（增删改）                  │
│  - 滑动参数调节（距离/速度）             │
│  - 目标 App 选择                       │
└──────────────┬──────────────────────┘
               │ SharedPreferences
┌──────────────▼──────────────────────┐
│     AutoSwipeService (Accessibility) │
│  - onAccessibilityEvent() 监听事件    │
│  - 遍历节点树提取文字                  │
│  - 关键词匹配引擎                      │
│  - dispatchGesture() 执行上滑         │
│  - 防抖 + 冷却时间控制                  │
└─────────────────────────────────────┘
```

### 3.2 核心流程

```
屏幕变化事件 (TYPE_WINDOW_CONTENT_CHANGED)
    │
    ▼
遍历当前窗口节点树，提取所有可见文字
    │
    ▼
与关键词列表逐一匹配
    │
    ├── 未匹配 → 等待下次事件
    │
    └── 匹配成功 →
         │
         ▼
    检查冷却时间（避免重复触发）
         │
         ├── 冷却中 → 忽略
         │
         └── 冷却结束 →
              │
              ▼
         执行上滑手势 (dispatchGesture)
              │
              ▼
         记录本次触发时间，进入冷却
```

### 3.3 关键词配置（默认）

| 关键词 | 对应场景 |
|--------|---------|
| 请上滑切换视频 | 通用提示 |
| 上滑查看更多精彩 | 通用提示 |
| 广告 | 广告标识 |
| 点击跳过 | 广告跳过按钮 |
| 跳过 | 广告跳过按钮 |
| 了解详情 | 广告结束提示 |

### 3.4 滑动参数

| 参数 | 默认值 | 说明 |
|------|--------|------|
| 起点Y | 屏幕高度 × 0.75 | 从屏幕下方 3/4 处起 |
| 终点Y | 屏幕高度 × 0.25 | 滑到屏幕上方 1/4 处 |
| 起点X | 屏幕宽度 × 0.5 | 水平居中 |
| 持续时间 | 300ms | 滑动速度，太快可能被忽略 |
| 冷却时间 | 3000ms | 两次滑动最小间隔 |

## 四、防检测策略

1. **随机化滑动参数**：起点X在 ±10% 范围内随机偏移，持续时间在 250~400ms 随机
2. **模拟人类行为**：使用 Path 而非直线，加入微小抖动
3. **延迟触发**：检测到关键词后延迟 500~1500ms 再执行，不做到"秒触"
4. **频率控制**：单位时间内滑动次数上限，避免被判定为机器人

## 五、项目结构

```
AutoSwipePlugin/
├── app/
│   ├── src/main/
│   │   ├── java/com/autoswipe/
│   │   │   ├── AutoSwipeService.java      # 无障碍服务核心
│   │   │   ├── MainActivity.java           # 配置界面
│   │   │   ├── KeywordManager.java         # 关键词管理
│   │   │   ├── SwipeExecutor.java          # 手势执行器
│   │   │   ├── ConfigStore.java            # 配置存储
│   │   │   └── NodeTextExtractor.java      # 节点文字提取
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   └── activity_main.xml
│   │   │   ├── xml/
│   │   │   │   └── accessibility_service_config.xml
│   │   │   └── values/
│   │   │       └── strings.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle
└── build.gradle
```

## 六、权限说明

| 权限 | 用途 |
|------|------|
| AccessibilityService | 读取屏幕文字 + 模拟手势 |
| FOREGROUND_SERVICE | 保活，防止被系统杀掉 |
| RECEIVE_BOOT_COMPLETED | 开机自启（可选） |

## 七、兼容性

- Android 7.0+ (API 24)，dispatchGesture 需要 API 24
- 适配主流视频 App：抖音、快手、视频号、B站等
- 不同 App 的提示文案通过关键词配置覆盖，无需改代码
