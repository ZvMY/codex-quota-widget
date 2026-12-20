package local.yuqi.quota;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

public class Widget extends AppWidgetProvider {
    static final Class<?>[] providers={SmallWidget.class,Widget.class,LargeWidget.class,MiniWidget.class};
    private static final int[] LAYOUTS={R.layout.widget_small,R.layout.widget,R.layout.widget_large};
    static final String REFRESH="local.yuqi.quota.WIDGET_REFRESH";
    @Override public void onReceive(Context c,Intent intent){
        String action=intent.getAction();
        if(REFRESH.equals(action)){
            if(!new Vault(c).connected()){render(c);return;}
            PendingResult pending=goAsync();
            Sync.tap(c.getApplicationContext(),()->{if(pending!=null)pending.finish();});
            return;
        }
        if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)){
            Sync.onUpgrade(c);
            render(c);
            return;
        }
        super.onReceive(c,intent);
    }
    @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){render(c);}
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager manager,int id,Bundle options){render(c,id,options);}
    static Bitmap bar(Palette p,int window,int remaining,int size){
        int width=480,h=size==3?21:size==0?20:size==1?16:10;
        Bitmap image=Bitmap.createBitmap(width,h,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(image);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(p.track);
        canvas.drawRoundRect(0,0,width,h,h/2f,h/2f,paint);
        if(remaining>0){
            paint.setColor(p.barColor(window));
            canvas.drawRoundRect(0,0,width*remaining/100f,h,h/2f,h/2f,paint);
        }
        return image;
    }
    static void render(Context c){render(c,-1,null);}
    private static synchronized void render(Context c,int changedId,Bundle changedOptions){
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        Vault v=new Vault(c);Reading r=v.read();
        Palette colors=Palette.read(c);
        Words lang=Words.read(c);
        boolean error=v.p.contains("error"),linked=v.connected();
        boolean loading=linked&&Sync.widgetBusy;
        Intent open=new Intent(c,Main.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent launch=PendingIntent.getActivity(c,1,open,flags);
        MiniWidget.State miniState=MiniWidget.state(c,v,linked,error,loading);
        String stamp=r.at==0?"":Reading.date(r.at,"MM/dd HH:mm");
        String shortStamp=Reading.date(r.at,"MM/dd").equals(Reading.date(System.currentTimeMillis(),"MM/dd"))
            ?Reading.date(r.at,"HH:mm"):Reading.date(r.at,"MM/dd HH:mm");
        String compact=error?lang.t("Sync failed"):r.at==0?lang.t("Remaining"):(r.manual?lang.t("Manual")+" ":lang.t("Left")+" ")+shortStamp;
        String subtitle=error?lang.t("Sync failed")+(r.at>0?" · "+stamp:""):r.manual||r.at==0?lang.status(r):shortStamp;
        for(int size=0;size<providers.length;size++){
            ComponentName component=new ComponentName(c,providers[size]);
            for(int id:manager.getAppWidgetIds(component)){
                Intent tap=new Intent(c,Widget.class).setAction(REFRESH).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
                PendingIntent refresh=PendingIntent.getBroadcast(c,0x40000000|id,tap,flags);
                if(size==3){
                    Bundle options=id==changedId&&changedOptions!=null?changedOptions:manager.getAppWidgetOptions(id);
                    manager.updateAppWidget(id,MiniWidget.views(c,options,r,colors,lang,linked,miniState,launch,refresh));
                    continue;
                }
                RemoteViews w=new RemoteViews(c.getPackageName(),LAYOUTS[size]);
                w.setImageViewResource(R.id.backdrop,colors.background);
                w.setTextColor(R.id.status,colors.detail);
                w.setTextViewText(R.id.status,size==0?compact:size==1?"Codex · "+subtitle:lang.t("Codex remaining"));
                if(size==2){
                    w.setTextColor(R.id.last,colors.detail);
                    w.setTextViewText(R.id.last,subtitle);
                    w.setOnClickPendingIntent(R.id.last,launch);
                }
                for(int i=0;i<2;i++){
                    int value=i==0?R.id.a:R.id.b,label=i==0?R.id.aname:R.id.bname;
                    String name=lang.t(i==0?"5h remaining":"Weekly remaining");
                    w.setTextViewText(label,size==0?lang.t(i==0?"5h":"Weekly"):name);
                    w.setTextColor(label,size==2?colors.number:colors.detail);
                    w.setTextColor(value,colors.number);
                    w.setTextViewText(value,Percent.format(lang.t(r.value(i))));
                    w.setContentDescription(value,name+" "+lang.t(r.value(i))+", "+lang.time(r,i));
                    if(size!=0){
                        int reset=i==0?R.id.atime:R.id.btime;
                        w.setTextColor(reset,colors.detail);
                        w.setTextViewText(reset,lang.time(r,i));
                    }
                    w.setImageViewBitmap(i==0?R.id.abar:R.id.bbar,bar(colors,i,r.shown(i),size));
                }
                // The open and refresh touch targets are siblings, never nested.
                w.setOnClickPendingIntent(R.id.body,launch);
                w.setOnClickPendingIntent(R.id.status,launch);
                boolean light=Color.luminance(colors.panel)>0.5;
                w.setImageViewResource(R.id.refresh,light?(loading?R.drawable.pending_light:R.drawable.refresh_light)
                        :(loading?R.drawable.pending:R.drawable.refresh));
                w.setViewVisibility(R.id.refresh,linked?View.VISIBLE:View.GONE);
                w.setContentDescription(R.id.refresh,lang.t(loading?"Refreshing":"Refresh usage"));
                w.setOnClickPendingIntent(R.id.refresh,refresh);
                manager.updateAppWidget(id,w);
            }
        }
    }
}
