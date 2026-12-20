# Codex 额度 · 安卓桌面小组件

不用打开电脑上的用量页面，在安卓桌面就能看到 Codex 还剩多少额度、什么时候重置，以及上次成功同步的时间。点卡片即可刷新。

**免费使用 · 第三方个人作品 · 需要一台运行同步程序的 Mac**

[下载最新版](https://github.com/ZvMY/codex-quota-widget/releases/latest)　|　[反馈问题](https://github.com/ZvMY/codex-quota-widget/issues)

## 下载与安装

| 设备 | 点击下载 | 用途 |
| --- | --- | --- |
| Mac | [Mac 同步程序（ZIP）](https://github.com/ZvMY/codex-quota-widget/releases/latest/download/Codex-Quota-Mac.zip) | 解压后运行同步程序 |
| Android 11 或更新版本 | [安卓安装包（APK）](https://github.com/ZvMY/codex-quota-widget/releases/latest/download/Codex-Quota-Android.apk) | 安装 App 和桌面小组件 |

两个文件都要用，分别下载到对应设备。如果打开的是版本页面，展开 **Assets**，选择以 `.apk` 和 `Mac.zip` 结尾的文件，跳过 `Source code`。

## 第一次使用

1. **准备 Mac**。确认已安装 Python 3，并在 Mac 上用 ChatGPT 账号登录 Codex。若找不到 Codex 命令，请安装 [Codex CLI](https://developers.openai.com/codex/cli/)，在终端运行 `codex login` 并选择 ChatGPT 登录。
2. **启动同步**。在 Mac 上解压文件，双击「启动额度同步.command」，保持终端窗口开启。看到配对码后，让手机和 Mac 连到同一个可信局域网。
3. **手机配对**。安装 APK，用手机相机扫自己 Mac 上的二维码，再点「确认配对」。没有二维码时，可将 Mac 显示的完整 `CQ1.` 配对码私下复制到 App。
4. **放到桌面**。点「添加到安卓桌面」。也可长按桌面空白处，在小组件中找到「Codex 额度」。点卡片刷新，点齿轮查看设置。

## 为什么显示旧数据？

桌面自动刷新由 Android 调度，通常间隔约 15 分钟或更久。打开 App 后约每 15 秒检查一次。Mac 休眠、关闭同步窗口或手机换网后，手机会保留最后一次读数。恢复连接后点卡片刷新。Mac 的局域网地址发生变化时，请重启同步程序并重新配对。

## 数据范围与隐私

- 只展示本机 Codex 返回的额度周期。普通 ChatGPT 聊天次数、Dot 每日额度和额外购买的积分均不在显示范围内。
- Mac 通过 [Codex App Server](https://developers.openai.com/codex/app-server/) 的 `account/rateLimits/read` 读取数据。手机通过局域网 HTTPS 获取额度比例、周期、重置和同步时间。安卓端无需登录 ChatGPT。
- 配对码和二维码相当于读取权限。请勿公开，也不要把同步端口转发到公网。若配对码泄露，请关闭旧同步窗口，在 Mac 解压目录运行 `python3 quota_bridge.py --rotate`，然后重新配对。
- 反馈时请附上手机型号、Android 版本、macOS 版本和错误提示，遮住配对信息、账号与网络地址。

本项目由个人独立制作，与 OpenAI 无隶属关系。如果对你有帮助，欢迎点 **Star** 收藏。
