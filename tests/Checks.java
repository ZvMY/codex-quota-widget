package local.yuqi.quota;
import java.net.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

public class Checks {
    static int checks;
    static void check(boolean value){if(!value)throw new AssertionError("case "+(checks+1));checks++;}
    static JSONObject win(int size,int used)throws Exception{
        return new JSONObject().put("limit_window_seconds",size).put("used_percent",used);
    }
    static String send(String query)throws Exception{
        try(Socket s=new Socket("127.0.0.1",1455)){
            s.setSoTimeout(2500);
            s.getOutputStream().write(("GET /auth/callback?"+query+" HTTP/1.1\r\nHost: 127.0.0.1:1455\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            return new String(s.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
        }
    }
    public static void main(String[] a)throws Exception{
        String[] versions="1.8.4 1.8.3 1.8.2 1.8.1 1.8.0 1.7.1 1.7.0 1.6.0 1.5.0 1.4.0 1.3.0 1.2.0 1.1.0 1.0.3 1.0.2 1.0.1 1.0".split(" ");
        check(Releases.ALL.length==versions.length && Releases.CURRENT.equals(versions[0]));
        for(int i=0;i<versions.length;i++){
            Releases entry=Releases.ALL[i];
            check(entry.version.equals(versions[i]));
            check(!entry.note(true).trim().isEmpty()&&!entry.note(false).trim().isEmpty());
            check(!entry.note(true).equals(entry.note(false)));
        }
        for(String label:new String[]{"Release notes","Current version","Close"}){
            check(new Copy(false).t(label).equals(label)&&!new Copy(true).t(label).equals(label));
        }
        int[] values={0,9,10,19,20,23,46,49,50,100};
        int[] correct={3,3,2,2,1,1,1,1,0,0};
        for(int k=0;k<values.length;k++)check(Levels.index(values[k])==correct[k]);
        Reading sampleReading=new Reading();
        sampleReading.at=java.time.LocalDateTime.of(2037,12,19,17,16).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
        sampleReading.left[0]=46;sampleReading.left[1]=23;
        sampleReading.reset[0]=sampleReading.at+85L*60000L;
        check(sampleReading.status().equals("12/19 17:16"));
        check(sampleReading.time(0).equals("Resets 12/19 18:41"));
        check(sampleReading.value(0).equals("46%")&&sampleReading.value(1).equals("23%"));
        Copy english=new Copy(false),chinese=new Copy(true);
        check(english.status(sampleReading).equals("12/19 17:16"));
        check(chinese.status(sampleReading).equals("12/19 17:16"));
        check(english.time(sampleReading,0).equals("Resets 12/19 18:41"));
        check(chinese.time(sampleReading,0).equals("12/19 18:41 重置"));
        sampleReading.at+=4000L;
        check(english.status(sampleReading).equals("12/19 17:16"));
        sampleReading.at+=60000L;
        check(english.status(sampleReading).equals("12/19 17:17"));
        check(chinese.status(sampleReading).equals("12/19 17:17"));
        check(chinese.t("5h remaining").equals("5 小时剩余"));
        check(chinese.t("Sync failed").equals("同步失败"));
        check(chinese.t("Weekly remaining").equals("每周剩余"));
        check(english.t("Weekly remaining").equals("Weekly remaining"));
        check(chinese.t("Sign in by 13:15, then return").contains("13:15"));
        long now=System.currentTimeMillis();
        JSONObject limits=new JSONObject().put("primary_window",win(604800,100).put("reset_after_seconds",86400))
            .put("secondary_window",win(18000,23).put("reset_at",now/1000+5000));
        JSONObject data=new JSONObject().put("rate_limit",limits);
        Reading r=Reading.parse(data,now);
        check(r.value(0).equals("77%"));check(r.value(1).equals("0%"));
        check(r.reset[1]==now+86400000L);check(r.reset[0]==(now/1000+5000)*1000);
        limits.remove("secondary_window");r=Reading.parse(data,now);
        check(r.shown(0)==-1);check(r.shown(1)==0);
        limits.put("primary_window",win(18000,0));
        r=Reading.parse(data,now);check(r.shown(0)==100);
        r.reset[0]=now-1;check(r.shown(0)==-1);check(r.time(0).contains("expired")&&r.value(0).equals("Stale"));
        for(JSONObject w:new JSONObject[]{win(18000,101),win(60,30),win(18000,-1),new JSONObject()}){
            limits.put("primary_window",w);
            try{Reading.parse(data,now);throw new AssertionError();}catch(Reading.NoWindows ok){checks++;}
        }
        limits.put("primary_window",win(18000,0).put("reset_at",0).put("reset_after_seconds",0));
        limits.put("secondary_window",win(604800,28).put("reset_at",now/1000-400).put("reset_after_seconds",0));
        r=Reading.parse(data,now);
        check(r.value(0).equals("100%"));check(r.value(1).equals("72%"));
        check(r.reset[0]==0&&r.reset[1]==0);check(!r.needsUpdate());
        limits.getJSONObject("secondary_window").put("reset_after_seconds",700);
        r=Reading.parse(data,now);check(r.reset[1]==now+700000);
        limits.put("primary_window",win(18000,44).put("reset_at",now+3600000));
        r=Reading.parse(data,now);check(r.reset[0]==now+3600000);
        r.reset[1]=now-1;check(r.needsUpdate());check(r.time(1).contains("72%"));
        JSONObject shortLimits=new JSONObject().put("primary",new JSONObject().put("window_minutes",300).put("used_percent",65));
        r=Reading.parse(new JSONObject().put("rate_limits",shortLimits),now);
        check(r.shown(0)==35);check(r.summary().contains("5h"));
        try{Reading.parse(new JSONObject(),now);throw new AssertionError();}catch(Reading.NoWindows e){check(e.getMessage().contains("No limits"));}
        JSONObject sample=new JSONObject().put("user_code","DEMO-TEST").put("device_auth_id","local-stub").put("interval","7");
        Device dev=Device.begin(sample,now);
        check(dev.code.equals("DEMO-TEST"));check(dev.delay==7000);
        check(!dev.expired(now+899999));check(dev.expired(now+900000));
        Device revived=Device.restore(dev.state());
        check(revived.code.equals(dev.code)&&revived.until==dev.until&&revived.delay==dev.delay);
        check(revived.poll().getString("device_auth_id").equals("local-stub"));
        check(revived.poll().length()==2);
        check(Device.waiting(403)&&Device.waiting(404)&&!Device.waiting(401)&&!Device.waiting(429));
        sample.remove("user_code");
        sample.put("usercode","OTHER-DEMO").put("interval","1").put("expires_in",45);
        dev=Device.begin(sample,now);
        check(dev.code.equals("OTHER-DEMO"));check(dev.delay==5000);check(dev.expired(now+45000));
        try{Device.begin(sample.put("usercode","<html>"),now);throw new AssertionError();}catch(org.json.JSONException ok){checks++;}
        try{Device.begin(sample.put("usercode","DEMO-TEST").put("expires_in",0),now);throw new AssertionError();}catch(org.json.JSONException ok){checks++;}
        ExecutorService pool=Executors.newSingleThreadExecutor();
        try(Loop l=new Loop()){
            String url=l.url();
            check(url.startsWith("https://auth.openai.com/oauth/authorize?"));check(!url.contains(l.verifier));
            check(url.contains("code_challenge_method=S256"));check(l.verifier.length()>=43);
            Future<String> result=pool.submit(l::waitCode);
            send("state=wrong&code=not-valid");check(!result.isDone());
            String page=send("state="+l.state+"&code=test%2Bvalue");
            check(page.contains("Return to Quota")&&page.contains("scheme=quota-local;package=local.yuqi.quota;end"));
            check(!page.contains(l.state)&&!page.contains("test+value")&&!page.contains("test%2Bvalue")&&!page.contains(l.verifier));
            check(result.get(3,TimeUnit.SECONDS).equals("test+value"));
        }finally{pool.shutdownNow();}
        try(Loop l=new Loop()){
            CompletableFuture<Boolean> denied=CompletableFuture.supplyAsync(()->{
                try{l.waitCode();}catch(SecurityException ok){return true;}catch(Exception e){throw new RuntimeException(e);}
                return false;
            });
            send("state="+l.state+"&error=access_denied");
            check(denied.get(3,TimeUnit.SECONDS));
        }
        System.out.println("PASS "+checks+" checks: quota parsing, expiry, device code lifetime/restore, authorization URL, local callback, rejection");
    }
}
