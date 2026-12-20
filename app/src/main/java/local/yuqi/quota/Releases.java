package local.yuqi.quota;

// Newest first. The first entry supplies the version shown in the app.
final class Releases {
    final String version;
    private final String zh,en;

    private Releases(String version,String zh,String en){
        this.version=version;
        this.zh=zh;
        this.en=en;
    }

    String note(boolean chinese){return chinese?zh:en;}

    static final Releases[] ALL={
        new Releases("1.8.4",
            "轻点首页底部的版本号，即可离线查看每个版本的更新说明。",
            "Tap the version at the bottom of the home screen to read release notes offline."),
        new Releases("1.8.3",
            "2×1 左侧打开应用，右侧刷新。断网时迷你组件显示笑脸，2×1 用短虚线代替重置时间。",
            "Tap the left of the 2×1 widget to open Quota and the rest to refresh. Offline, Mini shows smiles and the wide layout shows short dashes for resets."),
        new Releases("1.8.2",
            "点 1×1 的 5h 或 7d 打开应用，点中间或右侧刷新额度。",
            "On the 1×1 widget, tap 5h or 7d to open Quota. Tap the middle or right to refresh."),
        new Releases("1.8.1",
            "2×1 的每周重置日改用大写英文星期缩写，与上方时间居中对齐。",
            "The weekly reset on the 2×1 widget now shows a weekday such as WED, centered below the time."),
        new Releases("1.8.0",
            "把迷你组件拉宽至 2×1 就能看到重置时间和日期。恢复初版莫兰迪配色。",
            "Widen Mini to 2×1 to see reset times and dates. Restored the original Morandi colors."),
        new Releases("1.7.1",
            "调整迷你组件数字的字重，缩小百分号。恢复绿色双环桌面图标。",
            "Adjusted the weight of Mini’s digits, reduced the percent sign and restored the green double-ring app icon."),
        new Releases("1.7.0",
            "主题精简为四款，默认使用潮汐青。首页和小组件采用新的渐变与半透明背景。",
            "Simplified the theme selection to four options with Lagoon as the default. Added gradients and translucent widget backgrounds."),
        new Releases("1.6.0",
            "新增 1×1 迷你组件，两行分别显示 5 小时和每周剩余额度。",
            "Added a 1×1 Mini widget with separate rows for the 5-hour and weekly limits."),
        new Releases("1.5.0",
            "新增中英文切换。修复主题同步和组件刷新问题，刷新结束后显示结果。",
            "Added Chinese and English switching, fixed theme syncing and improved widget refresh feedback."),
        new Releases("1.4.0",
            "应用和组件改用英文。新增极简白、纯黑、莫兰迪和随额度变色的动态主题。",
            "Switched the interface to English and added Minimal, OLED, Morandi and Adaptive themes. Adaptive colors reflect remaining usage."),
        new Releases("1.3.0",
            "新增小号和大号组件。点组件上的圆箭头即可刷新所有尺寸。",
            "Added small and large widgets. Tap the circular arrow to refresh all widget sizes."),
        new Releases("1.2.0",
            "新增抹茶、摩卡、朱砂红、曜金、极光和霓虹，主题扩展至十二款。",
            "Expanded the theme selection to twelve with Matcha, Mocha, Vermilion, Gold, Aurora and Neon."),
        new Releases("1.1.0",
            "首次提供六款主题，应用和已添加的桌面组件可一起换色。",
            "Introduced six themes shared by the app and existing home screen widgets."),
        new Releases("1.0.3",
            "新增设备码登录。浏览器授权回跳不顺利时，可改用设备码。",
            "Added device code sign-in for cases where the browser cannot return to Quota."),
        new Releases("1.0.2",
            "授权页增加返回 Quota 的入口。同步失败或缺少额度数据时显示原因。",
            "Added a return link after browser sign-in and clearer messages for sync failures and missing limits."),
        new Releases("1.0.1",
            "应用由「余刻」更名为 Quota，授权返回页也使用新名称。",
            "Renamed the app from Yuqi (余刻) to Quota and updated the browser return page."),
        new Releases("1.0",
            "首版「余刻」支持查看 Codex 额度、手动记录和桌面组件。连接后每 15 分钟安排一次同步。",
            "Yuqi (余刻) introduced Codex usage tracking, manual entries and a home screen widget. Connected accounts schedule sync every 15 minutes.")
    };
    static final String CURRENT=ALL[0].version;
}
