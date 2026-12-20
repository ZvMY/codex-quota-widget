package local.yuqi.quota;

import java.net.*;
import java.io.*;
import java.security.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

// One short-lived IPv4 loopback listener. The verifier stays in process memory.
final class Loop implements Closeable {
    static final String ID="app_EMoamEEZ73f0CkXaXp7hrann";
    static final String CALLBACK="http://127.0.0.1:1455/auth/callback";
    final String state=random(), verifier=random();
    private final ServerSocket server;
    private final boolean zh;
    Loop() throws IOException{this(false);}
    Loop(boolean chinese) throws IOException{
        zh=chinese;
        server=new ServerSocket();server.setReuseAddress(true);server.bind(new InetSocketAddress("127.0.0.1",1455),4);
        server.setSoTimeout(1000);
    }
    static String random(){
        byte[] b=new byte[32];new SecureRandom().nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
    static String form(String... fields)throws IOException{
        StringBuilder b=new StringBuilder();
        for(int i=0;i<fields.length;i+=2){
            if(i>0)b.append('&');
            b.append(fields[i]).append('=').append(URLEncoder.encode(fields[i+1],"UTF-8"));
        }
        return b.toString();
    }
    String url()throws Exception{
        String challenge=Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(UTF_8)));
        return "https://auth.openai.com/oauth/authorize?"+form("client_id",ID,"response_type","code",
                "redirect_uri",CALLBACK,"scope","openid profile email offline_access",
                "code_challenge",challenge,"code_challenge_method","S256","state",state,
                "id_token_add_organizations","true","codex_cli_simplified_flow","true","originator","quota_android");
    }
    String waitCode()throws Exception{
        long end=System.nanoTime()+600000000000L;
        while(!server.isClosed()&&System.nanoTime()<end){
            Socket socket=null;
            try{
                socket=server.accept();
                socket.setSoTimeout(1800);
                BufferedInputStream in=new BufferedInputStream(socket.getInputStream());
                StringBuilder buf=new StringBuilder();
                int n;
                while(System.nanoTime()<end&&buf.length()<16384&&(n=in.read())>=0){
                    buf.append((char)n);
                    if(n==10&&buf.length()>=4&&buf.substring(buf.length()-4).equals("\r\n\r\n"))break;
                }
                String[] line=buf.toString().split("\r\n",2)[0].split(" ");
                if(line.length!=3||!line[0].equals("GET")||!line[1].startsWith("/auth/callback?"))continue;
                Map<String,String> args=new HashMap<>();
                for(String pair:line[1].substring(line[1].indexOf('?')+1).split("&")){
                    String[] kv=pair.split("=",2);
                    if(kv.length==2)args.put(kv[0],URLDecoder.decode(kv[1],"UTF-8"));
                }
                if(!state.equals(args.get("state")))continue;
                String code=args.get("code");
                boolean ok=code!=null&&!code.isEmpty()&&!args.containsKey("error");
                String msg=ok?"Authorization received. Return to Quota to check your usage.":"Sign-in incomplete. Return to Quota to try again.";
                // This link only foregrounds the app. It carries no OAuth parameters.
                String html="<!doctype html><html lang=en><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'>"
                    +"<title>Quota</title><style>body{background:#f3f5f1;color:#103d36;font:17px/1.6 sans-serif;padding:12vh 6%;max-width:26rem;margin:auto}"
                    +"a{display:block;text-align:center;background:#006858;color:white;border-radius:16px;padding:14px;text-decoration:none}small{display:block;margin-top:20px;color:#536964}</style>"
                    +"<body><h1>Quota</h1><p>"+msg+"</p><a href='intent://open#Intent;scheme=quota-local;package=local.yuqi.quota;end'>Return to Quota</a>"
                    +"<small>If the button does not work, switch back to Quota using recent apps. Do not share this URL.</small></body></html>";
                if(zh){
                    html=html.replace("lang=en","lang=zh-CN").replace(msg,ok?"已收到授权，请返回 Quota 查看额度。":"授权未完成，请返回 Quota 重试。")
                        .replace("Return to Quota","返回 Quota").replace("If the button does not work, switch back to Quota using recent apps. Do not share this URL.","若无法跳转，请从最近任务中切回 Quota。请勿分享此网址。");
                }
                try{
                    socket.getOutputStream().write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nCache-Control: no-store\r\nReferrer-Policy: no-referrer\r\nContent-Security-Policy: default-src 'none'; style-src 'unsafe-inline'; frame-ancestors 'none'\r\nConnection: close\r\n\r\n"+html).getBytes(UTF_8));
                }catch(IOException ignored){}
                if(!ok)throw new SecurityException();
                return code;
            }catch(SocketTimeoutException|IllegalArgumentException ignored){}
            catch(IOException e){if(socket==null&&!server.isClosed())throw e;}
            finally{if(socket!=null)try{socket.close();}catch(IOException ignored){}}

        }
        throw new SocketTimeoutException();
    }
    public void close(){try{server.close();}catch(IOException ignored){}}
}
