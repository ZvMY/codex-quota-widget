package local.yuqi.quota;

import android.app.job.*;
import android.content.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import android.os.Handler;
import android.os.Looper;
import android.os.PersistableBundle;

public final class Sync extends JobService {
    static final ExecutorService queue=Executors.newSingleThreadExecutor();
    static final int JOB=1501,TAP=1502;
    static final long PERIOD=15L*60*1000;
    static volatile boolean widgetBusy;
    private static final AtomicBoolean inFlight=new AtomicBoolean();
    static boolean schedule(Context c){
        JobScheduler mgr=c.getSystemService(JobScheduler.class);
        try{
            JobInfo old=mgr.getPendingJob(JOB);
            if(old!=null&&old.isPeriodic()&&old.getIntervalMillis()==PERIOD)return true;
            JobInfo job=new JobInfo.Builder(JOB,new ComponentName(c,Sync.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true).setPeriodic(PERIOD,5L*60*1000).build();
            return mgr.schedule(job)==JobScheduler.RESULT_SUCCESS;
        }catch(RuntimeException e){return false;}
    }
    static void onUpgrade(Context c){
        JobScheduler mgr=c.getSystemService(JobScheduler.class);
        mgr.cancel(TAP);
        if(new Vault(c).connected())schedule(c);
    }
    static void cancel(Context c){
        JobScheduler mgr=c.getSystemService(JobScheduler.class);
        mgr.cancel(JOB);mgr.cancel(TAP);widgetBusy=false;
    }
    private static void backup(Context c,long request){
        // An interrupted process can resume a slow user request using the scheduler.
        PersistableBundle extras=new PersistableBundle();extras.putLong("request",request);
        try{
            c.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(TAP,new ComponentName(c,Sync.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setMinimumLatency(15000L)
                .setOverrideDeadline(45000L).setExtras(extras).build());
        }catch(RuntimeException ignored){}
    }
    static void tap(Context c,Runnable finish){
        if(!inFlight.compareAndSet(false,true)){finish.run();return;}
        final long started=System.currentTimeMillis();
        Handler main=new Handler(Looper.getMainLooper());
        AtomicBoolean released=new AtomicBoolean();
        Runnable timeout=()->{
            if(released.compareAndSet(false,true)){
                try{backup(c,started);}finally{finish.run();}
            }
        };
        // Release the foreground broadcast within its budget even on poor connections.
        main.postDelayed(timeout,7000L);
        widgetBusy=true;
        queue.execute(()->{
            try{
                Widget.render(c);
                fetch(c);
                Vault v=new Vault(c);
                if(v.connected()){
                    boolean failed=v.p.contains("error");
                    main.post(()->android.widget.Toast.makeText(c,Words.read(c).t(failed?"Sync failed":"Synced"),
                        android.widget.Toast.LENGTH_SHORT).show());
                }
            }finally{
                widgetBusy=false;
                try{Widget.render(c);}finally{
                    main.post(()->{
                        main.removeCallbacks(timeout);
                        inFlight.set(false);
                        if(released.compareAndSet(false,true))finish.run();
                        else c.getSystemService(JobScheduler.class).cancel(TAP);
                    });
                }
            }
        });
    }
    static void update(Context c){fetch(c);Widget.render(c);}
    private static void fetch(Context c){
        Vault v=new Vault(c);
        if(v.connected()){
            v.p.edit().putLong("attemptAt",System.currentTimeMillis()).apply();
            try{Api.sync(v);}
            catch(Exception e){
                boolean offline=e instanceof java.net.UnknownHostException
                        ||e instanceof java.net.SocketException||e instanceof java.net.SocketTimeoutException;
                v.p.edit().putString("error",Api.message(e)).putBoolean("networkFailure",offline).commit();
            }
        }
    }
    private final java.util.Map<Integer,JobParameters> active=new java.util.HashMap<>();
    private final Handler main=new Handler(Looper.getMainLooper());
    @Override public boolean onStartJob(JobParameters p){
        int id=p.getJobId();
        long requested=p.getExtras().getLong("request",0);
        if(id==TAP&&(requested<=0||new Vault(this).read().at>=requested))return false;
        active.put(id,p);
        queue.execute(()->{
            try{
                if(id!=TAP||new Vault(this).read().at<requested)fetch(this);
            }finally{
                main.post(()->{
                    if(active.get(id)!=p)return;
                    active.remove(id);
                    try{Widget.render(this);}finally{jobFinished(p,false);}
                });
            }
        });
        return true;
    }
    @Override public boolean onStopJob(JobParameters p){
        int id=p.getJobId();
        if(active.get(id)==p)active.remove(id);
        return false;
    }
}
