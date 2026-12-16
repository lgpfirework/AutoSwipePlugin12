package com.autoswipe;

import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 配置界面：应用选择 + 关键词管理 + 参数调节。
 */
public class MainActivity extends AppCompatActivity {

    private ConfigStore configStore;

    // 状态
    private TextView tvServiceStatus;
    private Button btnOpenAccessibility;
    private Button btnIgnoreBattery;
    private TextView tvDebugInfo;

    // 应用选择
    private LinearLayout layoutAppList;
    private EditText etCustomPackage;
    private Button btnAddPackage;
    private LinearLayout layoutCustomPackages;
    private Map<String, CheckBox> appCheckBoxMap = new LinkedHashMap<>();

    // 关键词
    private FlowLayout layoutKeywords;
    private EditText etNewKeyword;
    private Button btnAddKeyword;
    private Button btnResetKeywords;

    // 参数
    private android.widget.SeekBar seekbarCooldown;
    private android.widget.SeekBar seekbarDelay;
    private android.widget.SeekBar seekbarSwipeDuration;
    private TextView tvCooldownValue;
    private TextView tvDelayValue;
    private TextView tvSwipeDurationValue;

    // 预置视频应用列表
    private static final LinkedHashMap<String, String> PRESET_APPS = new LinkedHashMap<>();
    static {
        PRESET_APPS.put("com.redfruit.drama", "红果短剧");
        PRESET_APPS.put("com.phoenix.read", "红果短剧(备选)");
        PRESET_APPS.put("com.ss.android.ugc.aweme", "抖音");
        PRESET_APPS.put("com.smile.gifmaker", "快手");
        PRESET_APPS.put("com.tencent.weishi", "微视");
        PRESET_APPS.put("com.ss.android.ugc.live", "抖音火山版");
        PRESET_APPS.put("com.baidu.haokan", "好看视频");
        PRESET_APPS.put("com.tencent.qqlive", "腾讯视频");
        PRESET_APPS.put("com.youku.phone", "优酷");
        PRESET_APPS.put("com.bilibili.app.in", "哔哩哔哩");
        PRESET_APPS.put("com.ss.android.article.video", "西瓜视频");
        PRESET_APPS.put("com.qiyi.video", "爱奇艺");
        PRESET_APPS.put("com.hunantv.imgo.activity", "芒果TV");
        PRESET_APPS.put("com.tencent.now", "NOW直播");
        PRESET_APPS.put("com.kuaishou.nebula", "快手极速版");
        PRESET_APPS.put("com.ss.android.ugc.aweme.lite", "抖音极速版");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configStore = new ConfigStore(this);
        setContentView(R.layout.activity_main);
        initViews();
        initAppList();
        initKeywords();
        initParams();
        bindEvents();

        // 启动前台保活服务，防止无障碍服务被系统杀死
        KeepAliveService.start(this);

        // Android 13+ 需要申请通知权限才能显示常驻通知
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateServiceStatus();
        tvDebugInfo.setText("最近记录：" + configStore.getDebugInfo());
    }

    // ==================== 初始化 ====================

    private void initViews() {
        tvServiceStatus = findViewById(R.id.tv_service_status);
        btnOpenAccessibility = findViewById(R.id.btn_open_accessibility);
        btnIgnoreBattery = findViewById(R.id.btn_ignore_battery);
        tvDebugInfo = findViewById(R.id.tv_debug_info);

        layoutAppList = findViewById(R.id.layout_app_list);
        etCustomPackage = findViewById(R.id.et_custom_package);
        btnAddPackage = findViewById(R.id.btn_add_package);
        layoutCustomPackages = findViewById(R.id.layout_custom_packages);

        layoutKeywords = findViewById(R.id.layout_keywords);
        etNewKeyword = findViewById(R.id.et_new_keyword);
        btnAddKeyword = findViewById(R.id.btn_add_keyword);
        btnResetKeywords = findViewById(R.id.btn_reset_keywords);

        seekbarCooldown = findViewById(R.id.seekbar_cooldown);
        seekbarDelay = findViewById(R.id.seekbar_delay);
        seekbarSwipeDuration = findViewById(R.id.seekbar_swipe_duration);
        tvCooldownValue = findViewById(R.id.tv_cooldown_value);
        tvDelayValue = findViewById(R.id.tv_delay_value);
        tvSwipeDurationValue = findViewById(R.id.tv_swipe_duration_value);
    }

    // ==================== 应用选择 ====================

    private void initAppList() {
        Set<String> selectedPackages = configStore.getTargetPackages();

        for (Map.Entry<String, String> entry : PRESET_APPS.entrySet()) {
            String pkg = entry.getKey();
            String name = entry.getValue();

            CheckBox cb = new CheckBox(this);
            cb.setText(name);
            cb.setTextSize(14);
            cb.setTextColor(Color.parseColor("#333333"));
            cb.setChecked(selectedPackages.contains(pkg));
            cb.setPadding(0, 4, 0, 4);

            cb.setOnCheckedChangeListener((buttonView, isChecked) -> {
                Set<String> current = configStore.getTargetPackages();
                if (isChecked) {
                    current.add(pkg);
                } else {
                    current.remove(pkg);
                }
                configStore.setTargetPackages(current);
            });

            appCheckBoxMap.put(pkg, cb);
            layoutAppList.addView(cb);
        }

        // 显示已添加的自定义包名
        refreshCustomPackages();
    }

    private void refreshCustomPackages() {
        layoutCustomPackages.removeAllViews();
        Set<String> selectedPackages = configStore.getTargetPackages();

        // 找出不在预置列表中的自定义包名
        for (String pkg : selectedPackages) {
            if (!PRESET_APPS.containsKey(pkg)) {
                addCustomPackageTag(pkg);
            }
        }
    }

    private void addCustomPackageTag(String pkg) {
        // 创建标签样式
        TextView tag = new TextView(this);
        tag.setText(pkg);
        tag.setTextSize(12);
        tag.setTextColor(Color.WHITE);
        tag.setPadding(16, 6, 28, 6);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#2196F3"));
        bg.setCornerRadius(16);
        tag.setBackground(bg);

        // 添加删除按钮（用 × 表示）
        tag.setOnClickListener(v -> {
            Set<String> current = configStore.getTargetPackages();
            current.remove(pkg);
            configStore.setTargetPackages(current);
            refreshCustomPackages();
            Toast.makeText(this, "已移除: " + pkg, Toast.LENGTH_SHORT).show();
        });

        tag.setOnLongClickListener(v -> {
            Toast.makeText(this, "点击删除: " + pkg, Toast.LENGTH_SHORT).show();
            return true;
        });

        layoutCustomPackages.addView(tag);
    }

    // ==================== 关键词管理 ====================

    private void initKeywords() {
        refreshKeywordTags();
    }

    private void refreshKeywordTags() {
        layoutKeywords.removeAllViews();
        Set<String> keywords = configStore.getKeywords();

        for (String keyword : keywords) {
            addKeywordTag(keyword);
        }
    }

    private void addKeywordTag(String keyword) {
        TextView tag = new TextView(this);
        tag.setText(keyword);
        tag.setTextSize(13);
        tag.setTextColor(Color.parseColor("#333333"));
        tag.setPadding(20, 8, 32, 8);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#FFF3E0"));
        bg.setCornerRadius(20);
        bg.setStroke(1, Color.parseColor("#FF9800"));
        tag.setBackground(bg);

        // 点击删除
        tag.setOnClickListener(v -> {
            configStore.removeKeyword(keyword);
            refreshKeywordTags();
            Toast.makeText(this, "已删除关键词: " + keyword, Toast.LENGTH_SHORT).show();
        });

        tag.setOnLongClickListener(v -> {
            Toast.makeText(this, "点击删除: " + keyword, Toast.LENGTH_SHORT).show();
            return true;
        });

        layoutKeywords.addView(tag);
    }

    // ==================== 参数调节 ====================

    private void initParams() {
        // 冷却时间：0~10s，默认3s
        long cooldown = configStore.getCooldownMs();
        seekbarCooldown.setProgress((int) cooldown);
        tvCooldownValue.setText(formatTime(cooldown));
        seekbarCooldown.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                tvCooldownValue.setText(formatTime(progress));
            }

            @Override
            public void onStartTrackingTouch(android.widget.SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(android.widget.SeekBar seekBar) {
                configStore.setCooldownMs(seekBar.getProgress());
            }
        });

        // 触发延迟：0~3s，默认0.8s
        long delay = configStore.getTriggerDelayMs();
        seekbarDelay.setProgress((int) delay);
        tvDelayValue.setText(formatTime(delay));
        seekbarDelay.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                tvDelayValue.setText(formatTime(progress));
            }

            @Override
            public void onStartTrackingTouch(android.widget.SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(android.widget.SeekBar seekBar) {
                configStore.setTriggerDelayMs(seekBar.getProgress());
            }
        });

        // 滑动时长：100~600ms，默认300ms
        long swipeDuration = configStore.getSwipeDuration();
        seekbarSwipeDuration.setProgress((int) swipeDuration);
        tvSwipeDurationValue.setText(swipeDuration + "ms");
        seekbarSwipeDuration.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                tvSwipeDurationValue.setText(progress + "ms");
            }

            @Override
            public void onStartTrackingTouch(android.widget.SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(android.widget.SeekBar seekBar) {
                configStore.setSwipeDuration(seekBar.getProgress());
            }
        });
    }

    private String formatTime(long ms) {
        if (ms >= 1000) {
            return String.format("%.1fs", ms / 1000.0);
        }
        return ms + "ms";
    }

    // ==================== 事件绑定 ====================

    private void bindEvents() {
        // 开启无障碍服务
        btnOpenAccessibility.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivity(intent);
        });

        // 忽略电池优化，防止系统杀后台导致服务失效
        btnIgnoreBattery.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                try {
                    startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                } catch (Exception ignored) {
                }
            }
        });

        // 添加自定义包名
        btnAddPackage.setOnClickListener(v -> {
            String pkg = etCustomPackage.getText().toString().trim();
            if (TextUtils.isEmpty(pkg)) {
                Toast.makeText(this, "请输入App包名", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!pkg.contains(".")) {
                Toast.makeText(this, "包名格式不正确，例如: com.example.app", Toast.LENGTH_SHORT).show();
                return;
            }

            Set<String> current = configStore.getTargetPackages();
            if (current.contains(pkg)) {
                Toast.makeText(this, "该App已存在", Toast.LENGTH_SHORT).show();
                return;
            }

            current.add(pkg);
            configStore.setTargetPackages(current);
            etCustomPackage.setText("");
            refreshCustomPackages();
            Toast.makeText(this, "已添加: " + pkg, Toast.LENGTH_SHORT).show();
        });

        // 添加关键词
        btnAddKeyword.setOnClickListener(v -> {
            String keyword = etNewKeyword.getText().toString().trim();
            if (TextUtils.isEmpty(keyword)) {
                Toast.makeText(this, "请输入提示字样", Toast.LENGTH_SHORT).show();
                return;
            }

            Set<String> keywords = configStore.getKeywords();
            if (keywords.contains(keyword)) {
                Toast.makeText(this, "该关键词已存在", Toast.LENGTH_SHORT).show();
                return;
            }

            configStore.addKeyword(keyword);
            etNewKeyword.setText("");
            refreshKeywordTags();
            Toast.makeText(this, "已添加关键词: " + keyword, Toast.LENGTH_SHORT).show();
        });

        // 恢复默认关键词
        btnResetKeywords.setOnClickListener(v -> {
            configStore.resetKeywords();
            refreshKeywordTags();
            Toast.makeText(this, "已恢复默认关键词", Toast.LENGTH_SHORT).show();
        });
    }

    // ==================== 状态更新 ====================

    private void updateServiceStatus() {
        boolean enabled = isAccessibilityServiceEnabled(this);
        if (enabled) {
            tvServiceStatus.setText("● 服务状态：已开启");
            tvServiceStatus.setTextColor(Color.parseColor("#4CAF50"));
            btnOpenAccessibility.setText("无障碍服务已开启 ✓");
            btnOpenAccessibility.setEnabled(false);
        } else {
            tvServiceStatus.setText("● 服务状态：未开启");
            tvServiceStatus.setTextColor(Color.parseColor("#F44336"));
            btnOpenAccessibility.setText("开启无障碍服务");
            btnOpenAccessibility.setEnabled(true);
        }
    }

    private boolean isAccessibilityServiceEnabled(Context context) {
        AccessibilityManager am = (AccessibilityManager) context.getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (am == null) return false;

        for (AccessibilityServiceInfo info : am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (info.getId() != null && info.getId().contains(context.getPackageName())) {
                return true;
            }
        }

        String prefString = Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (prefString != null) {
            return prefString.contains(context.getPackageName() + "/" + AutoSwipeService.class.getName());
        }
        return false;
    }
}
