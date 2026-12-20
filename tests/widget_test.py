"""JVM simulation; run after build.sh with ECJ, JSON_JAR, and generated R.java path."""
import os,sys,tempfile,subprocess,shutil
from pathlib import Path
from xml.etree import ElementTree as ET
root=Path(__file__).resolve().parents[1]
app=root/'app/src/main'
temp=Path(tempfile.mkdtemp(dir=root.parent/'scratch'))
classes=temp/'classes'
def add(name,source):
    package,cl=name.rsplit('.',1)
    path=temp/(name.replace('.','/')+'.java')
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text('package '+package+';\nimport android.content.*; import android.app.*; import android.os.*; import java.util.*;\npublic class '+cl+' '+source)
mini=ET.parse(app/'res/layout/widget_mini.xml')
a='{http://schemas.android.com/apk/res/android}'
ids={e.get(a+'id','').split('/')[-1] for e in mini.iter()}
assert {'root','aname','bname','a','b','abar','bbar','backdrop','body'}<=ids and 'refresh' not in ids
targets=mini.getroot()[-1]
assert targets.tag=="LinearLayout" and targets.get(a+'orientation')=='horizontal'
assert targets.get(a+'layoutDirection')=='ltr'
assert targets.get(a+'layout_width')==targets.get(a+'layout_height')=='match_parent'
assert [v.get(a+'id') for v in targets]==['@+id/mini_open','@+id/mini_refresh']
assert [v.get(a+'layout_weight') for v in targets]==['35','65']
assert all(v.get(a+'layout_width')=='0dp' and v.get(a+'layout_height')=='match_parent' for v in targets)
for view in mini.iter("TextView"):
    label=view.get(a+'id').endswith("name")
    assert view.get(a+'autoSizeMaxTextSize')==('15sp' if label else '19sp')
    assert view.get(a+'textStyle')=='normal'
    assert view.get(a+'fontFamily')=='sans-serif'
    if not label:
        assert view.get(a+'layout_marginStart')=='2dp'
        assert view.get(a+'letterSpacing')=='-0.021'
info=ET.parse(app/'res/xml/widget_mini.xml').getroot()
assert info.get(a+'targetCellWidth')==info.get(a+'targetCellHeight')=='1'
assert info.get(a+'resizeMode')=='horizontal'
wide=ET.parse(app/'res/layout/widget_mini_wide.xml')
wideTargets=wide.getroot()[-1]
assert [v.get(a+'id') for v in wideTargets]==['@+id/mini_open','@+id/mini_refresh']
assert [v.get(a+'layout_weight') for v in wideTargets]==['24','76']
assert all(v.get(a+'layout_width')=='0dp' and v.get(a+'layout_height')=='match_parent' for v in wideTargets)
assert not any(v.get(a+'background') for v in wideTargets.iter())
for suffix in ('','_1','_2','_3'):
    dash=ET.parse(app/f'res/drawable/dashes{suffix}.xml').getroot()
    assert dash[0].get(a+'pathData').count('M')==3
for i,key in enumerate('ab'):
    for tree in (mini,wide):
        items={v.get(a+'id').split('/')[-1]:v for v in tree.getroot()[1][2*i]}
        assert items[key+'face'].get(a+'visibility')=='gone'
        assert items[key+'face'].get(a+'layout_weight')==items[key].get(a+'layout_weight')
        if tree==wide:
            assert items[key+'dash'].get(a+'visibility')=='gone'
            assert items[key+'dash'].get(a+'layout_weight')==items[key+'time'].get(a+'layout_weight')
    row=[v for v in wide.getroot()[1][2*i] if v.get(a+'visibility')!='gone']
    assert [v.get(a+'id').split('/')[-1] for v in row]==[key+'name',key+'icon',key+'time',key]
    assert row[2].get(a+'gravity')=='center'
    assert row[2].get(a+'maxLines')=='1'
    assert row[2].get(a+'autoSizeMaxTextSize')=='12sp'
    assert row[-1].get(a+'autoSizeMaxTextSize')=='21sp' and row[-1].get(a+'gravity').endswith('|end')
for first,second in zip(wide.getroot()[1][0],wide.getroot()[1][2]):
    for prop in ('layout_width','layout_weight','layout_marginStart','layout_marginEnd'):
        assert first.get(a+prop)==second.get(a+prop)
for n in ('widget','widget_small','widget_large'):
    tree=ET.parse(app/f'res/layout/{n}.xml')
    ids={e.get('{http://schemas.android.com/apk/res/android}id','').split('/')[-1]:e for e in tree.iter()}
    assert all(x in ids for x in ('status','body','refresh','backdrop','aname','bname','a','b','abar','bbar'))
    assert all(ids[x].tag=='ImageView' for x in ('backdrop','refresh','abar','bbar'))
    assert ('last' in ids)==(n=='widget_large')
    assert ('atime' in ids)==(n!='widget_small')
    assert not any(e in ids['body'].iter() for e in (ids['refresh'],ids['status']))
add('android.net.ConnectivityManager','{public static boolean offline; public Object getActiveNetwork(){return offline?null:this;}}')
add('android.content.Context','''{
public Map<String,SharedPreferences> store=new HashMap<>();
public SharedPreferences getSharedPreferences(String k,int n){return store.computeIfAbsent(k,x->new SharedPreferences());}
public <T> T getSystemService(Class<T> t){if(t==android.net.ConnectivityManager.class)return t.cast(new android.net.ConnectivityManager());return t.cast(new android.app.job.JobScheduler());}
public String getPackageName(){return "local.yuqi.quota";}
public Context getApplicationContext(){return this;}
}''')
add('android.content.SharedPreferences','''{
Map<String,Object> m=new HashMap<>();
public boolean contains(String k){return m.containsKey(k);}
public SharedPreferences edit(){return this;}
public boolean getBoolean(String k,boolean d){return (Boolean)m.getOrDefault(k,d);}
public int getInt(String k,int d){return (Integer)m.getOrDefault(k,d);}
public SharedPreferences remove(String k){m.remove(k);return this;}
public SharedPreferences putBoolean(String k,boolean v){m.put(k,v);return this;}
public SharedPreferences putInt(String k,int v){m.put(k,v);return this;}
public SharedPreferences putString(String k,String v){m.put(k,v);return this;}
public SharedPreferences putLong(String k,long v){m.put(k,v);return this;}
public void apply(){} public boolean commit(){return true;}
}''')
add('android.content.ComponentName','{public Class<?> type;public ComponentName(Context c,Class<?> t){type=t;}}')
add('android.content.Intent','''{
public static int FLAG_ACTIVITY_NEW_TASK=1,FLAG_ACTIVITY_CLEAR_TOP=2,FLAG_RECEIVER_FOREGROUND=4;
public static String ACTION_MY_PACKAGE_REPLACED="upgrade";
public String action;
public Class<?> target;public Intent(Context c,Class<?> t){target=t;} public Intent setAction(String s){action=s;return this;}
public String getAction(){return action;}
public Intent addFlags(int f){return this;}public Intent setFlags(int f){return this;}public Intent putExtra(String k,int v){return this;}
}''')
add('android.app.PendingIntent','''{
public Intent intent;public int id;
public static int FLAG_IMMUTABLE=1,FLAG_UPDATE_CURRENT=2;
public static PendingIntent getActivity(Context c,int i,Intent t,int f){PendingIntent p=new PendingIntent();p.intent=t;p.id=i;return p;}
public static PendingIntent getBroadcast(Context c,int i,Intent t,int f){PendingIntent p=new PendingIntent();p.intent=t;p.id=i;return p;}
}''')
add('android.util.SizeF','{float w;public SizeF(float x,float y){w=x;}public float getWidth(){return w;}}')
add('android.os.Build','{public static class VERSION{public static int SDK_INT=35;}}')
add('android.os.Bundle','''{
 int min,max;
 ArrayList<android.util.SizeF> sizes=new ArrayList<>();
 public Bundle(int lo,int hi,int... widths){min=lo;max=hi;for(int w:widths)sizes.add(new android.util.SizeF(w,64));}
 public int getInt(String key,int def){return key.equals("min")?min:max;}
 public ArrayList<android.util.SizeF> getParcelableArrayList(String key,Class<?>... c){return sizes;}
}''')
add('android.os.PersistableBundle','{public void putLong(String s,long l){}public long getLong(String s,long l){return l;}}')
add('android.os.Looper','{public static Looper getMainLooper(){return new Looper();}}')
add('android.os.Handler','{public Handler(Looper l){} public void post(Runnable r){r.run();} public void postDelayed(Runnable r,long d){}public void removeCallbacks(Runnable r){}}')
add('android.view.View','{public static int VISIBLE=0,GONE=8;}')
add('android.graphics.Bitmap','{public int color; public enum Config{ARGB_8888}public static Bitmap createBitmap(int w,int h,Config c){return new Bitmap();}}')
add('android.graphics.Color','{public static double luminance(int c){return ((c>>8)&255)/255.0;}}')
add('android.graphics.Paint','{public static int ANTI_ALIAS_FLAG=1;int col;public Paint(int x){}public void setColor(int c){col=c;}}')
add('android.graphics.Canvas','{Bitmap b; public Canvas(Bitmap bmp){b=bmp;} public void drawRoundRect(float a,float x,float y,float h,float r,float t,Paint p){b.color=p.col;}}')
add('android.text.Spanned','{public static final int SPAN_EXCLUSIVE_EXCLUSIVE=33;}')
add('android.text.style.RelativeSizeSpan','{public float ratio;public RelativeSizeSpan(float size){ratio=size;}}')
add('android.text.style.TypefaceSpan','{public String family;public TypefaceSpan(String f){family=f;}}')
add('android.text.style.ForegroundColorSpan','{public int color;public ForegroundColorSpan(int c){color=c;}}')
add('android.text.SpannableString','''implements CharSequence {
 final String s;public boolean medium,tinted; public float ratio;
 public SpannableString(String str){s=str;}
 public int length(){return s.length();}public char charAt(int i){return s.charAt(i);}
 public CharSequence subSequence(int i,int j){return s.subSequence(i,j);}public String toString(){return s;}
 public void setSpan(android.text.style.RelativeSizeSpan span,int i,int end,int mode){
  if(!s.substring(i,end).equals("%"))throw new AssertionError();
  ratio=span.ratio;
 }
 public void setSpan(android.text.style.TypefaceSpan span,int i,int end,int mode){
  if(i!=0 || end!=s.length()-1 || !span.family.equals("sans-serif-medium"))throw new AssertionError();
  medium=true;
 }
 public void setSpan(android.text.style.ForegroundColorSpan span,int i,int end,int mode){
  if(!s.substring(i,end).equals("%"))throw new AssertionError();
  tinted=true;
 }
}''')
add('android.widget.RemoteViews','''{
public Map<Integer,Object> state=new HashMap<>();public int layout;
public RemoteViews(String p,int l){layout=l;}
public RemoteViews narrow,wide;
public RemoteViews(RemoteViews land,RemoteViews port){narrow=port;wide=land;}
public RemoteViews(Map<android.util.SizeF,RemoteViews> byWidth){
 for(android.util.SizeF key:byWidth.keySet()){
   if(key.getWidth()==110)wide=byWidth.get(key);else if(key.getWidth()==40)narrow=byWidth.get(key);
 }
}
public void setImageViewResource(int id,int x){state.put(id,x);}
public Map<Integer,Integer> colors=new HashMap<>(); public void setTextColor(int id,int x){colors.put(id,x);}
public void setTextViewText(int id,CharSequence t){
 if(t.toString().endsWith("%")){
  android.text.SpannableString text=(android.text.SpannableString)t;
  boolean mini=layout==local.yuqi.quota.R.layout.widget_mini || layout==local.yuqi.quota.R.layout.widget_mini_wide;
  if(text.medium!=mini || text.tinted!=mini || Math.abs(text.ratio-(mini?12f:13f)/19f)>.0001)throw new AssertionError();
 }
 state.put(id,t.toString());
}
public Map<Integer,Integer> visibility=new HashMap<>();public void setViewVisibility(int id,int x){visibility.put(id,x);}
public void setContentDescription(int id,String x){}
public void setImageViewBitmap(int id,android.graphics.Bitmap b){state.put(id,b.color);}
public Map<Integer,PendingIntent> clicks=new HashMap<>();public void setOnClickPendingIntent(int id,PendingIntent p){clicks.put(id,p);}
}''')
add('android.widget.Toast','{public static String last;public static int LENGTH_SHORT=0;public static Toast makeText(Context c,String t,int n){last=t;return new Toast();} public void show(){}}')
add('android.appwidget.AppWidgetManager','''{
public static final String EXTRA_APPWIDGET_ID="id",OPTION_APPWIDGET_MIN_WIDTH="min",OPTION_APPWIDGET_MAX_WIDTH="max",OPTION_APPWIDGET_SIZES="sizes";
public Bundle getAppWidgetOptions(int id){return id==6?new Bundle(156,176,156,176):new Bundle(72,90,72,90);}
public static final AppWidgetManager M=new AppWidgetManager();
public static AppWidgetManager getInstance(Context c){return M;}
public Map<Integer,android.widget.RemoteViews> sent=new HashMap<>();
public int[] getAppWidgetIds(ComponentName n){String t=n.type.getSimpleName();return t.startsWith("Mini")?new int[]{5,6}:t.startsWith("Small")?new int[]{1}:t.startsWith("Large")?new int[]{3}:new int[]{2,4};}
public void updateAppWidget(int id,android.widget.RemoteViews w){sent.put(id,w);}
}''')
add('android.appwidget.AppWidgetProvider','''{
public static class PendingResult{public void finish(){}}
public PendingResult goAsync(){return new PendingResult();}
public void onReceive(Context c,Intent i){}
public void onUpdate(Context c,AppWidgetManager m,int[] ids){}
public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle b){}
}''')
add('android.app.job.JobParameters','{public int getJobId(){return 0;} public PersistableBundle getExtras(){return new PersistableBundle();}}')
add('android.app.job.JobService','extends Context {public boolean onStartJob(JobParameters p){return true;}public boolean onStopJob(JobParameters p){return true;}public void jobFinished(JobParameters p,boolean again){}}')
add('android.app.job.JobScheduler','{public static int RESULT_SUCCESS=1;public int schedule(JobInfo j){return 1;}public void cancel(int i){} public JobInfo getPendingJob(int i){return null;}}')
add('android.app.job.JobInfo','{public boolean isPeriodic(){return true;}public long getIntervalMillis(){return 900000;}public static int NETWORK_TYPE_ANY=1;public static class Builder{public Builder(int i,ComponentName c){}public JobInfo build(){return new JobInfo();}'+''.join('public Builder set'+k+'('+v+' arg){return this;}' for k,v in [('MinimumLatency','long'),('RequiredNetworkType','int'),('Periodic','long interval,long'),('Persisted','boolean'),('OverrideDeadline','long'),('Extras','PersistableBundle')])+'}}')
pkg='local.yuqi.quota.'
add(pkg+'Main','{}')
add(pkg+'Vault','''{
static Reading r=new Reading();static boolean linked=true; SharedPreferences p;
Vault(Context c){p=c.getSharedPreferences("local",0);} boolean connected(){return linked;} Reading read(){return r;}
}''')
add(pkg+'Api','''{
static int calls;static boolean fail;static Exception network;
static void sync(Vault v)throws Exception{calls++;if(network!=null)throw network;if(fail)throw new Exception();v.p.edit().remove("error").remove("networkFailure").apply();Vault.r.at+=60000;Vault.r.left[0]--;}
static String message(Exception e){return "fail";}
}''')
add(pkg+'Simulation','''{
static void check(boolean b){if(!b)throw new AssertionError();}
public static void main(String[] args)throws Exception{
 try{
 Context c=new Context();Reading r=Vault.r;r.at=System.currentTimeMillis();r.left[0]=46;r.left[1]=23;
 Map<Integer,android.widget.RemoteViews> out=android.appwidget.AppWidgetManager.M.sent;
 check(Palette.ALL.length==4);
 Calendar cal=Calendar.getInstance();
 cal.set(2099,11,19,18,41,59);r.reset[0]=cal.getTimeInMillis();
 cal.set(2099,11,23,8,48,59);r.reset[1]=cal.getTimeInMillis();
 Palette m=Palette.ALL[2];
 check(m.name.equals("Morandi")&&m.panel==0xffe4e5df&&m.number==0xff303b36);
 check(m.detail==0xff414d46&&m.shortColor==0xff668575&&m.weekColor==0xff70869b&&m.track==0xffc8cec7);

 check(Palette.read(c).name.equals("Lagoon"));
 for(int old=0;old<16;old++){
     c.getSharedPreferences("appearance",0).edit().putInt("design14",old).putInt("design16",old%8).apply();
     check(Palette.read(c).name.equals("Lagoon"));
 }
 Widget.render(c);
 for(int id=1;id<=6;id++)check((int)out.get(id).state.get(R.id.backdrop)==(id>=5?R.drawable.mini_1:R.drawable.panel_1));
 c.getSharedPreferences("appearance",0).edit().putInt("glass17",99).apply();check(Palette.read(c)==Palette.ALL[1]);
 for(int lang=0;lang<2;lang++){
 if(lang==1)Words.toggle(c);
 for(int idx=0;idx<4;idx++){
 Palette.choose(c,idx);Widget.render(c);Palette p=Palette.ALL[idx];check(out.size()==6);
 Set<Integer> taps=new HashSet<>();
 for(int id=1;id<=6;id++){
 android.widget.RemoteViews w=out.get(id);
 check(Palette.read(c)==p);
 check(w.colors.get(R.id.a)==p.number&&w.colors.get(R.id.b)==p.number);
 check(w.colors.get(R.id.aname)==(id==3?p.number:p.detail));
 if(id==5){
   check(!w.state.containsKey(R.id.atime)&&!w.state.containsKey(R.id.btime));
   check(w.clicks.size()==2&&!w.clicks.containsKey(R.id.root));
   check(w.clicks.get(R.id.mini_open).intent.target==Main.class);
   check(w.clicks.get(R.id.mini_refresh).intent.target==Widget.class);
 }
 if(id==6){
   check(w.clicks.size()==2&&w.clicks.get(R.id.mini_open).intent.target==Main.class);
   check(w.visibility.get(R.id.adash)==8&&w.visibility.get(R.id.bdash)==8);
   check(w.state.get(R.id.atime).equals("18:41")); check(w.state.get(R.id.btime).equals("WED"));
   check((int)w.state.get(R.id.aicon)==p.clock&&(int)w.state.get(R.id.bicon)==p.calendar);
   check(w.colors.get(R.id.atime)==p.detail&&w.colors.get(R.id.btime)==p.detail);
 }
 check(w.layout==(id==6?R.layout.widget_mini_wide:id==5?R.layout.widget_mini:id==1?R.layout.widget_small:id==3?R.layout.widget_large:R.layout.widget));
 check((int)w.state.get(R.id.backdrop)==(id>=5?p.mini:p.background));
 check((int)w.state.get(R.id.abar)==p.shortColor);
 check((int)w.state.get(R.id.bbar)==p.weekColor);
 check(w.state.get(R.id.a).equals("46%"));
 check(w.state.get(R.id.b).equals("23%"));
 check(w.state.get(R.id.aname).equals(id>=5?"5h":Words.read(c).t(id==1?"5h":"5h remaining")));
 PendingIntent pi=(PendingIntent)w.clicks.get(id>=5?R.id.mini_refresh:R.id.refresh);
 check(pi.intent.getAction().equals(Widget.REFRESH));check(taps.add(pi.id));
 }
 android.net.ConnectivityManager.offline=true;
 Widget.render(c);
 for(int id=5;id<=6;id++){
   android.widget.RemoteViews w=out.get(id);
   for(int face:new int[]{R.id.aface,R.id.bface})check(w.visibility.get(face)==0&&(int)w.state.get(face)==p.smile);
   for(int num:new int[]{R.id.a,R.id.b})check(w.visibility.get(num)==8);
   for(int bar:new int[]{R.id.abar,R.id.bbar})check((int)w.state.get(bar)==p.track);
   check(w.clicks.get(R.id.mini_open).intent.target==Main.class);
   check(Widget.REFRESH.equals(w.clicks.get(R.id.mini_refresh).intent.getAction()));
   if(id==6){
      for(int dash:new int[]{R.id.adash,R.id.bdash})check(w.visibility.get(dash)==0&&(int)w.state.get(dash)==p.dashes);
      check(w.visibility.get(R.id.atime)==8&&w.visibility.get(R.id.btime)==8);
      check((int)w.state.get(R.id.aicon)==p.clock&&(int)w.state.get(R.id.bicon)==p.calendar);
   }
 }
 android.net.ConnectivityManager.offline=false;
 Widget.render(c);
 check(out.get(6).visibility.get(R.id.aface)==8&&out.get(5).visibility.get(R.id.bface)==8);
 }
 }
 for(int id=1;id<=6;id++){
 long last=r.at;
 PendingIntent pi=(PendingIntent)out.get(id).clicks.get(id>=5?R.id.mini_refresh:R.id.refresh);
 new Widget().onReceive(c,pi.intent);Sync.queue.submit(()->{}).get();
 check(Api.calls==id);check(r.at==last+60000);
 for(android.widget.RemoteViews view:out.values())check(view.state.get(R.id.a).equals((46-id)+"%"));
 check(android.widget.Toast.last.equals("同步成功"));
 }
 long stamp=r.at;Api.fail=true;
 Sync.tap(c,()->{});Sync.queue.submit(()->{}).get();
 check(r.at==stamp);check(android.widget.Toast.last.equals("同步失败"));
 check(out.get(2).state.get(R.id.status).toString().contains("同步失败"));
 check(out.get(5).state.get(R.id.a).equals("!"));
 check(out.get(6).state.get(R.id.atime).equals("—"));
 Api.fail=false;new Widget().onReceive(c,((PendingIntent)out.get(5).clicks.get(R.id.mini_refresh)).intent);Sync.queue.submit(()->{}).get();
 check(android.widget.Toast.last.equals("同步成功"));check(r.at==stamp+60000);
 for(Exception ex:new Exception[]{new java.net.UnknownHostException(),new java.net.ConnectException(),new java.net.SocketTimeoutException()}){
   Api.network=ex;Sync.update(c);
   check(out.get(6).visibility.get(R.id.aface)==0&&out.get(5).visibility.get(R.id.bface)==0);
   check(out.get(6).visibility.get(R.id.bdash)==0);
 }
 Api.network=new javax.net.ssl.SSLException("invalid");Sync.update(c);
 check(out.get(6).visibility.get(R.id.aface)==8&&out.get(6).state.get(R.id.a).equals("!"));
 Api.network=new java.net.UnknownHostException();Sync.update(c);
 Api.network=null;
 new Widget().onReceive(c,out.get(6).clicks.get(R.id.mini_refresh).intent);Sync.queue.submit(()->{}).get();
 check(out.get(6).visibility.get(R.id.adash)==8&&out.get(6).visibility.get(R.id.atime)==0);
 check(out.get(6).visibility.get(R.id.bface)==8&&out.get(6).visibility.get(R.id.b)==0);
 check(out.get(5).visibility.get(R.id.a)==0&&out.get(6).state.get(R.id.btime).equals("WED"));
 r.left[0]=100;r.left[1]=0;Widget.render(c);
 check(out.get(5).state.get(R.id.a).equals("100%"));
 check(out.get(5).state.get(R.id.b).equals("0%"));
 check(out.get(5).state.get(R.id.bname).equals("7d"));
 for(int percent=0;percent<=100;percent++){
  r.left[0]=percent;r.left[1]=100-percent;Widget.render(c);
  check(out.get(5).state.get(R.id.a).equals(percent+"%"));
  check(out.get(5).state.get(R.id.b).equals((100-percent)+"%"));
  check(out.get(6).state.get(R.id.a).equals(percent+"%"));
  check(out.get(6).state.get(R.id.b).equals((100-percent)+"%"));
 }
 for(String symbol:new String[]{"—","…","!"})check(Percent.mini(symbol,Palette.read(c))==symbol);
 MiniWidget mini=new MiniWidget();
 android.appwidget.AppWidgetManager mgr=android.appwidget.AppWidgetManager.M;
 for(int sdk:new int[]{26,30,31,32,33,35}){
   Build.VERSION.SDK_INT=sdk;
   mini.onAppWidgetOptionsChanged(c,mgr,5,new Bundle(110,156));
   check(out.get(5).layout==R.layout.widget_mini_wide);
   mini.onAppWidgetOptionsChanged(c,mgr,5,new Bundle(72,109));
   check(out.get(5).layout==R.layout.widget_mini&&out.get(6).layout==R.layout.widget_mini_wide);
   mini.onAppWidgetOptionsChanged(c,mgr,5,new Bundle(72,156,72,156));
   check(out.get(5).narrow.layout==R.layout.widget_mini&&out.get(5).wide.layout==R.layout.widget_mini_wide);
   check(out.get(5).narrow.clicks.get(R.id.mini_open).intent.target==Main.class);
   check(out.get(5).narrow.clicks.get(R.id.mini_refresh).intent.getAction().equals(Widget.REFRESH));
   check(out.get(5).wide.clicks.get(R.id.mini_open).intent.target==Main.class);
   check(out.get(5).wide.clicks.size()==2&&out.get(5).wide.clicks.get(R.id.mini_refresh).intent.getAction().equals(Widget.REFRESH));
   check(out.get(5).wide.state.get(R.id.atime).equals("18:41"));
   check(out.get(5).wide.state.get(R.id.btime).equals("WED"));
   if(sdk>=31){
     mini.onAppWidgetOptionsChanged(c,mgr,5,new Bundle(0,0,140));
     check(out.get(5).layout==R.layout.widget_mini_wide);
   }
 }
 Vault.linked=false;Widget.render(c);
 check(out.get(5).clicks.get(R.id.mini_open).intent.target==Main.class);
 check(out.get(5).clicks.get(R.id.mini_refresh).intent.target==Main.class);
 check(out.get(6).clicks.get(R.id.mini_refresh).intent.target==Main.class);
 Vault.linked=true;Widget.render(c);
 check(out.get(5).clicks.get(R.id.mini_refresh).intent.getAction().equals(Widget.REFRESH));
 Locale oldLocale=Locale.getDefault();
 TimeZone oldZone=TimeZone.getDefault();
 try{
   Locale.setDefault(Locale.CHINA);
   TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
   Calendar utc=Calendar.getInstance(TimeZone.getTimeZone("UTC"),Locale.US);
   // Sunday evening UTC is already Monday in Shanghai.
   utc.clear();utc.set(2099,Calendar.DECEMBER,20,16,1,0);
   for(String day:new String[]{"MON","TUE","WED","THU","FRI","SAT","SUN"}){
     r.reset[0]=r.reset[1]=utc.getTimeInMillis();Widget.render(c);
     check(out.get(6).state.get(R.id.atime).equals("00:01"));
     check(out.get(6).state.get(R.id.btime).equals(day));
     utc.add(Calendar.DATE,1);
   }
 }finally{TimeZone.setDefault(oldZone);Locale.setDefault(oldLocale);}
 r.reset[0]=0;r.reset[1]=1;Widget.render(c);
 check(out.get(6).state.get(R.id.atime).equals("—")&&out.get(6).state.get(R.id.btime).equals("—"));
 check(out.get(6).state.get(R.id.b).equals("—"));
 System.out.println("PASS 4 palettes x 2 languages x 5 layouts, 6 refresh targets, 1x1 + 2x1 touch zones, offline smiles and three dashes, network retry, non-network error and unlinked fallback, resize on simulated API 26/30/31/32/33/35, all seven uppercase weekdays, local midnight, aligned reset columns, 0-100%, error/retry, missing/expired resets");
 }finally{Sync.queue.shutdownNow();}
}
}''')
sources=[str(app/'java/local/yuqi/quota'/(n+'.java')) for n in 'Widget SmallWidget LargeWidget MiniWidget Percent Palette Levels Reading Sync Words Copy'.split()]
ecj=os.environ['ECJ'];json=os.environ['JSON_JAR']
subprocess.run(['java','-jar',ecj,'-1.8','-proc:none','-warn:none','-encoding','UTF-8','-classpath',json,'-d',str(classes),sys.argv[1],*sources,*map(str,temp.rglob('*.java'))],check=True)
subprocess.run(['java','-cp',str(classes)+':'+json,pkg+'Simulation'],check=True)
