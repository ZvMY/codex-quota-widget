package local.yuqi.quota;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.net.ConnectivityManager;
import android.view.View;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.widget.RemoteViews;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;

public final class MiniWidget extends Widget {
    // The launcher reports usable dp, not a cell count.
    private static final int WIDE_DP=110;

    enum State { NORMAL, LOADING, OFFLINE, FAILED }

    static State state(Context c,Vault v,boolean linked,boolean error,boolean loading){
        if(!linked)return State.NORMAL;
        if(loading)return State.LOADING;
        if(error)return v.p.getBoolean("networkFailure",false)?State.OFFLINE:State.FAILED;
        // A scheduled sync can be deferred while offline. Check locally on redraw.
        try{
            ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);
            if(cm!=null && cm.getActiveNetwork()==null)return State.OFFLINE;
        }catch(SecurityException ignored){ /* Fall back to the last sync result. */ }
        return State.NORMAL;
    }

    static RemoteViews views(Context c,Bundle options,Reading reading,Palette colors,Words lang,
                             boolean linked,State state,PendingIntent launch,PendingIntent refresh){
        int min=options==null?0:options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,0);
        int max=options==null?0:options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,0);
        boolean responsive=false;
        if(Build.VERSION.SDK_INT>=31 && options!=null){
            // A single size is common even when a host does not supply min/max.
            @SuppressWarnings("deprecation") // Android 12 has only the untyped overload.
            java.util.List<SizeF> sizes=Build.VERSION.SDK_INT>=33
                    ?options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES,SizeF.class)
                    :options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
            if(sizes!=null && !sizes.isEmpty()){
                int smallest=Integer.MAX_VALUE,largest=0;
                for(SizeF sz:sizes){
                    int width=(int)sz.getWidth();
                    if(width>0){smallest=Math.min(smallest,width);largest=Math.max(largest,width);}
                }
                if(largest>0){min=smallest;max=largest;responsive=true;}
            }
        }
        boolean split=min>0 && min<WIDE_DP && max>=WIDE_DP;
        if(!split){
            return layout(c,(min>0?min:max)>=WIDE_DP,reading,colors,lang,linked,state,launch,refresh);
        }
        RemoteViews small=layout(c,false,reading,colors,lang,linked,state,launch,refresh);
        RemoteViews wide=layout(c,true,reading,colors,lang,linked,state,launch,refresh);
        if(responsive){
            Map<SizeF,RemoteViews> byWidth=new LinkedHashMap<>();
            byWidth.put(new SizeF(40,40),small);
            byWidth.put(new SizeF(WIDE_DP,40),wide);
            return new RemoteViews(byWidth);
        }
        // Older hosts supply the portrait minimum and landscape maximum.
        return new RemoteViews(wide,small);
    }

    private static RemoteViews layout(Context c,boolean wide,Reading r,Palette colors,Words lang,
                                      boolean linked,State state,PendingIntent launch,PendingIntent refresh){
        RemoteViews w=new RemoteViews(c.getPackageName(),wide?R.layout.widget_mini_wide:R.layout.widget_mini);
        w.setImageViewResource(R.id.backdrop,colors.mini);
        boolean offline=state==State.OFFLINE;
        boolean error=offline||state==State.FAILED;
        boolean loading=state==State.LOADING;
        for(int i=0;i<2;i++){
            int value=i==0?R.id.a:R.id.b,label=i==0?R.id.aname:R.id.bname;
            int remaining=r.shown(i);
            int face=i==0?R.id.aface:R.id.bface;
            w.setViewVisibility(value,offline?View.GONE:View.VISIBLE);
            w.setViewVisibility(face,offline?View.VISIBLE:View.GONE);
            if(offline){
                w.setImageViewResource(face,colors.smile);
                w.setContentDescription(face,lang.t(i==0?"5h remaining":"Weekly remaining")+" · "+lang.t("Network unavailable"));
            }
            String number=offline?"":loading?"…":error?"!":remaining<0?"—":r.value(i);
            w.setTextViewText(label,i==0?"5h":"7d");
            w.setTextColor(label,colors.detail);
            w.setTextColor(value,colors.number);
            w.setTextViewText(value,Percent.mini(number,colors));
            w.setContentDescription(value,lang.t(i==0?"5h remaining":"Weekly remaining")+" "+
                    (loading?lang.t("Refreshing"):error?lang.t("Sync failed"):lang.t(r.value(i))));
            w.setImageViewBitmap(i==0?R.id.abar:R.id.bbar,bar(colors,i,error?-1:remaining,3));
            if(wide){
                int time=i==0?R.id.atime:R.id.btime;
                int dash=i==0?R.id.adash:R.id.bdash;
                w.setViewVisibility(dash,offline?View.VISIBLE:View.GONE);
                w.setViewVisibility(time,offline?View.GONE:View.VISIBLE);
                if(offline)w.setImageViewResource(dash,colors.dashes);
                w.setImageViewResource(i==0?R.id.aicon:R.id.bicon,i==0?colors.clock:colors.calendar);
                boolean known=!error && remaining>=0 && r.reset[i]>0;
                w.setTextColor(time,colors.detail);
                String reset="—";
                if(known){
                    reset=i==0?Reading.date(r.reset[i],"HH:mm")
                              :Reading.date(r.reset[i],"EEE").toUpperCase(Locale.US);
                }
                w.setTextViewText(time,reset);
                w.setContentDescription(time,error?lang.t("Sync failed"):lang.time(r,i));
            }
        }
        w.setContentDescription(R.id.mini_open,lang.t("Open Quota"));
        w.setOnClickPendingIntent(R.id.mini_open,launch);
        w.setContentDescription(R.id.mini_refresh,lang.t(linked?"Refresh usage":"Open Quota"));
        w.setOnClickPendingIntent(R.id.mini_refresh,linked?refresh:launch);
        return w;
    }
}
