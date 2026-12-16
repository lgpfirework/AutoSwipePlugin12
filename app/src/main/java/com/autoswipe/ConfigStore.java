package com.autoswipe;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 配置存储：管理关键词、目标App、滑动参数等。
 */
public class ConfigStore {

    private static final String PREF_NAME = "autoswipe_config";

    private static final String KEY_KEYWORDS = "keywords";
    private static final String KEY_TARGET_PACKAGES = "target_packages";
    private static final String KEY_COOLDOWN_MS = "cooldown_ms";
    private static final String KEY_TRIGGER_DELAY_MS = "trigger_delay_ms";
    private static final String KEY_SWIPE_DURATION = "swipe_duration";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_DEBUG_INFO = "debug_info";

    // 默认关键词（参考 AutoSwipeHelper 的通用/红果短剧模式）
    static final String[] DEFAULT_KEYWORDS = {
            // 红果短剧等短剧类 App
            "上滑继续观看短剧",
            "上滑继续观看",
            "上滑观看下一集",
            "上滑看下一集",
            "上滑看更多",
            "向上滑动继续",
            "滑动继续观看",
            // 通用短视频 App
            "请上滑切换视频",
            "上滑查看更多精彩",
            "上滑浏览更多",
            "上滑切换视频",
            "继续上滑",
            "点击跳过",
            "跳过广告",
            "广告结束"
    };

    // 默认目标App包名
    static final String[] DEFAULT_PACKAGES = {
            "com.redfruit.drama",             // 红果短剧
            "com.phoenix.read",               // 红果短剧(另一包名)
            "com.ss.android.ugc.aweme",       // 抖音
            "com.ss.android.ugc.aweme.lite",  // 抖音极速版
            "com.smile.gifmaker",             // 快手
            "com.kuaishou.nebula",            // 快手极速版
            "com.tencent.weishi",             // 微视
            "com.ss.android.ugc.live",        // 抖音火山版
            "com.ss.android.article.video",   // 西瓜视频
            "com.baidu.haokan",               // 好看视频
            "com.tencent.qqlive",             // 腾讯视频
            "com.qiyi.video",                 // 爱奇艺
            "com.youku.phone",                // 优酷
            "com.hunantv.imgo.activity",      // 芒果TV
            "com.bilibili.app.in"             // B站
    };

    private final SharedPreferences prefs;

    public ConfigStore(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // ===== 开关 =====

    public boolean isEnabled() {
        return prefs.getBoolean(KEY_ENABLED, true);
    }

    public void setEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    // ===== 关键词 =====

    public Set<String> getKeywords() {
        Set<String> stored = prefs.getStringSet(KEY_KEYWORDS, null);
        if (stored != null) return new HashSet<>(stored);
        return new HashSet<>(Arrays.asList(DEFAULT_KEYWORDS));
    }

    public void setKeywords(Set<String> keywords) {
        prefs.edit().putStringSet(KEY_KEYWORDS, keywords).apply();
    }

    public void addKeyword(String keyword) {
        Set<String> keywords = getKeywords();
        keywords.add(keyword);
        setKeywords(keywords);
    }

    public void removeKeyword(String keyword) {
        Set<String> keywords = getKeywords();
        keywords.remove(keyword);
        setKeywords(keywords);
    }

    /**
     * 恢复默认关键词
     */
    public void resetKeywords() {
        prefs.edit().remove(KEY_KEYWORDS).apply();
    }

    // ===== 目标App =====

    public Set<String> getTargetPackages() {
        Set<String> stored = prefs.getStringSet(KEY_TARGET_PACKAGES, null);
        if (stored != null) return new HashSet<>(stored);
        return new HashSet<>(Arrays.asList(DEFAULT_PACKAGES));
    }

    public void setTargetPackages(Set<String> packages) {
        prefs.edit().putStringSet(KEY_TARGET_PACKAGES, packages).apply();
    }

    public void addTargetPackage(String pkg) {
        Set<String> packages = getTargetPackages();
        packages.add(pkg);
        setTargetPackages(packages);
    }

    // ===== 滑动参数 =====

    public long getCooldownMs() {
        return prefs.getLong(KEY_COOLDOWN_MS, 3000L);
    }

    public void setCooldownMs(long ms) {
        prefs.edit().putLong(KEY_COOLDOWN_MS, ms).apply();
    }

    public long getTriggerDelayMs() {
        return prefs.getLong(KEY_TRIGGER_DELAY_MS, 800L);
    }

    public void setTriggerDelayMs(long ms) {
        prefs.edit().putLong(KEY_TRIGGER_DELAY_MS, ms).apply();
    }

    public long getSwipeDuration() {
        return prefs.getLong(KEY_SWIPE_DURATION, 200L);
    }

    public void setSwipeDuration(long ms) {
        prefs.edit().putLong(KEY_SWIPE_DURATION, ms).apply();
    }

    // ===== 调试信息 =====

    public void setDebugInfo(String info) {
        prefs.edit().putString(KEY_DEBUG_INFO, info).apply();
    }

    public String getDebugInfo() {
        return prefs.getString(KEY_DEBUG_INFO, "暂无记录");
    }
}
