package com.komaro.island;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

public final class IslandMenu extends FrameLayout {
    public interface Actions {
        void auth(String email,String username,String password,boolean register,String apiUrl);
        void chooseServer(String id,String name);
        void play();
        void buy(String itemId);
        void equip(String itemId);
        void refresh();
    }
    private final Actions actions;
    private final int bg=Color.rgb(13,17,16), panel=Color.rgb(23,29,27), panel2=Color.rgb(31,39,36);
    private final int ink=Color.rgb(224,226,216), muted=Color.rgb(143,153,145), accent=Color.rgb(190,151,82);
    private EditText email,username,password,confirm,apiUrl;
    private TextView status;
    private boolean registerMode=true;
    private String currentPage="HOME", serverName="EUROPE 01", selectedServer="eu-01", playerName="";
    private JSONArray servers=new JSONArray(), inventory=new JSONArray(), catalog=new JSONArray();
    private int currency=1000;
    private String selectedSkin="default";

    public IslandMenu(Context c,Actions a){super(c);actions=a;setBackgroundColor(bg);showAuth();}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(5));
        if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(getContext());t.setText(value);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(bold?Typeface.create("sans-serif-condensed",Typeface.BOLD):Typeface.create("sans-serif",Typeface.NORMAL));
        return t;
    }
    private Button button(String value,Runnable click,boolean primary){
        Button b=new Button(getContext());b.setText(value);b.setTextSize(11);b.setAllCaps(false);
        b.setTextColor(primary?Color.rgb(22,24,21):ink);b.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        b.setBackground(shape(primary?accent:panel2,primary?0:Color.rgb(58,68,61)));
        b.setMinHeight(dp(38));b.setPadding(dp(12),0,dp(12),0);b.setOnClickListener(v->click.run());return b;
    }
    private EditText field(String hint,boolean secret){
        EditText e=new EditText(getContext());e.setSingleLine(true);e.setTextSize(12);e.setTextColor(ink);e.setHintTextColor(muted);
        e.setHint(hint);e.setPadding(dp(10),0,dp(10),0);e.setBackground(shape(panel2,Color.rgb(57,68,61)));
        if(secret)e.setInputType(129);return e;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(getContext());l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(getContext());l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void gap(LinearLayout l,int h){View v=new View(getContext());l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    private void addField(LinearLayout l,EditText e){l.addView(e,new LinearLayout.LayoutParams(-1,dp(38)));gap(l,6);}
    private void status(LinearLayout l,String value){status=text(value,10,accent,false);status.setMinHeight(dp(24));l.addView(status);}
    private void backdrop(){
        View v=new View(getContext()){
            private final Paint p=new Paint(3);
            @Override protected void onDraw(Canvas c){
                float w=getWidth(),h=getHeight();
                p.setShader(new LinearGradient(0,0,w,h,Color.rgb(12,17,15),Color.rgb(25,31,27),Shader.TileMode.CLAMP));
                c.drawRect(0,0,w,h,p);p.setShader(null);
                p.setColor(0x183f5547);p.setStrokeWidth(1f);
                for(int x=0;x<w;x+=dp(22))c.drawLine(x,0,x,h,p);
                for(int y=0;y<h;y+=dp(22))c.drawLine(0,y,w,y,p);
                p.setColor(0x204f6655);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));
                for(int i=0;i<5;i++){
                    Path path=new Path();float inset=dp(24+i*13);
                    path.moveTo(w*.62f-inset,h*.18f);path.cubicTo(w*.93f,h*.08f+inset,w*.86f,h*.75f-inset,w*.54f,h*.82f+inset);
                    c.drawPath(path,p);
                }
                p.setStyle(Paint.Style.FILL);p.setColor(0x18b9a477);
                for(int i=0;i<55;i++){float x=(i*73%997)/997f*w,y=(i*139%991)/991f*h;c.drawCircle(x,y,dp(1),p);}
            }
        };
        addView(v,new FrameLayout.LayoutParams(-1,-1));
    }
    private void scroll(View child){
        removeAllViews();backdrop();ScrollView s=new ScrollView(getContext());s.setFillViewport(true);
        s.addView(child);addView(s,new FrameLayout.LayoutParams(-1,-1));
    }
    public void showAuth(){
        LinearLayout outer=column();outer.setPadding(dp(18),dp(10),dp(18),dp(12));
        TextView brand=text("K / KOMARO ISLAND",15,accent,true);outer.addView(brand);
        gap(outer,8);outer.addView(text("ТВОЙ ОСТРОВ. ТВОЯ ИСТОРИЯ.",19,ink,true));
        outer.addView(text("Войди или создай аккаунт, чтобы сохранять прогресс на сервере.",10,muted,false));gap(outer,12);
        LinearLayout form=column();form.setPadding(dp(12),dp(10),dp(12),dp(10));form.setBackground(shape(panel,Color.rgb(49,59,53)));
        form.addView(text(registerMode?"СОЗДАТЬ АККАУНТ":"ВОЙТИ В АККАУНТ",13,ink,true));gap(form,7);
        apiUrl=field("API адрес сервера (https://...)",false);addField(form,apiUrl);
        email=field("Электронная почта",false);email.setInputType(33);addField(form,email);
        username=field("Игровое имя (3–18 символов)",false);
        if(registerMode)addField(form,username);
        password=field("Пароль (минимум 10 символов)",true);addField(form,password);
        confirm=field("Повтори пароль",true);if(registerMode)addField(form,confirm);
        form.addView(button(registerMode?"ЗАРЕГИСТРИРОВАТЬСЯ":"ВОЙТИ",()->submitAuth(),true),new LinearLayout.LayoutParams(-1,dp(40)));
        gap(form,4);
        form.addView(button(registerMode?"Уже есть аккаунт? Войти":"Нет аккаунта? Регистрация",()->{registerMode=!registerMode;showAuth();},false),new LinearLayout.LayoutParams(-1,dp(36)));
        gap(form,4);status(form,"Аккаунт и инвентарь будут храниться на выбранном сервере.");
        outer.addView(form,new LinearLayout.LayoutParams(-1,-2));gap(outer,6);
        outer.addView(text("КОСМЕТИКА ПОКУПАЕТСЯ ЗА ИГРОВУЮ ВАЛЮТУ. РЕАЛЬНЫЕ ПЛАТЕЖИ НЕ ПОДКЛЮЧЕНЫ.",8,muted,false));
        scroll(outer);
    }
    private void submitAuth(){
        String em=email.getText().toString().trim(), un=username.getText().toString().trim(), pw=password.getText().toString();
        String url=apiUrl.getText().toString().trim();
        if(url.isEmpty()){status.setText("Сначала укажи адрес работающего API-сервера.");return;}
        if(registerMode&&!pw.equals(confirm.getText().toString())){status.setText("Пароли не совпадают.");return;}
        actions.auth(em,un,pw,registerMode,url);
    }
    public void authStatus(String value){if(status!=null)status.setText(value);}
    public void showHome(String name,String server,int coins){
        playerName=name;serverName=server;currency=coins;currentPage="HOME";shell();
    }
    private void shell(){
        removeAllViews();backdrop();LinearLayout root=row();root.setBackgroundColor(Color.TRANSPARENT);
        LinearLayout nav=column();nav.setPadding(dp(7),dp(9),dp(7),dp(8));nav.setBackgroundColor(Color.rgb(17,22,20));
        nav.setGravity(Gravity.TOP);nav.addView(text("K/",17,accent,true));gap(nav,10);
        navButton(nav,"PLAY","HOME");navButton(nav,"SERVERS","SERVERS");navButton(nav,"INVENTORY","INVENTORY");navButton(nav,"STORE","STORE");
        nav.addView(new View(getContext()),new LinearLayout.LayoutParams(1,0,1));
        nav.addView(text("BUILD 0.2",8,muted,false));
        root.addView(nav,new LinearLayout.LayoutParams(dp(94),-1));
        LinearLayout content=column();content.setPadding(dp(12),dp(8),dp(12),dp(8));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-1,1);root.addView(content,cp);
        LinearLayout top=row();top.addView(text("KOMARO / "+currentPage,12,ink,true),new LinearLayout.LayoutParams(0,dp(26),1));
        top.addView(text(playerName+"   •   "+currency+" ◈",9,accent,true));content.addView(top);
        View line=new View(getContext());line.setBackgroundColor(Color.rgb(53,63,57));content.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));gap(content,8);
        if(currentPage.equals("HOME"))home(content);
        else if(currentPage.equals("SERVERS"))serverPage(content);
        else if(currentPage.equals("INVENTORY"))inventoryPage(content);
        else if(currentPage.equals("STORE"))storePage(content);
        else settingsPage(content);
        addView(root,new FrameLayout.LayoutParams(-1,-1));
    }
    private void navButton(LinearLayout nav,String label,String page){
        Button b=button(label,()->{currentPage=page;shell();},false);b.setTextSize(9);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(34));p.bottomMargin=dp(5);nav.addView(b,p);
    }
    private void home(LinearLayout c){
        c.addView(text("WELCOME BACK, "+playerName.toUpperCase(),18,ink,true));gap(c,3);
        c.addView(text("ОСТРОВ ЖДЁТ. ПРОВЕРЬ СЕРВЕР И ПРОДОЛЖАЙ СВОЮ ИСТОРИЮ.",9,muted,false));gap(c,12);
        LinearLayout card=column();card.setPadding(dp(10),dp(9),dp(10),dp(9));card.setBackground(shape(panel,Color.rgb(53,65,57)));
        card.addView(text("SELECTED WORLD",9,muted,true));gap(card,4);
        card.addView(text(serverName,16,ink,true));card.addView(text("Сохранение персонажа и косметики привязано к серверу.",9,muted,false));gap(card,8);
        card.addView(button("ВЫБРАТЬ СЕРВЕР",()->{currentPage="SERVERS";actions.refresh();shell();},false));
        c.addView(card);gap(c,10);
        c.addView(button("ВОЙТИ В МИР",()->actions.play(),true),new LinearLayout.LayoutParams(-1,dp(42)));
        gap(c,5);c.addView(text("2300 × 2300 • SURVIVAL WORLD • MOBILE",8,muted,false));
    }
    private void serverPage(LinearLayout c){
        c.addView(text("SERVER BROWSER",17,ink,true));c.addView(text("Выбери мир. Прогресс хранится отдельно на каждом сервере.",9,muted,false));gap(c,8);
        if(servers.length()==0)c.addView(text("Нет данных серверов. Проверь подключение к API.",10,accent,false));
        for(int i=0;i<servers.length();i++){
            JSONObject s=servers.optJSONObject(i);if(s==null)continue;String id=s.optString("id"),name=s.optString("name"),region=s.optString("region");
            LinearLayout card=row();card.setPadding(dp(8),dp(5),dp(8),dp(5));card.setBackground(shape(panel,Color.rgb(53,65,57)));
            LinearLayout info=column();info.addView(text(name,11,ink,true));info.addView(text(region+"  •  "+s.optString("status","UNKNOWN"),8,muted,false));
            card.addView(info,new LinearLayout.LayoutParams(0,dp(40),1));
            card.addView(button(id.equals(selectedServer)?"ВЫБРАН":"ВЫБРАТЬ",()->actions.chooseServer(id,name),id.equals(selectedServer)));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(6);c.addView(card,p);
        }
        c.addView(button("ОБНОВИТЬ СПИСОК",()->actions.refresh(),false));
    }
    public void setServers(JSONArray list){servers=list==null?new JSONArray():list;if(currentPage.equals("SERVERS"))shell();}
    public void setPlayer(JSONArray items,int coins,String serverId,String serverLabel,String skin){
        inventory=items==null?new JSONArray():items;currency=coins;selectedServer=serverId;serverName=serverLabel;selectedSkin=skin==null?"default":skin;
        if(currentPage.equals("INVENTORY")||currentPage.equals("STORE")||currentPage.equals("HOME"))shell();
    }
    private void inventoryPage(LinearLayout c){
        c.addView(text("YOUR INVENTORY",17,ink,true));c.addView(text("Косметические предметы аккаунта на этом сервере.",9,muted,false));gap(c,8);
        if(inventory.length()==0)c.addView(text("Инвентарь пуст.",10,muted,false));
        for(int i=0;i<inventory.length();i++){
            String id=inventory.optString(i);LinearLayout card=row();card.setPadding(dp(8),dp(5),dp(8),dp(5));card.setBackground(shape(panel,Color.rgb(53,65,57)));
            TextView label=text(id.toUpperCase().replace('_',' '),10,ink,true);card.addView(label,new LinearLayout.LayoutParams(0,dp(32),1));
            card.addView(button(id.equals(selectedSkin)?"НАДЕТО":"НАДЕТЬ",()->{if(!id.equals(selectedSkin))actions.equip(id);},!id.equals(selectedSkin)));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(5);c.addView(card,p);
        }
        c.addView(button("ОТКРЫТЬ МАГАЗИН",()->{currentPage="STORE";actions.refresh();shell();},true));
    }
    private void storePage(LinearLayout c){
        c.addView(text("FIELD STORE",17,ink,true));c.addView(text("Косметика за внутриигровую валюту. Покупки сохраняются на сервере.",9,muted,false));gap(c,8);
        if(catalog.length()==0)c.addView(text("Каталог загружается или сервер недоступен.",9,muted,false));
        for(int i=0;i<catalog.length();i++){
            JSONObject item=catalog.optJSONObject(i);if(item==null)continue;
            String id=item.optString("id");boolean owned=contains(inventory,id);int price=item.optInt("price");
            LinearLayout card=row();card.setPadding(dp(8),dp(5),dp(8),dp(5));card.setBackground(shape(panel,Color.rgb(53,65,57)));
            LinearLayout info=column();info.addView(text(item.optString("name"),10,ink,true));info.addView(text(item.optString("description")+"  •  "+price+" ◈",8,muted,false));
            card.addView(info,new LinearLayout.LayoutParams(0,dp(38),1));
            card.addView(button(owned?"ЕСТЬ":price+" ◈",()->{if(!owned)actions.buy(id);},!owned));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(5);c.addView(card,p);
        }
    }
    private boolean contains(JSONArray a,String id){for(int i=0;i<a.length();i++)if(id.equals(a.optString(i)))return true;return false;}
    private void settingsPage(LinearLayout c){c.addView(text("SETTINGS",17,ink,true));c.addView(text("API endpoint задаётся на экране входа. Для смены сервера выйди из аккаунта.",9,muted,false));}
    public void setCatalog(JSONArray list){catalog=list==null?new JSONArray():list;if(currentPage.equals("STORE"))shell();}
    public void setSelectedServer(String id,String name){selectedServer=id;serverName=name;currentPage="SERVERS";shell();}
    public void showMessage(String message){if(status!=null)status.setText(message);else Toast.makeText(getContext(),message,Toast.LENGTH_SHORT).show();}
    public void showAuthAgain(){registerMode=false;showAuth();}
}
