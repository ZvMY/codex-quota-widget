package local.yuqi.quota;

class Copy {
    final boolean zh;
    Copy(boolean zh){this.zh=zh;}
    String status(Reading r){
        if(r.at==0)return t("Not connected");
        return (r.manual?t("Manual")+" · ":"")+Reading.date(r.at,"MM/dd HH:mm");
    }
    String time(Reading r,int i){
        if(!zh)return r.time(i);
        if(r.expired(i))return "上次 "+r.left[i]+"% · 已到期";
        if(r.reset[i]==0)return r.left[i]<0?"暂无数据":"重置时间未知";
        return Reading.date(r.reset[i],"MM/dd HH:mm")+" 重置";
    }
    String t(String s){
        if(!zh||s==null||s.isEmpty())return s;
        switch(s){
        case "Dusk":return "暮光玻璃";
        case "Lagoon":return "潮汐青";
        case "Morandi":return "莫兰迪";
        case "Pearl":return "月白";
        case "Themes":return "主题颜色";
        case "Pending":return "等待确认";
        case "Sync every 15 min":return "每 15 分钟同步";
        case "Auto-sync off":return "自动同步未启用";
        case "Manual":return "手动";
        case "Not connected":return "未连接";
        case "Codex usage":case "Codex remaining":return "Codex 剩余额度";
        case "5h remaining":return "5 小时剩余";
        case "Weekly remaining":return "每周剩余";
        case "5h":return "5 小时";
        case "Weekly":return "每周";
        case "Left":case "Remaining":return "剩余";
        case "Stale":return "待刷新";
        case "Sync failed":return "同步失败";
        case "Network unavailable":return "网络不可用";
        case "Open Quota":return "打开 Quota";
        case "Refresh usage":return "刷新额度";
        case "Refreshing":return "正在刷新";
        case "Waiting for first sync":return "等待首次同步";
        case "Connect or enter limits manually":return "连接账号或手动记录后显示";
        case "Connected. Tap Refresh to get your usage.":return "已连接，点击刷新获取额度。";
        case "A reset time has passed. Refresh for the latest figures.":return "已过重置时间，请刷新查看当前额度。";
        case "Only the weekly limit was available.":return "本次只获取到每周额度。";
        case "Only the 5h limit was available.":return "本次只获取到 5 小时额度。";
        case "Refresh":return "立即刷新";
        case "Connect ChatGPT":return "连接 ChatGPT";
        case "Device code login":return "设备码登录";
        case "Usage page":return "官方额度页";
        case "Add widget":return "添加桌面组件";
        case "Edit manual limits":return "编辑手动记录";
        case "Enter manually without signing in":return "免登录 · 手动记录";
        case "Sync & privacy":return "同步与隐私";
        case "Before you sign in":return "登录前须知";
        case "Disconnect and clear data":return "断开连接并清除数据";
        case "Clear manual entries":return "清除手动记录";
        case "Release notes":return "更新记录";
        case "Current version":return "当前版本";
        case "Close":return "关闭";
        case "Cancel":return "取消";
        case "Clear":return "清除";
        case "Save":return "保存";
        case "Manual entry":return "手动记录";
        case "5h remaining (%)":return "5 小时剩余 (%)";
        case "Weekly remaining (%)":return "每周剩余 (%)";
        case "Set reset time (optional)":return "设置重置时间（可选）";
        case "Enter remaining percentages from the usage page. Leave unavailable limits blank.":return "填写官方页面的剩余额度百分比，没有的项目留空。";
        case "One-time code · Only enter at auth.openai.com":return "一次性设备码 · 仅在 auth.openai.com 输入";
        case "Verify with OpenAI  ↗":return "打开 OpenAI 验证页  ↗";
        case "Cancel sign-in":return "取消登录";
        case "Requesting a code…":return "正在申请设备码…";
        case "Sign in using your browser, then return here.":return "请在浏览器中完成登录，再返回这里。";
        case "Connected. Checking limits…":return "已连接，正在读取额度…";
        case "Working…":return "正在处理…";
        case "Choose a widget":return "选择组件大小";
        case "Connect Codex usage":return "连接 Codex 额度";
        case "Open browser":return "打开浏览器";
        case "Get code":return "获取设备码";
        case "Clear local data?":return "清除本机数据？";
        case "Synced":return "同步成功";
        case "Connected and synced.":return "已连接并同步额度。";
        case "Code expired. Request a new one.":return "设备码已过期，请重新获取。";
        case "The previous code is unavailable. Request a new one.":return "原设备码不可用，请重新获取。";
        case "Waiting for OpenAI. Allow a few seconds after approving.":return "等待 OpenAI 确认，授权后请稍等几秒。";
        case "Approved. Connecting…":return "授权成功，正在连接…";
        case "Connection interrupted. Retrying automatically.":return "连接中断，正在自动重试。";
        case "Device sign-in canceled.":return "已取消设备码登录。";
        case "Local port in use. Try device code login.":return "本机端口被占用，请使用设备码登录。";
        case "Browser sign-in timed out. Try device code login below.":return "浏览器授权超时，请改用设备码登录。";
        case "Browser sign-in incomplete. Retry or use manual entry.":return "未完成浏览器登录，请重试或手动记录。";
        case "Local data cleared.":return "已清除本机数据。";
        case "Local data cleared. Remote revocation was not confirmed. Check ChatGPT security settings.":return "本机数据已清除，远程撤销未确认。请检查 ChatGPT 安全设置。";
        case "Request timed out. Check your connection and retry.":return "请求超时，请检查网络后重试。";
        case "Cannot reach the server. Check your network and DNS.":return "无法连接服务器，请检查网络和 DNS。";
        case "Secure connection failed. Check your clock and network.":return "安全连接失败，请检查手机时间和网络。";
        case "Network error. Check your connection and retry.":return "网络连接失败，请检查网络后重试。";
        case "Device key unavailable. Disconnect and sign in again.":return "本机密钥不可用，请断开后重新登录。";
        case "Please retry.":return "请重试。";
        case "Could not read limits. Your plan or the service may have changed.":return "读取额度失败，请检查套餐或服务状态。";
        case "Choose a future time":return "请选择未来时间";
        case "Enter 0 to 100":return "请输入 0 到 100";
        case "Fill in at least one limit":return "请至少填写一项";
        case "Install a browser first":return "请先安装浏览器";
        }
        if(s.startsWith("Sync runs every"))return "系统每 15 分钟安排同步。省电或断网可能延迟。登录令牌在本机加密保存。";
        if(s.startsWith("Quota is a third-party app."))return "这是第三方应用。授权令牌可能拥有超出查询额度的权限，令牌在本机加密保存。手动模式只保存你填写的数据，不会联网同步。";
        if(s.startsWith("Quota is independent"))return "本应用使用 Codex 的公开 OAuth 客户端，授权页面可能显示 Codex CLI。请核实登录域名为 auth.openai.com。\n\n访问和刷新令牌可能有超出只读额度的权限。Quota 仅用它们每 15 分钟同步一次额度，连接后将替换手动记录。";
        if(s.startsWith("Only enter a code"))return "仅在 auth.openai.com 输入由本机刚申请的设备码。可能需要在 ChatGPT 的安全设置中启用设备代码登录。\n\nQuota 是第三方应用。令牌可能有超出读取额度的权限，在本机加密保存。连接后将替换手动记录。";
        if(s.startsWith("This stops sync"))return "停止同步并清除本机令牌和额度记录，同时尝试撤销授权。浏览器不会退出。";
        if(s.startsWith("This removes your manual"))return "将移除应用和小组件中的手动记录。";
        if(s.startsWith("Sign in by ")&&s.length()>=16)return "请在 "+s.substring(11,16)+" 前授权，再切回 Quota 自动检查。请勿分享或截图设备码。";
        if(s.startsWith("HTTP 403"))return "HTTP 403 · 访问被拒绝，请核对账号和网络。";
        if(s.startsWith("HTTP 429"))return "HTTP 429 · 请求过于频繁，请稍后再试。";
        if(s.startsWith("HTTP 401")||s.startsWith("HTTP 400"))return s.substring(0,8)+" · 授权失效，请断开后重新登录。";
        if(s.startsWith("HTTP "))return s.substring(0,Math.min(8,s.length()))+" · 请稍后重试。";
        if(s.startsWith("No "))return "服务未返回可识别的额度，请查看官方额度页。";
        String[] prefixes={"Code request failed · ","Device sign-in failed · ","Could not verify sign-in · ","Could not connect · "};
        String[] cn={"申请设备码失败 · ","设备码登录失败 · ","无法确认授权 · ","连接失败 · "};
        for(int i=0;i<prefixes.length;i++)if(s.startsWith(prefixes[i]))return cn[i]+t(s.substring(prefixes[i].length()));
        if(s.startsWith("OpenAI returned HTTP"))return "OpenAI 返回 "+s.substring(16).split("[.]")[0]+"，请检查账号设置。";
        if(s.startsWith("Unexpected authorization"))return "授权服务返回了无法识别的结果。";
        return s;
    }
}
