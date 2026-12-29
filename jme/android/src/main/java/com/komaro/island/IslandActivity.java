package com.komaro.island;

import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentTransaction;
import com.komaro.island.game.IslandApplication;
import com.komaro.island.game.IslandAmbience;
import com.komaro.island.net.GameApi;
import org.json.JSONObject;

public final class IslandActivity extends FragmentActivity {
    private static final String PREFS="komaro_account";
    private FrameLayout root;
    private IslandApplication game;
    private final IslandAmbience ambience=new IslandAmbience();
    private ControlOverlay controls;
    private IslandMenu menu;
    private String apiUrl="", token="", username="", selectedServer="eu-01", selectedServerName="EUROPE 01", selectedSkin="default";
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable autosave=new Runnable(){@Override public void run(){savePlayer();handler.postDelayed(this,30000);}};

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        root=new FrameLayout(this);
        int containerId=View.generateViewId();
        FrameLayout container=new FrameLayout(this);container.setId(containerId);
        root.addView(container,new FrameLayout.LayoutParams(-1,-1));setContentView(root);

        IslandFragment fragment=new IslandFragment();
        FragmentTransaction tx=getSupportFragmentManager().beginTransaction();
        tx.replace(containerId,fragment,"jme-game");tx.commitNow();
        game=fragment.getGame();

        controls=new ControlOverlay();controls.setVisibility(View.GONE);
        root.addView(controls,new FrameLayout.LayoutParams(-1,-1));
        menu=new IslandMenu(this,new IslandMenu.Actions(){
            @Override public void auth(String email,String name,String password,boolean register,String url){authenticate(email,name,password,register,url);}
            @Override public void chooseServer(String id,String name){selectServer(id,name);}
            @Override public void play(){enterWorld();}
            @Override public void buy(String item){purchase(item);}
            @Override public void equip(String item){equip(item);}
            @Override public void refresh(){refreshData();}
        });
        root.addView(menu,new FrameLayout.LayoutParams(-1,-1));

        SharedPreferences p=getSharedPreferences(PREFS,MODE_PRIVATE);
        apiUrl=p.getString("apiUrl","");token=p.getString("token","");username=p.getString("username","");
        selectedServer=p.getString("server","eu-01");selectedServerName=p.getString("serverName","EUROPE 01");
        if(!token.isEmpty()&&!apiUrl.isEmpty())restoreSession();
    }

    private void authenticate(String email,String name,String password,boolean register,String url){
        apiUrl=url;getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("apiUrl",url).apply();
        menu.authStatus("ПОДКЛЮЧЕНИЕ К СЕРВЕРУ...");
        try{
            JSONObject body=new JSONObject();body.put("email",email);body.put("password",password);
            if(register)body.put("username",name);
            GameApi.call(apiUrl,register?"/api/auth/register":"/api/auth/login","POST",body,null,null,(result,error)->runOnUiThread(()->{
                if(error!=null){menu.authStatus("ОШИБКА: "+error);return;}
                token=result.optString("token","");username=result.optString("username",name);
                getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("token",token).putString("username",username).apply();
                menu.showHome(username,selectedServerName,1000);refreshData();
            }));
        }catch(Exception e){menu.authStatus("Не удалось подготовить запрос.");}
    }

    private void restoreSession(){
        GameApi.call(apiUrl,"/api/player","GET",null,token,selectedServer,(result,error)->runOnUiThread(()->{
            if(error!=null){
                token="";getSharedPreferences(PREFS,MODE_PRIVATE).edit().remove("token").apply();
                menu.authStatus("Сессия истекла. Войди снова.");menu.showAuthAgain();return;
            }
            username=result.optString("username",username);
            menu.showHome(username,selectedServerName,result.optInt("currency",0));
            loadPlayerResult(result);
            refreshServers();
            loadCatalog();
        }));
    }

    private void refreshData(){refreshServers();loadPlayer();loadCatalog();}
    private void refreshServers(){
        if(apiUrl.isEmpty())return;
        GameApi.call(apiUrl,"/api/servers","GET",null,token,selectedServer,(result,error)->runOnUiThread(()->{
            if(error==null)menu.setServers(result.optJSONArray("servers"));
            else menu.showMessage("Список серверов недоступен: "+error);
        }));
    }
    private void loadCatalog(){
        GameApi.call(apiUrl,"/api/shop/catalog","GET",null,token,selectedServer,(result,error)->runOnUiThread(()->{
            if(error==null)menu.setCatalog(result.optJSONArray("items"));
        }));
    }
    private void loadPlayer(){
        GameApi.call(apiUrl,"/api/player","GET",null,token,selectedServer,(result,error)->runOnUiThread(()->{
            if(error!=null){menu.showMessage("Не удалось загрузить сохранение: "+error);return;}
            loadPlayerResult(result);
        }));
    }
    private void loadPlayerResult(JSONObject result){
        JSONObject state=result.optJSONObject("state");
        selectedSkin=state!=null?state.optString("selectedSkin","default"):"default";
        menu.setPlayer(result.optJSONArray("inventory"),result.optInt("currency",0),selectedServer,selectedServerName,selectedSkin);
        if(state!=null&&game!=null)game.setPlayerPosition((float)state.optDouble("x",0),(float)state.optDouble("z",0));
    }
    private void selectServer(String id,String name){
        selectedServer=id;selectedServerName=name;
        getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("server",id).putString("serverName",name).apply();
        menu.setSelectedServer(id,name);loadPlayer();
    }
    private void purchase(String item){
        try{
            JSONObject body=new JSONObject();body.put("serverId",selectedServer);body.put("itemId",item);
            menu.showMessage("ПОКУПКА...");
            GameApi.call(apiUrl,"/api/shop/buy","POST",body,token,selectedServer,(result,error)->runOnUiThread(()->{
                if(error!=null){menu.showMessage("Покупка не выполнена: "+error);return;}
                menu.showMessage("ПРЕДМЕТ ДОБАВЛЕН В ИНВЕНТАРЬ");loadPlayer();
            }));
        }catch(Exception e){menu.showMessage("Ошибка покупки.");}
    }
    private void equip(String item){
        try{
            JSONObject body=new JSONObject();body.put("serverId",selectedServer);body.put("itemId",item);
            GameApi.call(apiUrl,"/api/player/equip","POST",body,token,selectedServer,(result,error)->runOnUiThread(()->{
                if(error!=null){menu.showMessage("Не удалось надеть предмет: "+error);return;}
                selectedSkin=item;menu.showMessage("КОСМЕТИКА НАДЕТА");loadPlayer();
            }));
        }catch(Exception e){menu.showMessage("Ошибка экипировки.");}
    }
    private void enterWorld(){
        menu.setVisibility(View.GONE);controls.setVisibility(View.VISIBLE);
        ambience.start();
        if(game!=null)game.setPaused(false);
        handler.removeCallbacks(autosave);handler.postDelayed(autosave,30000);
    }
    private void openMenu(){
        if(token.isEmpty())return;
        savePlayer();controls.setVisibility(View.GONE);menu.setVisibility(View.VISIBLE);
        menu.showHome(username,selectedServerName,0);loadPlayer();
        if(game!=null)game.setPaused(true);
    }
    private void savePlayer(){
        if(token.isEmpty()||apiUrl.isEmpty()||game==null)return;
        try{
            JSONObject body=new JSONObject();body.put("serverId",selectedServer);
            body.put("x",game.getPlayerX());body.put("z",game.getPlayerZ());body.put("selectedSkin",selectedSkin);
            GameApi.call(apiUrl,"/api/player/state","POST",body,token,selectedServer,(result,error)->{});
        }catch(Exception ignored){}
    }
    @Override protected void onPause(){savePlayer();ambience.stop();if(game!=null)game.setMove(0,0);handler.removeCallbacks(autosave);super.onPause();}
    @Override protected void onResume(){super.onResume();if(controls!=null&&controls.getVisibility()==View.VISIBLE){ambience.start();handler.postDelayed(autosave,30000);}}
    @Override protected void onDestroy(){ambience.stop();handler.removeCallbacks(autosave);super.onDestroy();}
    @Override public void onBackPressed(){if(menu!=null&&menu.getVisibility()!=View.VISIBLE)openMenu();else super.onBackPressed();}

    private final class ControlOverlay extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private int moveId=-1,lookId=-1;private float moveX,moveY,lastLookX,lastLookY,stickX,stickY,radius;
        ControlOverlay(){super(IslandActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);p.setStrokeWidth(3f);setFocusable(false);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight();radius=Math.min(w,h)*.085f;stickX=radius*1.65f;stickY=h-radius*1.55f;
            p.setColor(0x55303030);p.setStyle(Paint.Style.FILL);c.drawCircle(stickX,stickY,radius,p);
            p.setColor(0x99FFFFFF);p.setStyle(Paint.Style.STROKE);c.drawCircle(stickX,stickY,radius,p);
            p.setStyle(Paint.Style.FILL);p.setColor(0x99FFFFFF);c.drawCircle(stickX+moveX*radius*.55f,stickY+moveY*radius*.55f,radius*.32f,p);
            float bx=w-radius*1.55f,by=h-radius*1.45f;p.setColor(0x66404040);c.drawCircle(bx,by,radius*.68f,p);
            p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(radius*.28f);c.drawText("ПРЫЖОК",bx,by+radius*.09f,p);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            int action=e.getActionMasked(),index=e.getActionIndex(),id=e.getPointerId(index);
            if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
                float x=e.getX(index),y=e.getY(index);if(x<getWidth()*.43f&&moveId==-1)moveId=id;
                else if(x>=getWidth()*.43f&&lookId==-1){lookId=id;lastLookX=x;lastLookY=y;}updateMove(e);return true;
            }
            if(action==MotionEvent.ACTION_MOVE){
                for(int i=0;i<e.getPointerCount();i++){int pid=e.getPointerId(i);float x=e.getX(i),y=e.getY(i);
                    if(pid==lookId){if(game!=null)game.rotateView((x-lastLookX)*.22f,(y-lastLookY)*.18f);lastLookX=x;lastLookY=y;}}
                updateMove(e);return true;
            }
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP||action==MotionEvent.ACTION_CANCEL){
                if(id==moveId){moveId=-1;moveX=moveY=0;if(game!=null)game.setMove(0,0);}
                if(id==lookId)lookId=-1;invalidate();return true;
            }return true;
        }
        private void updateMove(MotionEvent e){
            if(moveId!=-1){int i=e.findPointerIndex(moveId);if(i>=0){float dx=e.getX(i)-stickX,dy=e.getY(i)-stickY,r=Math.max(1,radius);
                float len=(float)Math.sqrt(dx*dx+dy*dy);if(len>r){dx=dx*r/len;dy=dy*r/len;}moveX=dx/r;moveY=dy/r;
                if(game!=null)game.setMove(moveX,moveY);invalidate();}}
        }
    }
}
