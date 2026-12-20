# Quota 维护与构建说明

当前版本 1.8.4，versionCode 17。应用包名为 `local.yuqi.quota`。核心逻辑使用原生 Java，最低 API 26，编译及目标 API 35。

## 当前行为

| 区域 | 功能 |
| --- | --- |
| 额度 | 显示 Codex 的 5 小时和 7 天剩余百分比。服务端给出已用比例，应用换算为剩余量。缺失或过期不能当作 0% 或 100%。 |
| 同步 | 登录后按 15 分钟周期申请调度，Android 省电或断网会推迟。30 分钟的组件重绘只读缓存。手动刷新不重排周期，时间精确到分钟。 |
| 外观 | 只保留潮汐青（默认）、暮光玻璃、初版莫兰迪、月白。每个组件实例随主题同步。启动图标固定为绿色双环，不加白边。 |
| 语言 | 默认英文，可在首页切换中文。迷你组件固定使用 5h、7d 和英文星期，其他提示跟随应用语言。 |
| 1×1 | 上行 5h，下行 7d。数字采用中等字重，百分号较小。左 35% 打开应用，右 65% 刷新。 |
| 2×1 | 拉宽迷你组件至可用宽度 110dp 后切换。左 24% 打开应用，右 76% 刷新。时钟配 HH:mm，日历配 MON 至 SUN，按本地时区居中对齐。百分比最靠右。 |
| 点击 | 两种迷你布局的分区覆盖上下两行、进度条和留白，不显示分隔线。未连接或手动记录时，两边都打开应用。 |
| 断网 | 迷你版显示两枚线条笑脸，进度槽留空。2×1 保留时钟、日历和三段短虚线。重绘或同步时判断，联网刷新成功后恢复数值。其他错误保留叹号。 |
| 其他组件 | 小号 2×2、中号 4×2、大号 4×3，右上角只用刷新图标。中号并排、大号上下排列。具体占用格数由桌面决定。 |

## 按任务找代码

Java 文件位于 `app/src/main/java/local/yuqi/quota/`。

- 首页和版本记录由 `Main.java`、`Releases.java` 管理。中英文文案及语言选择见 `Copy.java`、`Words.java`。
- `Widget.java` 负责统一重绘和点击分发，`MiniWidget.java` 决定尺寸和离线状态。布局在 `app/src/main/res/layout/widget*.xml`。数字样式见 `Percent.java`。
- 配色源是 `design/themes.py` 与 `design/Palette.java.in`。修改后执行 `python3 -B design/themes.py`。不要只改生成的 Palette.java。视觉细节见 `design/DESIGN.md`。
- `Sync.java` 管理调度和串行刷新，`Reading.java` 解析额度及重置时间，`Api.java` 请求服务。登录回调见 `Loop.java`，设备码见 `Device.java`，本机凭据见 `Vault.java`。
- 非官方工具。浏览器使用 OAuth 和 PKCE，设备码登录为可选方式。授权可能超出读取额度所需权限，接口可能变化。不要收集或转发完整回调网址、验证码、令牌、私钥或密码。手动记录可免登录使用。

## 本地构建

可使用 Android Studio 打开仓库根目录，配置 Android SDK 35、JDK 17、Gradle 8.9 和 Android Gradle Plugin 8.7.3。仓库未附 Gradle Wrapper。配置好 Gradle 后运行 `gradle :app:assembleDebug` 可生成本地调试包。不同签名无法直接覆盖发布版。

也可以在 Linux 上用 Java 21、Bash、zip 和 Android Build Tools 35.0.0 执行以下脚本。先设置环境变量。

| 变量 | 所需文件或目录 |
| --- | --- |
| PLATFORM | API 35 的 android.jar |
| BT | 含 aapt2、zipalign、core-lambda-stubs.jar、lib/d8.jar 与 lib/apksigner.jar 的构建工具目录 |
| ECJ | Eclipse Compiler 3.38.0 的 JAR |
| JSON_JAR | org.json 20240303 的 JAR，仅模拟测试需要 |
| SIGNKEY | 自己的单密钥签名库路径 |
| SIGNPASS | 通过本地安全方式提供的签名库密码，密钥密码与其相同 |

签名私钥和密码不随源码提供。不要将密钥、凭据文件或带有真实登录信息的日志提交到仓库。脚本需要在仓库上一级目录创建 `scratch` 和 `shared`，并在运行核心检查时使用本机 1455 端口。

```bash
set -euo pipefail
bash test.sh
bash build.sh | tee ../scratch/quota-build.log
out="$(head -1 ../scratch/quota-build.log)"
python3 -B tests/widget_test.py "$out/gen/local/yuqi/quota/R.java"
```

安装包输出到 `../shared/Quota-1.8.4.apk`。脚本测试采用本地模拟数据和模拟 Android 服务。1.8.4 通过 126 项检查和组件模拟测试。实体设备仍需检查覆盖安装、账号登录、后台调度、组件缩放、离线恢复和双语弹窗滚动。

## 维护新版本

- 在 Releases.java 顶部添加中英文说明，同时更新 tests/Checks.java 的版本顺序、app/build.gradle、build.sh、README 及 [更新记录](CHANGELOG.md)。首页版本号和请求标识取自第一条记录。
- 核对包名、递增的版本编号和签名证书。签名验证使用 `apksigner verify --verbose --print-certs`。校验值应针对最终签名后的 APK 生成。
- 确认主界面、所有组件及手动记录功能正常。组件布局和颜色变化应在四款主题与中英文下分别验证。
