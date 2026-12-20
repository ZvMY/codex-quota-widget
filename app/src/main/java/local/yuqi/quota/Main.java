package local.yuqi.quota;

import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.Calendar;

public final class Main extends Activity {
    private int INK,SOFT,TEAL,BG,ON_ACTION;
    static final int WHITE=Color.WHITE;
    private Palette colors;
    private Words lang;
    private ScrollView sc;
    @SuppressWarnings("deprecation")
    void applyColors(){
        colors=Palette.read(this);
        INK=colors.ink;SOFT=colors.muted;TEAL=colors.accent;
        BG=colors.page;
        ON_ACTION=colors.onAction;
        if(colors.lightPage)sc.setBackgroundColor(BG);
        else sc.setBackground(new GlassScene(BG,dp(490)));
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        View decor=getWindow().getDecorView();
        int bits=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        int base=decor.getSystemUiVisibility()&~bits;
        decor.setSystemUiVisibility(colors.lightPage?base|bits:base);
    }
    void themeSelector(){
        LinearLayout head=stack(true);
        flex(head,label("Themes",15,INK,true));
        head.addView(label(colors.name,14,TEAL,true));
        add(body,head,16);
        
        final int columns=4;
        for(int start=0;start<Palette.ALL.length;start+=columns){
            LinearLayout samples=stack(true);
            for(int i=start;i<Math.min(start+columns,Palette.ALL.length);i++){
                final int idx=i;
                Palette item=Palette.ALL[i];
                FrameLayout slot=new FrameLayout(this);
                slot.setMinimumHeight(dp(54));slot.setFocusable(true);slot.setSelected(item==colors);
                slot.setContentDescription(lang.t(item.name)+(item==colors?(lang.zh?"，已选中":", selected"):""));
                ImageView sample=new ImageView(this);sample.setImageResource(item.mark);
                sample.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                pad(sample,5,5);
                if(item==colors){
                    GradientDrawable ring=shape(Color.TRANSPARENT,15);
                    ring.setStroke(dp(2),TEAL);sample.setBackground(ring);
                }
                slot.addView(sample,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));
                slot.setOnClickListener(view->{
                    if(item==colors){Widget.render(this);return;}
                    Palette.choose(this,idx);applyColors();render();Widget.render(this);
                    body.announceForAccessibility((lang.zh?"已切换到":"Switched to ")+lang.t(item.name));
                });
                slot.setOnLongClickListener(view->{
                    Toast.makeText(this,lang.t(item.name),Toast.LENGTH_SHORT).show();return true;
                });
                LinearLayout tile=stack(false);
                tile.addView(slot,new LinearLayout.LayoutParams(-1,dp(54)));
                TextView caption=label(item.name,13,item==colors?TEAL:SOFT,item==colors);
                caption.setGravity(Gravity.CENTER);caption.setMaxLines(1);
                caption.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
                caption.setOnClickListener(view->slot.performClick());
                tile.addView(caption,new LinearLayout.LayoutParams(-1,dp(21)));
                flex(samples,tile);
            }
            add(body,samples,start==0?8:9);
        }
    }
    private Vault v;
    private LinearLayout body;
    private String note="";
    private boolean busy,scheduled,visible;
    private volatile int attempt;
    private volatile Loop listener;
    private Device pending;
    private boolean polling,starting;
    private long nextCheck;
    private final Runnable pollTask=this::checkDevice;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable redraw=()->{if(visible)render();};
    private final SharedPreferences.OnSharedPreferenceChangeListener changes=(p,key)->{
        handler.removeCallbacks(redraw);handler.postDelayed(redraw,120);
    };
    private final Runnable tick=new Runnable(){
        public void run(){if(visible){render();handler.postDelayed(this,60000);}}
    };
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout stack(boolean row){
        LinearLayout l=new LinearLayout(this);l.setOrientation(row?0:1);
        if(row)l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    void pad(View w,int x,int y){w.setPadding(dp(x),dp(y),dp(x),dp(y));}
    GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    void add(LinearLayout parent,View view,int top){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(top);parent.addView(view,p);
    }
    void flex(LinearLayout row,View view){row.addView(view,new LinearLayout.LayoutParams(0,-2,1));}
    TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(lang.t(s));t.setTextSize(size);t.setTextColor(color);
        t.setLineSpacing(dp(1),1.04f);
        if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        return t;
    }
    TextView action(String s,int bg,int fg,Runnable click){
        TextView t=label(s,15,fg,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(50));
        pad(t,10,10);t.setBackground(shape(bg,17));
        t.setForeground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf((TEAL & 0x00ffffff)|0x28000000),null,shape(WHITE,17)));
        t.setFocusable(true);t.setOnClickListener(w->click.run());return t;
    }
    @SuppressWarnings("deprecation")
    @Override public void onCreate(Bundle b){
        super.onCreate(b);v=new Vault(this);lang=Words.read(this);
        sc=new ScrollView(this);applyColors();sc.setFillViewport(true);
        sc.setOnApplyWindowInsetsListener((view,in)->{
            view.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),
                in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());return in.consumeSystemWindowInsets();
        });
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        body=stack(false);body.setPadding(dp(20),dp(22),dp(20),dp(32));sc.addView(body);setContentView(sc);
        if(Build.VERSION.SDK_INT>=29)sc.setForceDarkAllowed(false);
        if(v.connected()){
            scheduled=Sync.schedule(this);
            
        }else if(v.p.contains("pending"))startDevice(true);
    }
    @Override protected void onResume(){
        super.onResume();visible=true;v.p.registerOnSharedPreferenceChangeListener(changes);
        tick.run();Widget.render(this);checkDevice();
        if(v.connected()&&!busy&&!Sync.widgetBusy){
            long now=System.currentTimeMillis();
            Reading last=v.read();
            if((last.needsUpdate()||now-last.at>=Sync.PERIOD)&&now-v.p.getLong("attemptAt",0)>60000)refresh();
        }
    }
    @Override protected void onPause(){
        visible=false;handler.removeCallbacks(tick);handler.removeCallbacks(pollTask);v.p.unregisterOnSharedPreferenceChangeListener(changes);super.onPause();
    }
    @Override protected void onDestroy(){abort();super.onDestroy();}
    private void render(){
        if(isDestroyed()||isFinishing())return;
        body.removeAllViews();
        Reading r=v.read();boolean linked=v.connected(),logging=listener!=null;
        LinearLayout title=stack(true);
        ImageView icon=new ImageView(this);icon.setImageResource(colors.mark);
        title.addView(icon,dp(39),dp(39));
        TextView name=label("Quota",23,INK,false);name.setSingleLine(true);name.setAutoSizeTextTypeUniformWithConfiguration(12,23,1,android.util.TypedValue.COMPLEX_UNIT_SP);name.setPadding(dp(9),0,0,0);flex(title,name);
        TextView tag=label(pending!=null?"Pending":linked?(scheduled?"Sync every 15 min":"Auto-sync off"):r.manual?"Manual":"Not connected",12,TEAL,true);
        tag.setBackground(shape(colors.tint,20));pad(tag,10,6);
        TextView language=action(lang.zh?"English":"中文",colors.tint,TEAL,()->{
            lang=Words.toggle(this);
            note="";
            render();
            Widget.render(this);
            body.announceForAccessibility(lang.zh?"已切换到中文":"Switched to English");
        });
        language.setMinHeight(dp(44));language.setMinWidth(dp(74));
        language.setContentDescription(lang.zh?"Switch to English":"切换为中文");
        TextView themeName=label(colors.name,13,INK,false);pad(themeName,8,0);title.addView(themeName);title.addView(language);add(body,title,0);
        LinearLayout card=stack(false);card.setBackgroundResource(colors.background);pad(card,19,18);add(body,card,17);
        LinearLayout caption=stack(true);
        flex(caption,label("Codex usage",13,colors.detail,false));
        if(r.at>0)caption.addView(label(Reading.date(r.at,"MM/dd HH:mm"),12,colors.detail,false));
        add(card,caption,0);
        for(int i=0;i<2;i++){
            LinearLayout line=stack(true);
            LinearLayout info=stack(false);
            add(info,label(i==0?"5h remaining":"Weekly remaining",15,colors.number,false),0);
            add(info,label(lang.time(r,i),12,colors.detail,false),3);flex(line,info);
            TextView amount=label(r.value(i),r.expired(i)?22:36,colors.number,false);
            amount.setSingleLine(true);amount.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            amount.setText(Percent.format(lang.t(r.value(i))));
            amount.setFontFeatureSettings("tnum");
            amount.setMaxWidth(Math.max(dp(94),(getResources().getDisplayMetrics().widthPixels-dp(84))/2));
            amount.setAutoSizeTextTypeUniformWithConfiguration(15,r.expired(i)?22:36,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            line.addView(amount);
            add(card,line,i==0?14:16);
            FrameLayout track=new FrameLayout(this);track.setBackground(shape(colors.track,10));
            View fill=new View(this);fill.setBackground(shape(colors.barColor(i),10));
            track.addView(fill,0,dp(6));int value=Math.max(0,r.shown(i));
            track.addOnLayoutChangeListener((vv,l,t,rr,b,ol,ot,or,ob)->{
                int w=(rr-l)*value/100;
                if(fill.getLayoutParams().width!=w){fill.getLayoutParams().width=w;fill.requestLayout();}
            });
            add(card,track,9);
        }
        if(r.at==0)add(card,label(linked?"Waiting for first sync":"Connect or enter limits manually",12,colors.detail,false),16);
        String error=v.p.getString("error","");
        if(error.codePoints().anyMatch(ch->ch>=0x4e00&&ch<=0x9fff))error="Please retry.";
        if(linked&&!busy&&error.isEmpty()&&!r.summary().isEmpty())add(body,label(r.summary(),14,SOFT,false),12);
        if(!error.isEmpty())add(body,label(lang.t("Sync failed")+" · "+lang.t(error)+(r.at>0?(lang.zh?" 显示上次成功记录。":" Showing the last available figures."):""),14,colors.lightPage?0xff913927:0xffffccbc,false),14);
        if(!note.isEmpty())add(body,label(note,14,TEAL,false),12);
        if(pending!=null){
            add(body,label("One-time code · Only enter at auth.openai.com",13,SOFT,false),14);
            TextView code=label(pending.code,28,TEAL,true);
            code.setGravity(Gravity.CENTER);code.setLetterSpacing(0.06f);
            code.setBackground(shape(colors.wash,16));pad(code,6,10);add(body,code,8);
            add(body,label("Sign in by "+Reading.date(pending.until,"HH:mm")+", then return to Quota. It will check automatically. Do not share this code or take a screenshot.",14,SOFT,false),8);
            add(body,action("Verify with OpenAI  ↗",colors.action,ON_ACTION,()->browser(Device.SITE)),12);
            add(body,action("Cancel sign-in",colors.wash,INK,this::cancelDevice),8);
        }else if(busy){
            add(body,label(starting?"Requesting a code…":logging?"Sign in using your browser, then return here.":linked?"Connected. Checking limits…":"Working…",15,INK,true),20);
            if(logging)add(body,action("Cancel sign-in",colors.wash,INK,()->{abort();render();}),12);
        }else{
            add(body,action(linked?"Refresh":"Connect ChatGPT",colors.action,ON_ACTION,()->{
                if(linked)refresh();else explain();
            }),20);
        }
        if(!linked&&!busy)add(body,action("Device code login",colors.tint,TEAL,this::explainDevice),10);
        LinearLayout row=stack(true);
        flex(row,action("Usage page",BG,TEAL,()->browser(Api.DASH)));
        View divider=new View(this);divider.setBackgroundColor(colors.tint);row.addView(divider,dp(2),dp(18));
        flex(row,action("Add widget",BG,TEAL,this::pin));add(body,row,10);
        if(!linked&&!busy)add(body,action(r.manual?"Edit manual limits":"Enter manually without signing in",BG,TEAL,this::manual),5);
        if(pending==null)themeSelector();
        LinearLayout panel=stack(false);panel.setBackground(shape(colors.wash,20));pad(panel,17,16);
        LinearLayout help=stack(true);
        flex(help,label(linked?"Sync & privacy":"Before you sign in",14,INK,true));
        help.addView(tag);add(panel,help,0);
        add(panel,label(linked?
             "Sync runs every 15 minutes. Battery settings and network conditions can delay it. Tokens are encrypted on this device.":
             "Quota is a third-party app. Tokens are encrypted on this device and may allow more than reading usage. Manual mode stores only your entries and does not sync.",13,SOFT,false),6);
        add(body,panel,14);
        TextView version=label("Quota  "+Releases.CURRENT,12,SOFT,false);
        version.setContentDescription("Quota "+Releases.CURRENT+", "+lang.t("Release notes"));
        version.setGravity(Gravity.CENTER_VERTICAL);
        version.setMinHeight(dp(48));
        version.setFocusable(true);
        version.setOnClickListener(view->showReleases());
        body.addView(version,new LinearLayout.LayoutParams(-2,-2));
        if(!busy&&(linked||r.manual))add(body,action(linked?"Disconnect and clear data":"Clear manual entries",BG,colors.lightPage?0xff913927:0xffffccbc,this::remove),0);
    }
    private void showReleases(){
        android.text.SpannableStringBuilder text=new android.text.SpannableStringBuilder();
        for(Releases release:Releases.ALL){
            if(text.length()>0)text.append("\n\n");
            int start=text.length();
            text.append(release.version);
            if(release==Releases.ALL[0])text.append("  ·  ").append(lang.t("Current version"));
            text.setSpan(new android.text.style.TypefaceSpan("sans-serif-medium"),
                    start,text.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.append("\n").append(release.note(lang.zh));
        }
        new AlertDialog.Builder(this,dialogTheme()).setTitle(lang.t("Release notes"))
                .setMessage(text).setPositiveButton(lang.t("Close"),null).show();
    }
    private int dialogTheme(){
        return colors.lightPage?android.R.style.Theme_Material_Light_Dialog_Alert:android.R.style.Theme_Material_Dialog_Alert;
    }
    void pin(){
        String[] options=lang.zh?new String[]{"迷你  1×1  ·  拉宽至 2×1 看重置时间","小号  2×2  ·  紧凑双行","中号  4×2  ·  左右并排","大号  4×3  ·  大字与重置时间"}:new String[]{"Mini  1×1  ·  Widen to 2×1 for resets","Small  2×2  ·  Compact","Medium  4×2  ·  Side by side","Large  4×3  ·  Large numbers"};
        new AlertDialog.Builder(this,dialogTheme())
            .setTitle(lang.t("Choose a widget"))
            .setItems(options,(dialog,index)->{
                AppWidgetManager manager=AppWidgetManager.getInstance(this);
                ComponentName component=new ComponentName(this,index==0?MiniWidget.class:Widget.providers[index-1]);
                try{
                    if(manager.isRequestPinAppWidgetSupported()&&manager.requestPinAppWidget(component,null,null))return;
                }catch(RuntimeException ignored){}
                Toast.makeText(this,(lang.zh?"长按桌面空白处 → 小组件 → Quota":"Hold the home screen → Widgets → Quota · "+options[index].split(" ")[0]),Toast.LENGTH_LONG).show();
            }).setNegativeButton(lang.t("Cancel"),null).show();
    }
    boolean browser(String url){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));return true;}
        catch(ActivityNotFoundException e){Toast.makeText(this,lang.t("Install a browser first"),Toast.LENGTH_LONG).show();return false;}
    }
    void explain(){
        new AlertDialog.Builder(this,dialogTheme()).setTitle(lang.t("Connect Codex usage"))
            .setMessage(lang.t("Quota is independent and uses the public Codex OAuth client. The browser may show Codex CLI. Verify that the login domain is auth.openai.com.\n\nAccess and refresh tokens may grant more than read-only access. Quota uses them only to sync usage every 15 minutes. Connecting replaces manual entries."))
            .setNegativeButton(lang.t("Cancel"),null).setPositiveButton(lang.t("Open browser"),(d,i)->login()).show();
    }
    void explainDevice(){
        new AlertDialog.Builder(this,dialogTheme()).setTitle(lang.t("Device code login"))
            .setMessage(lang.t("Only enter a code you requested on this phone, and only at auth.openai.com. You may need to enable device code login in ChatGPT security settings.\n\nQuota is a third-party app. Tokens may allow more than reading usage and are encrypted on this device. Connecting replaces manual entries."))
            .setNegativeButton(lang.t("Cancel"),null).setPositiveButton(lang.t("Get code"),(d,i)->startDevice(false)).show();
    }
    void startDevice(boolean restore){
        final int token=++attempt;busy=true;starting=true;note="";render();
        Sync.queue.execute(()->{
            try{
                Device d=restore?v.getDevice():Api.startDevice();
                if(!restore)v.saveDevice(d);
                runOnUiThread(()->{
                    if(token!=attempt)return;
                    starting=false;
                    if(d.expired(System.currentTimeMillis())){endDevice("Code expired. Request a new one.");return;}
                    pending=d;nextCheck=SystemClock.elapsedRealtime()+d.delay;
                    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
                    render();checkDevice();
                });
            }catch(Exception e){
                runOnUiThread(()->{
                    if(token!=attempt)return;
                    starting=false;endDevice(restore?"The previous code is unavailable. Request a new one.":
                        "Code request failed · "+loginError(e));
                });
            }
        });
    }
    String loginError(Exception e){
        if(e instanceof Api.HttpError)return "OpenAI returned HTTP "+((Api.HttpError)e).status+". Check account settings or try browser sign-in.";
        if(e instanceof org.json.JSONException)return "Unexpected authorization response.";
        return Api.message(e);
    }
    void checkDevice(){
        handler.removeCallbacks(pollTask);
        if(!visible||polling||pending==null)return;
        final Device d=pending;final int token=attempt;
        if(d.expired(System.currentTimeMillis())){endDevice("Code expired. Request a new one.");return;}
        long wait=nextCheck-SystemClock.elapsedRealtime();
        if(wait>0){handler.postDelayed(pollTask,Math.min(wait,Math.max(1L,d.until-System.currentTimeMillis())));return;}
        polling=true;
        Sync.queue.execute(()->{
            try{
                org.json.JSONObject result=Api.pollDevice(d);
                runOnUiThread(()->{
                    if(attempt!=token)return;
                    polling=false;
                    if(result==null){
                        note="Waiting for OpenAI. Allow a few seconds after approving.";
                        nextCheck=SystemClock.elapsedRealtime()+d.delay;
                        render();checkDevice();return;
                    }
                    hideDevice();note="Approved. Connecting…";render();
                    Sync.queue.execute(()->{
                        try{
                            Api.completeDevice(v,result);
                            Sync.schedule(this);Sync.update(this);finishWork(v.p.contains("error")?"":"Connected and synced.");
                        }catch(Exception e){
                            v.discardDevice();finishWork("Device sign-in failed · "+loginError(e));
                        }
                    });
                });
            }catch(Exception e){
                runOnUiThread(()->{
                    if(attempt!=token)return;
                    polling=false;
                    if(e instanceof java.io.IOException&&!(e instanceof Api.HttpError)){
                        note="Connection interrupted. Retrying automatically.";
                        nextCheck=SystemClock.elapsedRealtime()+Math.max(12000L,d.delay);render();checkDevice();
                    }else endDevice("Could not verify sign-in · "+loginError(e));
                });
            }
        });
    }
    void hideDevice(){
        handler.removeCallbacks(pollTask);pending=null;polling=false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    void endDevice(String message){
        attempt++;hideDevice();v.discardDevice();finishWork(message);
    }
    void cancelDevice(){endDevice("Device sign-in canceled.");}
    void abort(){
        attempt++;handler.removeCallbacks(pollTask);Loop l=listener;listener=null;if(l!=null)l.close();busy=false;
    }
    void finishWork(String message){
        runOnUiThread(()->{
            if(isDestroyed())return;
            busy=false;listener=null;note=message;scheduled=v.connected()&&Sync.schedule(this);render();
        });
    }
    void login(){
        final int token=++attempt;busy=true;note="";render();
        new Thread(()->{
            try(Loop l=new Loop(lang.zh)){
                String url=l.url();
                if(attempt!=token)return;
                listener=l;
                runOnUiThread(()->{
                    if(attempt!=token)return;
                    if(!browser(url))abort();
                    render();
                });
                String code=l.waitCode();l.close();
                runOnUiThread(()->{
                    if(attempt!=token)return;
                    listener=null;render();
                    Sync.queue.execute(()->{
                        try{
                            Api.connect(v,code,l.verifier);
                            Sync.schedule(this);Sync.update(this);finishWork(v.p.contains("error")?"":"Connected and synced.");
                        }catch(Exception e){finishWork("Could not connect · "+Api.message(e));}
                    });
                });
            }catch(Exception e){
                runOnUiThread(()->{
                    if(attempt!=token)return;
                    finishWork(e instanceof java.net.BindException?"Local port in use. Try device code login.":
                        e instanceof java.net.SocketTimeoutException?"Browser sign-in timed out. Try device code login below.":"Browser sign-in incomplete. Retry or use manual entry.");
                });
            }
        },"local-login").start();
    }
    void refresh(){
        busy=true;note="";render();
        Sync.queue.execute(()->{Sync.update(this);finishWork(v.p.contains("error")?"":"Synced");});
    }
    void remove(){
        new AlertDialog.Builder(this,dialogTheme()).setTitle(lang.t("Clear local data?"))
            .setMessage(lang.t(v.connected()?"This stops sync, removes local tokens and usage, and asks OpenAI to revoke access. Your browser stays signed in.":"This removes your manual entries from Quota and its widgets."))
            .setNegativeButton(lang.t("Cancel"),null).setPositiveButton(lang.t("Clear"),(d,i)->{
                busy=true;note="";render();
                Sync.queue.execute(()->{
                    Sync.cancel(this);boolean ok=Api.remove(v);Widget.render(this);
                    finishWork(ok?"Local data cleared.":"Local data cleared. Remote revocation was not confirmed. Check ChatGPT security settings.");
                });
            }).show();
    }
    void manual(){
        Reading r=v.read();LinearLayout panel=stack(false);pad(panel,22,8);
        EditText[] fields=new EditText[2];
        add(panel,label("Enter remaining percentages from the usage page. Leave unavailable limits blank.",14,SOFT,false),4);
        for(int k=0;k<2;k++){
            final int i=k;EditText f=new EditText(this);fields[i]=f;f.setTextColor(INK);f.setHintTextColor(SOFT);f.setHint("0 – 100");
            f.setInputType(InputType.TYPE_CLASS_NUMBER);f.setSingleLine();
            if(r.shown(i)>=0)f.setText(""+r.shown(i));else r.reset[i]=0;
            add(panel,label(i==0?"5h remaining (%)":"Weekly remaining (%)",15,INK,true),14);
            add(panel,f,0);
            TextView time=action(r.reset[i]>0?lang.time(r,i):"Set reset time (optional)",BG,TEAL,()->{});
            time.setOnClickListener(btn->{
                Calendar cal=Calendar.getInstance();
                if(r.reset[i]>0)cal.setTimeInMillis(r.reset[i]);
                DatePickerDialog picker=new DatePickerDialog(this,(view,y,m,day)->{
                    cal.set(y,m,day);
                    new TimePickerDialog(this,(clock,h,min)->{
                        cal.set(Calendar.HOUR_OF_DAY,h);cal.set(Calendar.MINUTE,min);cal.set(Calendar.SECOND,0);
                        if(cal.getTimeInMillis()<=System.currentTimeMillis()){time.setText(lang.t("Choose a future time"));r.reset[i]=0;return;}
                        r.reset[i]=cal.getTimeInMillis();time.setText(lang.time(r,i));
                    },cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),true).show();
                },cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH));
                picker.getDatePicker().setMinDate(System.currentTimeMillis());picker.show();
            });
            time.setOnLongClickListener(btn->{r.reset[i]=0;time.setText(lang.t("Set reset time (optional)"));return true;});
            add(panel,time,2);
        }
        ScrollView wrap=new ScrollView(this);wrap.addView(panel);
        AlertDialog dlg=new AlertDialog.Builder(this,dialogTheme()).setTitle(lang.t("Manual entry")).setView(wrap)
            .setPositiveButton(lang.t("Save"),null).setNegativeButton(lang.t("Cancel"),null).create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn->{
            for(int i=0;i<2;i++){
                String s=fields[i].getText().toString().trim();
                if(s.isEmpty()){r.left[i]=-1;r.reset[i]=0;continue;}
                if(!s.matches("[0-9]{1,3}")||Integer.parseInt(s)>100){fields[i].setError(lang.t("Enter 0 to 100"));return;}
                r.left[i]=Integer.parseInt(s);
            }
            if(r.left[0]<0&&r.left[1]<0){fields[0].setError(lang.t("Fill in at least one limit"));return;}
            r.at=System.currentTimeMillis();r.manual=true;v.set(r);note="";Widget.render(this);dlg.dismiss();render();
        });
    }
}
