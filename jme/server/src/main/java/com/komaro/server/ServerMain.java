package com.komaro.server;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.Executors;

public final class ServerMain {
    private static final Gson GSON = new Gson();
    private static final SecureRandom RNG = new SecureRandom();
    private static final String DB = System.getenv().getOrDefault("KOMARO_DB", "data/komaro.db");
    private static Connection db;

    public static void main(String[] args) throws Exception {
        File parent = new File(DB).getParentFile();
        if (parent != null) parent.mkdirs();
        db = DriverManager.getConnection("jdbc:sqlite:" + DB);
        initDb();
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        route(server, "/health", "GET", x -> Map.of("status", "ok", "service", "KOMARO ISLAND"));
        route(server, "/api/servers", "GET", x -> servers());
        route(server, "/api/auth/register", "POST", x -> register(x));
        route(server, "/api/auth/login", "POST", x -> login(x));
        route(server, "/api/player", "GET", x -> player(x));
        route(server, "/api/player/state", "POST", x -> saveState(x));
        route(server, "/api/player/equip", "POST", x -> equip(x));
        route(server, "/api/shop/catalog", "GET", x -> catalog());
        route(server, "/api/shop/buy", "POST", x -> buy(x));
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("KOMARO API listening on " + port);
    }

    private interface Handler { Object handle(HttpExchange x) throws Exception; }
    private static void route(HttpServer server, String path, String method, Handler handler) {
        server.createContext(path, x -> {
            try {
                if (!x.getRequestMethod().equals(method)) { send(x, 405, Map.of("error","method_not_allowed")); return; }
                Object result; synchronized(db) { result = handler.handle(x); }
                send(x, 200, result);
            } catch (ApiError e) { send(x, e.code, Map.of("error",e.getMessage())); }
            catch (Exception e) { e.printStackTrace(); send(x, 500, Map.of("error","internal_error")); }
        });
    }
    private static synchronized void initDb() throws SQLException {
        try (Statement s=db.createStatement()) {
            s.execute("PRAGMA journal_mode=WAL");
            s.execute("CREATE TABLE IF NOT EXISTS users(id INTEGER PRIMARY KEY AUTOINCREMENT,email TEXT UNIQUE NOT NULL,username TEXT UNIQUE NOT NULL,password_hash TEXT NOT NULL,created_at INTEGER NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS sessions(token TEXT PRIMARY KEY,user_id INTEGER NOT NULL,created_at INTEGER NOT NULL,FOREIGN KEY(user_id) REFERENCES users(id))");
            s.execute("CREATE TABLE IF NOT EXISTS wallet(user_id INTEGER NOT NULL,server_id TEXT NOT NULL,currency INTEGER NOT NULL DEFAULT 1000,PRIMARY KEY(user_id,server_id))");
            s.execute("CREATE TABLE IF NOT EXISTS servers(id TEXT PRIMARY KEY,name TEXT NOT NULL,region TEXT NOT NULL,capacity INTEGER NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS player_state(user_id INTEGER NOT NULL,server_id TEXT NOT NULL,x REAL NOT NULL DEFAULT 0,z REAL NOT NULL DEFAULT 0,selected_skin TEXT NOT NULL DEFAULT 'default',PRIMARY KEY(user_id,server_id))");
            s.execute("CREATE TABLE IF NOT EXISTS inventory(user_id INTEGER NOT NULL,server_id TEXT NOT NULL,item_id TEXT NOT NULL,PRIMARY KEY(user_id,server_id,item_id))");
        }
        try (PreparedStatement p=db.prepareStatement("INSERT OR IGNORE INTO servers(id,name,region,capacity) VALUES(?,?,?,?)")) {
            String[][] rows={{"eu-01","EUROPE 01","EU • Amsterdam","80"},{"eu-02","EUROPE 02","EU • Frankfurt","80"},{"na-01","NORTH AMERICA 01","NA • East","80"}};
            for(String[] row:rows){p.setString(1,row[0]);p.setString(2,row[1]);p.setString(3,row[2]);p.setInt(4,Integer.parseInt(row[3]));p.addBatch();}
            p.executeBatch();
        }
    }
    private static Object register(HttpExchange x) throws Exception {
        JsonObject b=body(x); String email=lower(b,"email"), username=trim(b,"username"), password=str(b,"password");
        if(!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new ApiError(400,"invalid_email");
        if(username.length()<3||username.length()>18||!username.matches("[A-Za-z0-9_]+")) throw new ApiError(400,"invalid_username");
        if(password.length()<10||password.length()>72) throw new ApiError(400,"password_must_be_10_to_72_chars");
        String hash=hashPassword(password);
        try(PreparedStatement p=db.prepareStatement("INSERT INTO users(email,username,password_hash,created_at) VALUES(?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){
            p.setString(1,email);p.setString(2,username);p.setString(3,hash);p.setLong(4,System.currentTimeMillis());p.executeUpdate();
            try(ResultSet rs=p.getGeneratedKeys()){rs.next();long id=rs.getLong(1);seedInventory(id);return authResult(id,username);}
        }catch(SQLException e){if(e.getMessage()!=null&&e.getMessage().contains("UNIQUE"))throw new ApiError(409,"email_or_username_taken");throw e;}
    }
    private static Object login(HttpExchange x) throws Exception {
        JsonObject b=body(x);String email=lower(b,"email"),password=str(b,"password");
        try(PreparedStatement p=db.prepareStatement("SELECT id,username,password_hash FROM users WHERE email=?")) {
            p.setString(1,email);try(ResultSet rs=p.executeQuery()){if(!rs.next()||!verifyPassword(password,rs.getString(3)))throw new ApiError(401,"invalid_credentials");return authResult(rs.getLong(1),rs.getString(2));}
        }
    }
    private static Map<String,Object> authResult(long user,String name)throws SQLException{
        byte[] bytes=new byte[32];RNG.nextBytes(bytes);String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        try(PreparedStatement p=db.prepareStatement("INSERT INTO sessions(token,user_id,created_at) VALUES(?,?,?)")){p.setString(1,token);p.setLong(2,user);p.setLong(3,System.currentTimeMillis());p.executeUpdate();}
        return Map.of("token",token,"username",name,"userId",user);
    }
    private static void seedInventory(long user)throws SQLException{
        try(PreparedStatement p=db.prepareStatement("INSERT OR IGNORE INTO inventory(user_id,server_id,item_id) VALUES(?,?,?)")){p.setLong(1,user);p.setString(2,"eu-01");p.setString(3,"default");p.executeUpdate();}
        try(PreparedStatement p=db.prepareStatement("INSERT OR IGNORE INTO player_state(user_id,server_id,x,z,selected_skin) VALUES(?,?,0,0,'default')")){p.setLong(1,user);p.setString(2,"eu-01");p.executeUpdate();}
        try(PreparedStatement p=db.prepareStatement("INSERT OR IGNORE INTO wallet(user_id,server_id,currency) VALUES(?,? ,1000)")){p.setLong(1,user);p.setString(2,"eu-01");p.executeUpdate();}
    }
    private static Object servers()throws SQLException{
        List<Map<String,Object>> list=new ArrayList<>();
        try(PreparedStatement p=db.prepareStatement("SELECT id,name,region,capacity FROM servers ORDER BY id");ResultSet r=p.executeQuery()){
            while(r.next())list.add(Map.of("id",r.getString(1),"name",r.getString(2),"region",r.getString(3),"capacity",r.getInt(4),"status","PROFILE READY"));
        }
        return Map.of("servers",list);
    }
    private static Object player(HttpExchange x)throws Exception{
        long user=auth(x);String server=serverId(x);
        ensurePlayerShard(user,server);
        Map<String,Object> state=Map.of("x",0,"z",0,"selectedSkin","default");
        try(PreparedStatement p=db.prepareStatement("SELECT x,z,selected_skin FROM player_state WHERE user_id=? AND server_id=?")){
            p.setLong(1,user);p.setString(2,server);try(ResultSet r=p.executeQuery()){if(r.next())state=Map.of("x",r.getDouble(1),"z",r.getDouble(2),"selectedSkin",r.getString(3));}
        }
        List<String> items=new ArrayList<>();
        try(PreparedStatement p=db.prepareStatement("SELECT item_id FROM inventory WHERE user_id=? AND server_id=? ORDER BY item_id")){
            p.setLong(1,user);p.setString(2,server);try(ResultSet r=p.executeQuery()){while(r.next())items.add(r.getString(1));}
        }
        return Map.of("username",username(user),"currency",currency(user,server),"state",state,"inventory",items);
    }
    private static Object saveState(HttpExchange x)throws Exception{
        long user=auth(x);JsonObject b=body(x);String server=str(b,"serverId");
        requireServer(server);ensurePlayerShard(user,server);
        double px=number(b,"x"),pz=number(b,"z");
        if(Math.abs(px)>1200||Math.abs(pz)>1200)throw new ApiError(400,"position_out_of_bounds");
        String skin=trim(b,"selectedSkin");
        if(!owns(user,server,skin))throw new ApiError(403,"skin_not_owned");
        try(PreparedStatement p=db.prepareStatement("INSERT INTO player_state(user_id,server_id,x,z,selected_skin) VALUES(?,?,?,?,?) ON CONFLICT(user_id,server_id) DO UPDATE SET x=excluded.x,z=excluded.z,selected_skin=excluded.selected_skin")){
            p.setLong(1,user);p.setString(2,server);p.setDouble(3,px);p.setDouble(4,pz);p.setString(5,skin);p.executeUpdate();
        }
        return Map.of("saved",true);
    }
    private static Object equip(HttpExchange x)throws Exception{
        long user=auth(x);JsonObject b=body(x);String server=str(b,"serverId"),item=str(b,"itemId");
        requireServer(server);ensurePlayerShard(user,server);
        if(!owns(user,server,item))throw new ApiError(403,"skin_not_owned");
        try(PreparedStatement p=db.prepareStatement("UPDATE player_state SET selected_skin=? WHERE user_id=? AND server_id=?")){
            p.setString(1,item);p.setLong(2,user);p.setString(3,server);p.executeUpdate();
        }
        return Map.of("equipped",true,"selectedSkin",item);
    }
    private static Object catalog(){
        return Map.of("items",List.of(
            Map.of("id","default","name","FIELD STANDARD","description","Стартовый комплект","price",0),
            Map.of("id","moss","name","MOSS RUNNER","description","Камуфляж в лесных тонах","price",250),
            Map.of("id","ash","name","ASHEN","description","Пепельно-серый стиль","price",400),
            Map.of("id","rusted","name","RUSTED METAL","description","Потёртый индустриальный стиль","price",650),
            Map.of("id","arctic","name","FROSTLINE","description","Холодная светлая расцветка","price",900)
        ));
    }
    private static Object buy(HttpExchange x)throws Exception{
        long user=auth(x);JsonObject b=body(x);String server=str(b,"serverId"),item=str(b,"itemId");requireServer(server);ensurePlayerShard(user,server);
        Map<String,Integer> prices=Map.of("moss",250,"ash",400,"rusted",650,"arctic",900);
        Integer price=prices.get(item);if(price==null)throw new ApiError(404,"item_not_found");
        if(owns(user,server,item))throw new ApiError(409,"already_owned");
        try(PreparedStatement p=db.prepareStatement("SELECT currency FROM wallet WHERE user_id=? AND server_id=?")){
            // Wallet table is initialized lazily below.
            p.setLong(1,user);p.setString(2,server);try(ResultSet r=p.executeQuery()){if(!r.next()||r.getInt(1)<price)throw new ApiError(400,"not_enough_currency");}
        }
        db.setAutoCommit(false);
        try(PreparedStatement p=db.prepareStatement("UPDATE wallet SET currency=currency-? WHERE user_id=? AND server_id=?");
            PreparedStatement q=db.prepareStatement("INSERT INTO inventory(user_id,server_id,item_id) VALUES(?,?,?)")){
            p.setInt(1,price);p.setLong(2,user);p.setString(3,server);p.executeUpdate();
            q.setLong(1,user);q.setString(2,server);q.setString(3,item);q.executeUpdate();db.commit();
        }catch(Exception e){db.rollback();throw e;}finally{db.setAutoCommit(true);}
        return Map.of("purchased",true,"currency",currency(user,server));
    }
    private static void ensurePlayerShard(long user,String server)throws SQLException{
        try(PreparedStatement p=db.prepareStatement("INSERT OR IGNORE INTO player_state(user_id,server_id,x,z,selected_skin) VALUES(?,?,0,0,'default')")){p.setLong(1,user);p.setString(2,server);p.executeUpdate();}
        try(PreparedStatement p=db.prepareStatement("INSERT OR IGNORE INTO inventory(user_id,server_id,item_id) VALUES(?,?, 'default')")){p.setLong(1,user);p.setString(2,server);p.executeUpdate();}
        try(PreparedStatement p=db.prepareStatement("INSERT OR IGNORE INTO wallet(user_id,server_id,currency) VALUES(?,?,1000)")){p.setLong(1,user);p.setString(2,server);p.executeUpdate();}
    }
    private static int currency(long user,String server)throws SQLException{
        try(PreparedStatement p=db.prepareStatement("SELECT currency FROM wallet WHERE user_id=? AND server_id=?")){p.setLong(1,user);p.setString(2,server);try(ResultSet r=p.executeQuery()){return r.next()?r.getInt(1):1000;}}
    }
    private static void requireServer(String id)throws SQLException{try(PreparedStatement p=db.prepareStatement("SELECT id FROM servers WHERE id=?")){p.setString(1,id);try(ResultSet r=p.executeQuery()){if(!r.next())throw new ApiError(404,"server_not_found");}}}
    private static boolean owns(long user,String server,String item)throws SQLException{try(PreparedStatement p=db.prepareStatement("SELECT 1 FROM inventory WHERE user_id=? AND server_id=? AND item_id=?")){p.setLong(1,user);p.setString(2,server);p.setString(3,item);try(ResultSet r=p.executeQuery()){return r.next();}}}
    private static long auth(HttpExchange x)throws Exception{
        String h=x.getRequestHeaders().getFirst("Authorization");if(h==null||!h.startsWith("Bearer "))throw new ApiError(401,"auth_required");
        try(PreparedStatement p=db.prepareStatement("SELECT user_id FROM sessions WHERE token=?")){p.setString(1,h.substring(7));try(ResultSet r=p.executeQuery()){if(!r.next())throw new ApiError(401,"invalid_session");return r.getLong(1);}}
    }
    private static String serverId(HttpExchange x)throws SQLException{
        String id=x.getRequestHeaders().getFirst("X-KOMARO-SERVER");
        if(id==null||id.isBlank())id="eu-01";requireServer(id);return id;
    }
    private static String username(long id)throws SQLException{try(PreparedStatement p=db.prepareStatement("SELECT username FROM users WHERE id=?")){p.setLong(1,id);try(ResultSet r=p.executeQuery()){return r.next()?r.getString(1):"";}}}
    private static JsonObject body(HttpExchange x)throws IOException{return JsonParser.parseString(new String(x.getRequestBody().readAllBytes(),StandardCharsets.UTF_8)).getAsJsonObject();}
    private static String str(JsonObject b,String k){return b.has(k)&&!b.get(k).isJsonNull()?b.get(k).getAsString():"";}
    private static String trim(JsonObject b,String k){return str(b,k).trim();}
    private static String lower(JsonObject b,String k){return trim(b,k).toLowerCase(Locale.ROOT);}
    private static double number(JsonObject b,String k){try{return b.get(k).getAsDouble();}catch(Exception e){throw new ApiError(400,"invalid_"+k);}}
    private static String hashPassword(String password)throws Exception{
        byte[] salt=new byte[16];RNG.nextBytes(salt);PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),salt,210000,256);
        byte[] hash=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();spec.clearPassword();
        return Base64.getEncoder().encodeToString(salt)+":"+Base64.getEncoder().encodeToString(hash);
    }
    private static boolean verifyPassword(String password,String stored)throws Exception{
        String[] parts=stored.split(":");byte[] salt=Base64.getDecoder().decode(parts[0]),expected=Base64.getDecoder().decode(parts[1]);
        PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),salt,210000,expected.length*8);
        byte[] actual=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();spec.clearPassword();
        return MessageDigest.isEqual(expected,actual);
    }
    private static void send(HttpExchange x,int code,Object obj)throws IOException{
        byte[] bytes=GSON.toJson(obj).getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");
        x.getResponseHeaders().set("Cache-Control","no-store");x.sendResponseHeaders(code,bytes.length);try(OutputStream o=x.getResponseBody()){o.write(bytes);}
    }
    private static final class ApiError extends RuntimeException{final int code;ApiError(int c,String m){super(m);code=c;}}
}
