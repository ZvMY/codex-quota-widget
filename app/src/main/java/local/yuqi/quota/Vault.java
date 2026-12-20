package local.yuqi.quota;

import android.content.*;
import android.security.keystore.*;
import java.security.KeyStore;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Vault {
    static final String KEY="yuqi-session-v1";
    final SharedPreferences p;
    Vault(Context c){p=c.getSharedPreferences("local",Context.MODE_PRIVATE);}
    private KeyStore store()throws Exception{
        KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);return s;
    }
    private SecretKey key(boolean create)throws Exception{
        SecretKey key=(SecretKey)store().getKey(KEY,null);
        if(key!=null||!create)return key;
        KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(KEY,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build());
        return g.generateKey();
    }
    boolean connected(){return p.contains("box");}
    void save(JSONObject session)throws Exception{seal(session,false);}
    void saveDevice(Device device)throws Exception{seal(device.state(),true);}
    void discardDevice(){p.edit().remove("pending").remove("nonce").commit();}
    Device getDevice()throws Exception{return Device.restore(unseal(true));}
    private void seal(JSONObject session,boolean pending)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,key(true));
        if(pending)c.updateAAD("pending-device".getBytes(UTF_8));
        byte[] box=c.doFinal(session.toString().getBytes(UTF_8));
        Base64.Encoder b=Base64.getEncoder();
        SharedPreferences.Editor e=p.edit();
        if(!pending&&!connected())e.clear();
        if(!e.putString(pending?"pending":"box",b.encodeToString(box)).putString(pending?"nonce":"iv",b.encodeToString(c.getIV())).commit())throw new java.io.IOException();
    }
    JSONObject open()throws Exception{return unseal(false);}
    private JSONObject unseal(boolean pending)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        Base64.Decoder d=Base64.getDecoder();
        c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,d.decode(p.getString(pending?"nonce":"iv",""))));
        if(pending)c.updateAAD("pending-device".getBytes(UTF_8));
        return new JSONObject(new String(c.doFinal(d.decode(p.getString(pending?"pending":"box",""))),UTF_8));
    }
    void clear(){
        p.edit().clear().commit();
        try{store().deleteEntry(KEY);}catch(Exception ignored){}
    }
    void set(Reading r){
        SharedPreferences.Editor e=p.edit().putLong("at",r.at).putBoolean("manual",r.manual).remove("error").remove("networkFailure");
        for(int i=0;i<2;i++)e.putInt("left"+i,r.left[i]).putLong("reset"+i,r.reset[i]);
        e.commit();
    }
    Reading read(){
        Reading r=new Reading();r.at=p.getLong("at",0);r.manual=p.getBoolean("manual",false);
        for(int i=0;i<2;i++){r.left[i]=p.getInt("left"+i,-1);r.reset[i]=p.getLong("reset"+i,0);}
        return r;
    }
}
