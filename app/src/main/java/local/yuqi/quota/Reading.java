package local.yuqi.quota;

import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;

final class Reading {
    final int[] left={-1,-1};
    final long[] reset={0,0};
    long at;
    boolean manual;
    static final class NoWindows extends Exception {
        private static final long serialVersionUID=1L;
        NoWindows(String description){super(description);}
    }
    private static long getReset(JSONObject w,long now,long width){
        long epoch=w.optLong("reset_at",w.optLong("resets_at",0));
        long after=w.optLong("reset_after_seconds",-1);
        long stamp=epoch>0&&epoch<100000000000L?epoch*1000:epoch;
        if(stamp>now&&stamp<=now+(width+120)*1000)return stamp;
        if(after>0&&after<=width)return now+after*1000;
        // Unstarted windows can report zero seconds or a past reset.
        // Do not turn a newly fetched server percentage into an expired reading.
        return 0;
    }
    static Reading parse(JSONObject root,long now) throws Exception {
        JSONObject limits=root.optJSONObject("rate_limit");
        if(limits==null)limits=root.optJSONObject("rate_limits");
        if(limits==null)throw new NoWindows("No limits returned. Check your account and plan on the usage page.");
        StringBuilder details=new StringBuilder();
        Reading r=new Reading(); r.at=now;
        for(String key:new String[]{"primary_window","secondary_window"}){
            JSONObject w=limits.optJSONObject(key);
            if(w==null)w=limits.optJSONObject(key.startsWith("primary")?"primary":"secondary");
            if(w==null)continue;
            long width=w.optLong("limit_window_seconds",-1);
            if(width<=0){
                long minutes=w.optLong("window_minutes",w.optLong("limit_window_minutes",-1));
                if(minutes==300||minutes==10080)width=minutes*60;
            }
            int i=width==18000?0:width==604800?1:-1;
            double used=w.optDouble("used_percent",Double.NaN);
            if(i<0||Double.isNaN(used)||used<0||used>100){
                if(details.length()>0)details.append(", ");
                details.append(i>=0?"missing percentage":width<=0?"unknown window":width+" seconds");
                continue;
            }
            r.left[i]=(int)Math.round(100-used);
            r.reset[i]=getReset(w,now,width);
        }
        if(r.left[0]<0&&r.left[1]<0)throw new NoWindows(details.length()==0?
            "No quota windows returned. Check the usage page.":"No 5h or weekly data ("+details+"). Check the usage page.");
        return r;
    }
    static String date(long t,String pattern){
        return new SimpleDateFormat(pattern,Locale.US).format(new Date(t));
    }
    boolean expired(int i){return reset[i]>0&&reset[i]<=System.currentTimeMillis();}
    boolean needsUpdate(){return at==0||expired(0)||expired(1);}
    String summary(){
        if(at==0)return "Connected. Tap Refresh to get your usage.";
        if(expired(0)||expired(1))return "A reset time has passed. Refresh for the latest figures.";
        if(left[0]<0||left[1]<0)return "Only the "+(left[0]<0?"weekly":"5h")+" limit was available.";
        return "";
    }
    int shown(int i){return expired(i)?-1:left[i];}
    String value(int i){return expired(i)?"Stale":shown(i)<0?"—":shown(i)+"%";}
    String time(int i){
        if(expired(i))return "Last "+left[i]+"% · expired";
        if(reset[i]==0)return left[i]<0?"No data":"Reset unknown";
        return "Resets "+date(reset[i],"MM/dd HH:mm");
    }
    String status(){
        if(at==0)return "Not connected";
        return (manual?"Manual · ":"")+date(at,"MM/dd HH:mm");
    }
}
