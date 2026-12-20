package local.yuqi.quota;

import org.json.JSONObject;
import org.json.JSONException;

// One local, user-initiated device grant. No deep link can supply a code.
final class Device {
    static final String SITE="https://auth.openai.com/codex/device";
    static final String START="https://auth.openai.com/api/accounts/deviceauth/usercode";
    static final String POLL="https://auth.openai.com/api/accounts/deviceauth/token";
    static final String RETURN="https://auth.openai.com/deviceauth/callback";
    static final long LIFETIME=15*60*1000L;
    final String code;
    private final String id;
    final long until,delay;
    private Device(String id,String code,long until,long delay)throws JSONException{
        if(id.isEmpty()||id.length()>4096||id.equals("null")||!code.matches("[A-Za-z0-9-]{4,24}")||code.equals("null"))
            throw new JSONException("Invalid device challenge");
        this.id=id;this.code=code;this.until=until;this.delay=Math.max(5000L,delay);
    }
    static Device begin(JSONObject json,long now)throws JSONException{
        long seconds=json.optLong("expires_in",900);
        long interval=json.optLong("interval",5);
        if(seconds<=0||interval>900)throw new JSONException("Invalid duration");
        return new Device(json.getString("device_auth_id"),json.optString("user_code",json.optString("usercode","")),
            now+Math.min(seconds,900)*1000,Math.max(interval,5)*1000);
    }
    static boolean waiting(int status){return status==403||status==404;}
    boolean expired(long now){return now>=until||until-now>LIFETIME;}
    JSONObject poll()throws JSONException{
        return new JSONObject().put("device_auth_id",id).put("user_code",code);
    }
    JSONObject state()throws JSONException{return poll().put("until",until).put("delay",delay);}
    static Device restore(JSONObject json)throws JSONException{
        return new Device(json.getString("device_auth_id"),json.getString("user_code"),json.getLong("until"),json.getLong("delay"));
    }
}
