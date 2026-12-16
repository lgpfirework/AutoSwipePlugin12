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

    // 默认关键词
    private static final String[] DEFAULT_KEYWORDS = {
            "请上滑切换视频",
            "上滑查看更多精彩",
            "上滑浏览更多",
            "继续上滑",
            "点击跳过",
            "跳过广告"
    };

    // 默认目标App包名
    private static final String[] DEFAULT_PACKAGES = {
            "com.ss.android.ugc.aweme",      // 抖音
            "com.smile.gifmaker",             // 快手
            "com.tencent.weishi",             // 微视
            "com.ss.android.ugc.live",        // 抖音火山版
            "com.baidu.haokan",               // 好看视频
            "com.tencent.qqlive",             // 腾讯视频
            "com.youku.phone",                // 优酷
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
        return prefs.getLong(KEY_SWIPE_DURATION, 300L);
    }

    public void setSwipeDuration(long ms) {
        prefs.edit().putLong(KEY_SWIPE_DURATION, ms).apply();
    }
}
