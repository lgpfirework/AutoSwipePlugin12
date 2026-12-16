package com.autoswipe;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Point;
import android.os.Build;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * 核心无障碍服务：监听屏幕文字变化，匹配关键词后自动执行上滑手势。
 */
public class AutoSwipeService extends AccessibilityService {

    private static final String TAG = "AutoSwipe";

    // 滑动参数默认值
    private static final float DEFAULT_START_Y_RATIO = 0.75f;
    private static final float DEFAULT_END_Y_RATIO = 0.25f;
    private static final float DEFAULT_CENTER_X_RATIO = 0.5f;
    private static final long DEFAULT_SWIPE_DURATION = 300L;
    private static final long DEFAULT_COOLDOWN_MS = 3000L;
    private static final long DEFAULT_TRIGGER_DELAY_MS = 800L;

    // 防检测：随机偏移范围
    private static final float RANDOM_X_OFFSET = 0.08f;
    private static final long RANDOM_DURATION_RANGE = 100L;
    private static final long RANDOM_DELAY_RANGE = 700L;

    private ConfigStore configStore;
    private Set<String> keywords = new HashSet<>();
    private Set<String> targetPackages = new HashSet<>();
    private long lastSwipeTime = 0;
    private long cooldownMs = DEFAULT_COOLDOWN_MS;
    private long triggerDelayMs = DEFAULT_TRIGGER_DELAY_MS;
    private long swipeDuration = DEFAULT_SWIPE_DURATION;
    private final Random random = new Random();
    private Point screenSize = new Point();
    private android.os.Handler handler = new android.os.Handler();
    private boolean swipeScheduled = false;
    private long lastConfigLoad = 0;

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        Log.i(TAG, "AutoSwipeService connected");

        configStore = new ConfigStore(this);
        loadConfig();

        // 获取屏幕尺寸
        DisplayMetrics dm = getResources().getDisplayMetrics();
        screenSize.set(dm.widthPixels, dm.heightPixels);
    }

    private void loadConfig() {
        keywords = configStore.getKeywords();
        targetPackages = configStore.getTargetPackages();
        cooldownMs = configStore.getCooldownMs();
        triggerDelayMs = configStore.getTriggerDelayMs();
        swipeDuration = configStore.getSwipeDuration();

        // 如果关键词为空，使用默认值
        if (keywords.isEmpty()) {
            keywords.add("请上滑切换视频");
            keywords.add("上滑查看更多精彩");
            keywords.add("上滑浏览更多");
            keywords.add("继续上滑");
            keywords.add("点击跳过");
            keywords.add("跳过广告");
        }

        // 如果目标App为空，默认全部生效
        if (targetPackages.isEmpty()) {
            targetPackages.add("com.ss.android.ugc.aweme");      // 抖音
            targetPackages.add("com.smile.gifmaker");             // 快手
            targetPackages.add("com.tencent.weishi");             // 微视
            targetPackages.add("com.ss.android.ugc.live");        // 抖音火山版
            targetPackages.add("com.baidu.haokan");               // 好看视频
            targetPackages.add("com.tencent.qqlive");             // 腾讯视频
            targetPackages.add("com.youku.phone");                // 优酷
            targetPackages.add("com.bilibili.app.in");            // B站
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        int eventType = event.getEventType();

        // 只处理窗口内容变化和窗口状态变化
        if (eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                && eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }

        // 定期重新加载配置，让界面上的修改无需重启服务即可生效
        long now = System.currentTimeMillis();
        if (now - lastConfigLoad > 1000) {
            lastConfigLoad = now;
            loadConfig();
        }

        // 检查是否在目标App中
        CharSequence pkg = event.getPackageName();
        if (pkg == null) return;
        String packageName = pkg.toString();

        if (!targetPackages.isEmpty() && !targetPackages.contains(packageName)) {
            return;
        }

        // 提取当前屏幕文字
        AccessibilityNodeInfo rootNode = getRootInActiveWindow();
        if (rootNode == null) return;

        try {
            List<String> texts = new ArrayList<>();
            extractTexts(rootNode, texts);

            // 关键词匹配
            if (matchesKeyword(texts)) {
                Log.i(TAG, "关键词匹配成功，准备执行上滑");
                scheduleSwipe();
            }
        } finally {
            rootNode.recycle();
        }
    }

    /**
     * 递归遍历节点树，提取所有可见文字。
     */
    private void extractTexts(AccessibilityNodeInfo node, List<String> texts) {
        if (node == null) return;

        // 提取当前节点文字
        CharSequence text = node.getText();
        if (text != null && text.length() > 0 && text.length() < 100) {
            texts.add(text.toString().trim());
        }

        // 提取 contentDescription（部分App用这个）
        CharSequence desc = node.getContentDescription();
        if (desc != null && desc.length() > 0 && desc.length() < 100) {
            texts.add(desc.toString().trim());
        }

        // 递归子节点
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                extractTexts(child, texts);
                child.recycle();
            }
        }
    }

    /**
     * 检查提取的文字中是否包含任意关键词。
     * 支持精确匹配和模糊匹配（文字包含关键词即命中）。
     */
    private boolean matchesKeyword(List<String> screenTexts) {
        for (String screenText : screenTexts) {
            for (String keyword : keywords) {
                if (screenText.contains(keyword)) {
                    Log.d(TAG, "匹配到关键词: [" + keyword + "] 在文字: [" + screenText + "]");
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 延迟执行上滑，模拟人类反应时间，同时做防检测随机化。
     */
    private void scheduleSwipe() {
        long now = System.currentTimeMillis();

        // 冷却检查
        if (now - lastSwipeTime < cooldownMs) {
            Log.d(TAG, "冷却中，跳过本次触发");
            return;
        }

        // 已经有一次待执行的滑动，避免重复触发
        if (swipeScheduled) {
            return;
        }
        swipeScheduled = true;

        // 随机延迟，模拟人类反应
        long delay = triggerDelayMs + (long) (random.nextFloat() * RANDOM_DELAY_RANGE);
        handler.postDelayed(this::performSwipeUp, delay);
    }

    /**
     * 执行上滑手势，带防检测随机化。
     */
    private void performSwipeUp() {
        swipeScheduled = false;

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            Log.w(TAG, "API < 24，不支持 dispatchGesture");
            return;
        }

        // 再次检查冷却（延迟期间可能已有其他滑动执行）
        if (System.currentTimeMillis() - lastSwipeTime < cooldownMs) {
            return;
        }

        // 随机化起点X坐标
        float centerX = screenSize.x * DEFAULT_CENTER_X_RATIO;
        float xOffset = (random.nextFloat() - 0.5f) * 2 * screenSize.x * RANDOM_X_OFFSET;
        float startX = centerX + xOffset;

        float startY = screenSize.y * DEFAULT_START_Y_RATIO;
        float endY = screenSize.y * DEFAULT_END_Y_RATIO;

        // 随机化滑动时长
        long duration = swipeDuration + (long) ((random.nextFloat() - 0.5f) * 2 * RANDOM_DURATION_RANGE);
        duration = Math.max(200, Math.min(500, duration));

        // 构建手势路径（带微小曲线，模拟人类手指）
        Path path = new Path();
        path.moveTo(startX, startY);

        // 添加中间控制点，制造微小弧线
        float midX = startX + (random.nextFloat() - 0.5f) * 20;
        float midY = (startY + endY) / 2;
        path.quadTo(midX, midY, startX + (random.nextFloat() - 0.5f) * 10, endY);

        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, duration);

        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(stroke)
                .build();

        // 手势发出即开始计时冷却，避免手势回调前再次触发
        lastSwipeTime = System.currentTimeMillis();

        dispatchGesture(gesture, new GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription gestureDescription) {
                super.onCompleted(gestureDescription);
                lastSwipeTime = System.currentTimeMillis();
                Log.i(TAG, "上滑手势执行完成");
            }

            @Override
            public void onCancelled(GestureDescription gestureDescription) {
                super.onCancelled(gestureDescription);
                Log.w(TAG, "上滑手势被取消");
            }
        }, null);
    }

    @Override
    public void onInterrupt() {
        Log.w(TAG, "AutoSwipeService interrupted");
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        Log.i(TAG, "AutoSwipeService destroyed");
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // 屏幕旋转时重新获取尺寸
        DisplayMetrics dm = getResources().getDisplayMetrics();
        screenSize.set(dm.widthPixels, dm.heightPixels);
    }
}
