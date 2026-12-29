package com.komaro.island.net;

import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class GameApi {
    public interface Callback { void done(JSONObject result, String error); }
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private GameApi() { }
    public static void call(String base, String path, String method, JSONObject data, String token, String server, Callback callback) {
        IO.execute(() -> {
            HttpURLConnection c=null;
            try {
                String root=base==null?"":base.trim().replaceAll("/+$","");
                if(!root.startsWith("https://"))throw new IOException("Для защиты аккаунта нужен HTTPS-адрес API");
                c=(HttpURLConnection)new URL(root+path).openConnection();
                c.setRequestMethod(method);c.setConnectTimeout(7000);c.setReadTimeout(7000);
                c.setRequestProperty("Accept","application/json");
                if(token!=null&&!token.isEmpty())c.setRequestProperty("Authorization","Bearer "+token);
                if(server!=null&&!server.isEmpty())c.setRequestProperty("X-KOMARO-SERVER",server);
                if(data!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=utf-8");try(OutputStream o=c.getOutputStream()){o.write(data.toString().getBytes(StandardCharsets.UTF_8));}}
                int status=c.getResponseCode();InputStream in=status>=400?c.getErrorStream():c.getInputStream();
                ByteArrayOutputStream buffer=new ByteArrayOutputStream();byte[] chunk=new byte[4096];int count;while((count=in.read(chunk))!=-1)buffer.write(chunk,0,count);
                String raw=new String(buffer.toByteArray(),StandardCharsets.UTF_8).trim();
                if(raw.isEmpty())throw new IOException("Сервер вернул пустой ответ (HTTP "+status+")");
                Object parsed;
                try { parsed=new org.json.JSONTokener(raw).nextValue(); }
                catch(Exception parseError) {
                    String preview=raw.length()>140?raw.substring(0,140)+"...":raw;
                    throw new IOException("Ответ API не является JSON (HTTP "+status+"): "+preview);
                }
                if(!(parsed instanceof JSONObject)) {
                    String preview=String.valueOf(parsed);
                    if(preview.length()>140)preview=preview.substring(0,140)+"...";
                    throw new IOException("API вернул текст вместо JSON (HTTP "+status+"): "+preview);
                }
                JSONObject obj=(JSONObject)parsed;
                if(status>=400)throw new IOException(message(obj.optString("error","HTTP "+status)));
                callback.done(obj,null);
            } catch(Exception e){callback.done(null,e.getMessage()==null?"Ошибка соединения":e.getMessage());}
            finally{if(c!=null)c.disconnect();}
        });
    }
    private static String message(String code){
        switch(code){
            case "invalid_credentials":return "Неверная почта или пароль";
            case "email_or_username_taken":return "Почта или имя уже заняты";
            case "invalid_email":return "Проверь адрес электронной почты";
            case "invalid_username":return "Имя: 3–18 символов, латиница, цифры и _";
            case "password_must_be_10_to_72_chars":return "Пароль должен содержать 10–72 символа";
            case "not_enough_currency":return "Недостаточно монет";
            case "already_owned":return "Этот предмет уже куплен";
            case "auth_required":return "Сначала войди в аккаунт";
            default:return code.replace('_',' ');
        }
    }
}
