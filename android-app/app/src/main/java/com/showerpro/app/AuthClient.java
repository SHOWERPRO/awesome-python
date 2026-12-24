package com.showerpro.app;

import android.os.Build;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AuthClient {
    public interface Callback {
        void onSuccess(JSONObject data);
        void onError(String message);
    }
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final String baseUrl = BuildConfig.SUPABASE_URL == null ? "" : BuildConfig.SUPABASE_URL.replaceAll("/+$", "");
    private final String anonKey = BuildConfig.SUPABASE_ANON_KEY == null ? "" : BuildConfig.SUPABASE_ANON_KEY;

    public boolean isConfigured() { return !baseUrl.isEmpty() && !anonKey.isEmpty(); }

    public void login(String email, String password, Callback callback) {
        JSONObject body=new JSONObject();
        try { body.put("email",email); body.put("password",password); } catch(Exception ignored) {}
        request("POST","/auth/v1/token?grant_type=password",body,null,callback);
    }
    public void signup(String username, String email, String password, Callback callback) {
        JSONObject body=new JSONObject(), data=new JSONObject();
        try { data.put("username",username); data.put("display_name",username); body.put("email",email); body.put("password",password); body.put("data",data); } catch(Exception ignored) {}
        request("POST","/auth/v1/signup",body,null,callback);
    }
    public void refresh(String refreshToken, Callback callback) {
        JSONObject body=new JSONObject();
        try { body.put("refresh_token",refreshToken); } catch(Exception ignored) {}
        request("POST","/auth/v1/token?grant_type=refresh_token",body,null,callback);
    }
    public void getUser(String accessToken, Callback callback) {
        request("GET","/auth/v1/user",null,accessToken,callback);
    }
    public void logout(String accessToken, Callback callback) {
        request("POST","/auth/v1/logout",new JSONObject(),accessToken,callback);
    }
    private void request(String method,String path,JSONObject body,String token,Callback callback) {
        executor.execute(() -> {
            HttpURLConnection connection=null;
            try {
                if(!isConfigured()) throw new IllegalStateException("Supabase URL и публичный anon key не настроены.");
                URL url=new URL(baseUrl+path);
                connection=(HttpURLConnection)url.openConnection();
                connection.setRequestMethod(method);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setRequestProperty("apikey",anonKey);
                connection.setRequestProperty("Accept","application/json");
                if(token!=null && !token.isEmpty()) connection.setRequestProperty("Authorization","Bearer "+token);
                if(body!=null) {
                    connection.setDoOutput(true);
                    connection.setRequestProperty("Content-Type","application/json; charset=utf-8");
                    byte[] bytes=body.toString().getBytes(StandardCharsets.UTF_8);
                    try(OutputStream out=connection.getOutputStream()){out.write(bytes);}
                }
                int status=connection.getResponseCode();
                InputStream stream=status>=200 && status<400?connection.getInputStream():connection.getErrorStream();
                ByteArrayOutputStream buffer=new ByteArrayOutputStream();
                if(stream!=null){byte[] chunk=new byte[4096];int n;while((n=stream.read(chunk))!=-1)buffer.write(chunk,0,n);stream.close();}
                String raw=new String(buffer.toByteArray(),StandardCharsets.UTF_8);
                JSONObject result=raw.isEmpty()?new JSONObject():new JSONObject(raw);
                if(status>=200 && status<300) callback.onSuccess(result);
                else {
                    String message=result.optString("msg",result.optString("message",result.optString("error_description",result.optString("error","HTTP "+status))));
                    callback.onError(message);
                }
            } catch(Exception e) {
                callback.onError(e.getMessage()==null?"Ошибка соединения с сервером":e.getMessage());
            } finally { if(connection!=null)connection.disconnect(); }
        });
    }
}