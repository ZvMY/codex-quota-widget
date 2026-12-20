# Codex 额度 · 安卓桌面小组件

在安卓桌面查看 **Codex 剩余额度、重置时间和上次同步时间**。点卡片手动刷新，点齿轮打开设置。

免费使用 · 需要 Mac 配合 · 个人独立作品，与 OpenAI 无隶属关系

## 下载 v1.0.0

两个文件分别装在两台设备上，手机和 Mac 需要连到同一个可信局域网。

| 设备 | 下载安装包 | 下载后 |
| --- | --- | --- |
| Android 11 及以上 | [安卓 APK](https://github.com/ZvMY/codex-quota-widget/raw/refs/heads/main/downloads/v1.0.0/Codex-Quota-Android.apk) | 在手机上安装，打开「Codex 额度」 |
| Mac | [Mac 同步程序 ZIP](https://github.com/ZvMY/codex-quota-widget/raw/refs/heads/main/downloads/v1.0.0/Codex-Quota-Mac.zip) | 解压，双击「启动额度同步.command」 |

[最新发布与版本说明](https://github.com/ZvMY/codex-quota-widget/releases/latest) · [下载目录](./downloads/) · [反馈问题](https://github.com/ZvMY/codex-quota-widget/issues)

## 第一次使用

1. **准备 Mac**。需要 Python 3 和已使用 ChatGPT 账号登录的 Codex。若找不到 Codex 命令，请安装 [Codex CLI](https://developers.openai.com/codex/cli/)，在终端运行 `codex login` 并选择 ChatGPT 登录。
2. **配对手机**。保持 Mac 同步程序的终端窗口开启，用手机相机扫自己 Mac 显示的二维码，点「确认配对」。没有二维码时，可以将终端中以 `CQ1.` 开头的完整配对码私下复制到 App。
3. **放到桌面**。在 App 内点「添加到安卓桌面」，也可以长按桌面空白处，在小组件里找到「Codex 额度」。

## 常见问题

**为什么显示旧数据？** Mac 休眠、关闭同步窗口或手机切换到移动网络后，手机只保留最后一次读数。重新连上后点卡片刷新。Mac 的局域网地址改变时，请重新启动同步程序并配对。

**多久更新？** 桌面自动刷新受 Android 调度影响，通常间隔 15 分钟或更久。打开 App 后约每 15 秒检查一次。

**能看到普通 ChatGPT 对话次数吗？** 只能看本机 Codex 返回的额度周期。普通聊天次数、Dot 每日额度和额外购买的积分都不在显示范围内。

## 配对与隐私

Mac 通过 [Codex App Server](https://developers.openai.com/codex/app-server/) 读取额度。手机通过局域网 HTTPS 获取额度比例、周期、重置时间和同步时间，安卓端无需登录 ChatGPT。

请勿公开配对码和二维码，也不要将同步端口转发到公网。如果配对码泄露，请关闭旧同步窗口，在 Mac 解压目录中运行 `python3 quota_bridge.py --rotate`，然后重新配对。

反馈问题时请说明手机版本、机型、macOS 版本和错误提示，遮住账号、网络地址和配对信息。

<details>
<summary>v1.0.0 文件校验值（SHA-256）</summary>

```text
90f039cda4daefbced3cc934aef445e4567c303485849d65a5a4b2c6183a0f34  Codex-Quota-Android.apk
1f06d4bb6ecf94bc3f56df4bf059f0b6a3a175c7a967ed7174a6edbb0c33b5eb  Codex-Quota-Mac.zip
```
</details>

如果这个小组件帮到了你，欢迎点 **Star** 收藏。
