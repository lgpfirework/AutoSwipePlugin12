# 自动构建 APK 操作指南

## 方案：使用 GitHub Actions 自动构建（无需本地安装任何开发环境）

### 步骤 1：创建 GitHub 账号（如已有可跳过）

访问 https://github.com 注册账号

### 步骤 2：创建新仓库

1. 访问 https://github.com/new
2. 仓库名称填写：`AutoSwipePlugin`
3. 选择 **Public**（公开）
4. 点击 **Create repository**

### 步骤 3：上传项目文件

方式 A：网页上传（推荐新手）
1. 在仓库页面点击 **uploading an existing file**
2. 将 `AutoSwipePlugin` 文件夹内的所有文件拖拽上传
3. 点击 **Commit changes**

方式 B：使用 Git 命令行（如已安装 Git）
```bash
cd AutoSwipePlugin
git init
git add .
git commit -m "Initial commit"
git branch -M main
git remote add origin https://github.com/你的用户名/AutoSwipePlugin.git
git push -u origin main
```

### 步骤 4：等待自动构建

1. 上传完成后，GitHub 会自动开始构建
2. 点击仓库顶部的 **Actions** 标签页
3. 可以看到正在运行的构建任务
4. 等待约 3-5 分钟，构建完成

### 步骤 5：下载 APK

1. 构建成功后，点击该次构建记录
2. 在页面底部的 **Artifacts** 区域
3. 点击 **AutoSwipe-APK** 下载 APK 文件
4. 将 APK 传输到手机安装即可

### 步骤 6：安装 APK

1. 将下载的 `app-debug.apk` 传输到手机
2. 在手机上打开文件管理器，找到 APK 文件
3. 点击安装（可能需要开启"允许安装未知来源应用"）
4. 安装完成后打开应用
5. 按界面提示开启无障碍服务
6. 选择视频 App、设置匹配字样
7. 打开视频 App，插件自动工作

---

## 后续更新

如果需要修改配置或代码：
1. 在 GitHub 仓库页面修改文件
2. 保存后会自动触发新的构建
3. 等待完成后下载新的 APK

---

## 注意事项

- APK 保留期限为 30 天，过期后需要重新构建
- 如需长期保存，建议下载后备份
- 构建失败时可在 Actions 页面查看日志排查问题
