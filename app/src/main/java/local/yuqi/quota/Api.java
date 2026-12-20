package local.yuqi.quota;

import java.net.*;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
import java.util.Base64;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Api {
    static final String USAGE="https://chatgpt.com/backend-api/wham/usage";
    static final String DASH="https://chatgpt.com/codex/settings/usage";
    static final String TOKEN="https://auth.openai.com/oauth/token";
    static final String REVOKE="https://auth.openai.com/oauth/revoke";
    static final class HttpError extends IOException {
        private static final long serialVersionUID=1L;
        final int status;
        HttpError(int status){this.status=status;}
    }
    private static JSONObject request(String url,String body,JSONObject session)throws Exception{
        HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
        try{
            c.setUseCaches(false);c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(12000);c.setReadTimeout(17000);
            c.setRequestProperty("Accept","application/json");
            c.setRequestProperty("User-Agent","Quota-Android/"+Releases.CURRENT);
            if(session!=null){
                c.setRequestProperty("Authorization","Bearer "+session.getString("access_token"));
                String account=session.optString("account","");
                if(account.matches("[a-zA-Z0-9_-]{1,128}"))c.setRequestProperty("ChatGPT-Account-Id",account);
            }
            if(body!=null){
                c.setRequestMethod("POST");c.setDoOutput(true);
                c.setRequestProperty("Content-Type",url.equals(TOKEN)?"application/x-www-form-urlencoded":"application/json");
                try(OutputStream out=c.getOutputStream()){out.write(body.getBytes(UTF_8));}
            }
            int status=c.getResponseCode();
            if(status<200||status>=300)throw new HttpError(status);
            if(url.equals(REVOKE))return new JSONObject();
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                byte[] block=new byte[4096];int n;
                while((n=in.read(block))!=-1){
                    if(bytes.size()+n>524288)throw new IOException();
                    bytes.write(block,0,n);
                }
                return new JSONObject(bytes.toString("UTF-8"));
            }
        }finally{c.disconnect();}
    }
    private static JSONObject grant(Vault v,String form,JSONObject old)throws Exception{
        JSONObject res=request(TOKEN,form,null);
        JSONObject session=new JSONObject();
        String access=res.getString("access_token");
        if(access.isEmpty()||"null".equals(access))throw new JSONException("empty");
        session.put("access_token",access);
        String refresh=res.optString("refresh_token","");
        if(refresh.isEmpty()&&old!=null)refresh=old.optString("refresh_token","");
        session.put("refresh_token",refresh);
        long ttl=res.optLong("expires_in",0);
        session.put("expires",ttl>0?System.currentTimeMillis()+ttl*1000L:0);
        String account=old==null?"":old.optString("account","");
        // Account routing metadata only. The HTTPS service validates the bearer.
        for(String jwt:new String[]{res.optString("id_token",""),access}){
            try{
                JSONObject payload=new JSONObject(new String(Base64.getUrlDecoder().decode(jwt.split("\\.")[1]),UTF_8));
                String id=payload.getJSONObject("https://api.openai.com/auth").getString("chatgpt_account_id");
                if(!id.isEmpty()){account=id;break;}
            }catch(Exception ignored){}
        }
        session.put("account",account);v.save(session);return session;
    }
    static void connect(Vault v,String code,String verifier)throws Exception{
        grant(v,Loop.form("grant_type","authorization_code","code",code,"code_verifier",verifier,
            "redirect_uri",Loop.CALLBACK,"client_id",Loop.ID),null);
    }
    static Device startDevice()throws Exception{
        JSONObject r=request(Device.START,new JSONObject().put("client_id",Loop.ID).toString(),null);
        return Device.begin(r,System.currentTimeMillis());
    }
    static JSONObject pollDevice(Device d)throws Exception{
        try{return request(Device.POLL,d.poll().toString(),null);}
        catch(HttpError e){if(Device.waiting(e.status))return null;throw e;}
    }
    static void completeDevice(Vault v,JSONObject result)throws Exception{
        grant(v,Loop.form("grant_type","authorization_code","code",result.getString("authorization_code"),
            "code_verifier",result.getString("code_verifier"),"redirect_uri",Device.RETURN,"client_id",Loop.ID),null);
    }
    private static JSONObject renew(Vault v,JSONObject s)throws Exception{
        if(s.optString("refresh_token","").isEmpty())throw new HttpError(401);
        return grant(v,Loop.form("grant_type","refresh_token","refresh_token",s.getString("refresh_token"),"client_id",Loop.ID),s);
    }
    static void sync(Vault v)throws Exception{
        JSONObject s=v.open();
        long exp=s.optLong("expires",0);
        boolean renewed=exp>0&&exp<System.currentTimeMillis()+60000;
        if(renewed)s=renew(v,s);
        JSONObject data;
        try{data=request(USAGE,null,s);}
        catch(HttpError e){
            if(e.status!=401||renewed)throw e;
            data=request(USAGE,null,renew(v,s));
        }
        v.set(Reading.parse(data,System.currentTimeMillis()));
    }
    static boolean remove(Vault v){
        boolean connected=v.connected();
        JSONObject s=null;
        if(connected)try{s=v.open();}catch(Exception ignored){}
        v.clear();
        if(!connected)return true;
        if(s==null)return false;
        try{
            JSONObject body=new JSONObject();
            if(!s.optString("refresh_token","").isEmpty()){
                body.put("token",s.getString("refresh_token")).put("token_type_hint","refresh_token").put("client_id",Loop.ID);
            }else body.put("token",s.getString("access_token")).put("token_type_hint","access_token");
            request(REVOKE,body.toString(),null);
            return true;
        }catch(Exception ignored){return false;}
    }
    static String message(Exception e){
        if(e instanceof Reading.NoWindows)return e.getMessage();
        if(e instanceof java.net.SocketTimeoutException)return "Request timed out. Check your connection and retry.";
        if(e instanceof java.net.UnknownHostException)return "Cannot reach the server. Check your network and DNS.";
        if(e instanceof javax.net.ssl.SSLException)return "Secure connection failed. Check your clock and network.";
        if(e instanceof HttpError){
            int n=((HttpError)e).status;
            if(n==401||n==400)return "HTTP "+n+" · Authorization failed or expired. Disconnect and sign in again.";
            if(n==403)return "HTTP 403 · Access denied. Check your account or network.";
            if(n==429)return "HTTP 429 · Too many requests. Try again later.";
            return "HTTP "+n+" · Try again later.";
        }
        if(e instanceof IOException)return "Network error. Check your connection and retry.";
        if(e instanceof java.security.GeneralSecurityException)return "Device key unavailable. Disconnect and sign in again.";
        return "Could not read limits. Your plan or the service may have changed.";
    }
}
