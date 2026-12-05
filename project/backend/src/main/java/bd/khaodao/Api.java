package bd.khaodao;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.Principal;
import java.security.SecureRandom;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class Api {
    private final Rescue service;
    Api(Rescue service) { this.service=service; }
    @GetMapping("/health") Map<String,Object> health() { return Map.of("status","ok"); }
    @PostMapping("/register") Object register(@RequestBody Map<String,Object> b) { return service.register(b); }
    @PostMapping("/login") Object login(@RequestBody Map<String,Object> b) { return service.login(b); }
    @PostMapping("/logout") Object logout(@RequestHeader("Authorization") String auth) { service.logout(auth.substring(7)); return Map.of("ok",true); }
    @GetMapping("/me") Object me(Principal p) { return service.userView(service.user(p.getName()), false); }
    @GetMapping("/users") Object users(Principal p) { return service.users(p.getName()); }
    @PostMapping("/users/{username}/{action:verify|reject}") Object review(Principal p,@PathVariable String username,@PathVariable String action) { return service.review(p.getName(),username,action); }
    @GetMapping("/donations") Object donations(Principal p,@RequestParam(defaultValue="0") int mine) { return service.donations(p.getName(),mine==1); }
    @PostMapping("/donations") Object donate(Principal p,@RequestBody Map<String,Object> b) { return service.donate(p.getName(),b); }
    @PutMapping("/donations/{id}") Object edit(Principal p,@PathVariable long id,@RequestBody Map<String,Object> b) { return service.edit(p.getName(),id,b,false); }
    @DeleteMapping("/donations/{id}") Object delete(Principal p,@PathVariable long id) { return service.edit(p.getName(),id,Map.of(),true); }
    @GetMapping("/requests") Object requests(Principal p) { return service.requests(p.getName()); }
    @PostMapping("/requests") Object order(Principal p,@RequestBody Map<String,Object> b) { return service.order(p.getName(),b); }
    @PostMapping("/requests/{id}/{action:accept|pickup|complete|cancel|location}") Object action(Principal p,@PathVariable long id,@PathVariable String action,@RequestBody(required=false) Map<String,Object> b) { return service.action(p.getName(),id,action,b==null?Map.of():b); }
    @GetMapping("/requests/{id}/track") Object track(Principal p,@PathVariable long id) { return service.track(p.getName(),id); }
    @PostMapping("/match") Object match(Principal p) { service.role(service.user(p.getName()),"ADMIN"); return Map.of("allocated",service.match()); }
    @GetMapping("/report") Object report(Principal p) { return service.report(p.getName()); }
}

@Service
class Rescue implements ApplicationRunner {
    final JdbcTemplate db;
    final BCryptPasswordEncoder passwords;
    final ObjectMapper json;
    final String admin, adminPassword;
    Rescue(JdbcTemplate db, BCryptPasswordEncoder passwords, ObjectMapper json,
           @Value("${app.admin.username}") String admin, @Value("${app.admin.password}") String adminPassword) {
        this.db=db; this.passwords=passwords; this.json=json; this.admin=admin; this.adminPassword=adminPassword;
    }
    static ResponseStatusException fail(int status,String msg) { return new ResponseStatusException(HttpStatusCode.valueOf(status),msg); }
    static String text(Map<String,Object> b,String key,int max,boolean required) {
        Object value=b.get(key); String s=value instanceof String ? ((String)value).trim():"";
        if ((required && s.isEmpty()) || s.length()>max) throw fail(400,"Invalid " + key + " (maximum " + max + " characters).");
        return s;
    }
    static double number(Map<String,Object> b,String key,double min,double max) {
        try { double n=Double.parseDouble(String.valueOf(b.get(key))); if (!Double.isFinite(n)||n<min||n>max) throw new IllegalArgumentException(); return n; }
        catch(Exception e) { throw fail(400,"Invalid " + key + ". Expected " + min + " to " + max + "."); }
    }
    static String str(Map<String,Object> b,String k) { return Objects.toString(b.get(k),""); }
    static long id(Map<String,Object> b,String k) { return ((Number)b.get(k)).longValue(); }
    static double num(Map<String,Object> b,String k) { return ((Number)b.get(k)).doubleValue(); }
    static boolean yes(Map<String,Object> b,String k) { return Boolean.TRUE.equals(b.get(k)); }
    Map<String,Object> one(String sql,Object... args) { var rows=db.queryForList(sql,args); if(rows.isEmpty()) throw fail(404,"Record not found."); return rows.get(0); }
    Map<String,Object> user(String username) { return one("SELECT * FROM app_users WHERE username=?",username); }
    public void logout(String token) { db.update("DELETE FROM sessions WHERE token_hash=?",Security.hash(token)); }
    public void cleanup() { db.update("DELETE FROM sessions WHERE expires_at<?",System.currentTimeMillis()); }
    public Object users(String actor) { role(user(actor),"ADMIN"); return db.queryForList("SELECT * FROM app_users ORDER BY username").stream().map(u -> userView(u,true)).toList(); }
    void role(Map<String,Object> u,String... roles) { if(!Arrays.asList(roles).contains(str(u,"role"))) throw fail(403,"Your account cannot perform this action."); }
    void verified(Map<String,Object> u) { if(!yes(u,"verified")||yes(u,"rejected")) throw fail(403,"Your account must be approved by an admin first."); }
    void lock() { db.queryForObject("SELECT id FROM inventory_lock WHERE id=1 FOR UPDATE",Integer.class); }
    @Override public void run(ApplicationArguments args) {
        if(db.queryForObject("SELECT COUNT(*) FROM app_users WHERE role='ADMIN'",Integer.class)>0) return;
        if(adminPassword.length()<12 || adminPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new IllegalStateException("Set ADMIN_PASSWORD to a unique password of 12-72 bytes before starting.");
        if(!admin.matches("[a-zA-Z0-9_.-]{3,40}")) throw new IllegalStateException("Invalid ADMIN_USERNAME");
        db.update("INSERT INTO app_users(username,password_hash,name,role,phone,verified,rejected) VALUES (?,?,?,'ADMIN','',TRUE,FALSE)",admin,passwords.encode(adminPassword),"Administrator");
    }
    Map<String,Object> userView(Map<String,Object> u,boolean proof) {
        var out=new LinkedHashMap<String,Object>();
        for(String k:List.of("username","name","role","phone","address","reason","vehicle","verified","rejected")) out.put(k,u.get(k));
        out.put("regNo",u.get("reg_no"));
        if(proof && u.get("proof")!=null) try { out.put("proof",json.readValue(str(u,"proof"),new TypeReference<Map<String,Object>>(){})); } catch(Exception e) { throw new IllegalStateException(e); }
        return out;
    }
    @Transactional public Object register(Map<String,Object> b) {
        String username=text(b,"username",40,true).toLowerCase(Locale.ROOT), pass=text(b,"password",72,true), r=text(b,"role",20,true);
        if(!username.matches("[a-z0-9_.-]{3,40}")) throw fail(400,"Username must contain 3-40 letters, numbers, dots, underscores or hyphens.");
        if(pass.length()<8 || pass.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw fail(400,"Password must be at least 8 characters and at most 72 bytes.");
        if(!List.of("DONOR","NGO","INDIVIDUAL","RIDER").contains(r)) throw fail(400,"Invalid account role.");
        String phone=text(b,"phone",20,true); if(!phone.matches("(?:\\+?88)?01[3-9][0-9]{8}")) throw fail(400,"Enter a valid Bangladesh mobile number.");
        String proof=null;
        if(b.get("proof") instanceof Map<?,?> p) {
            String url=Objects.toString(p.get("url"),"");
            if(!url.matches("data:(image/(jpeg|png|webp)|video/(mp4|webm));base64,[A-Za-z0-9+/=]+") || url.length()>2_800_000) throw fail(400,"Proof must be an image or MP4/WebM video below 2 MB.");
            String type=url.startsWith("data:image/")?"image":"video";
            try { Base64.getDecoder().decode(url.substring(url.indexOf(',')+1)); proof=json.writeValueAsString(Map.of("type",type,"url",url)); } catch(Exception e) { throw fail(400,"Invalid proof file."); }
        }
        db.update("INSERT INTO app_users(username,password_hash,name,role,phone,reg_no,address,reason,vehicle,proof,verified,rejected) VALUES (?,?,?,?,?,?,?,?,?,?,?,FALSE)",
            username,passwords.encode(pass),text(b,"name",120,true),r,phone,text(b,"regNo",160,r.equals("NGO")),text(b,"address",500,r.equals("INDIVIDUAL")),text(b,"reason",2000,r.equals("INDIVIDUAL")),text(b,"vehicle",40,r.equals("RIDER")),proof,r.equals("DONOR"));
        return Map.of("ok",true);
    }
    private final Map<String,long[]> loginAttempts=new java.util.concurrent.ConcurrentHashMap<>();
    private synchronized void loginBudget(String username) {
        long now=System.currentTimeMillis();
        loginAttempts.entrySet().removeIf(e -> e.getValue()[0]<now-60_000);
        if(loginAttempts.size()>10_000) throw fail(429,"Too many login attempts. Try again in a minute.");
        var attempts=loginAttempts.computeIfAbsent(username,k -> new long[]{now,0});
        if(++attempts[1]>10) throw fail(429,"Too many login attempts. Try again in a minute.");
    }
    @Transactional public Object login(Map<String,Object> b) {
        String username=text(b,"username",40,true).toLowerCase(Locale.ROOT), pass=text(b,"password",72,true);
        loginBudget(username);
        var rows=db.queryForList("SELECT * FROM app_users WHERE username=?",username);
        if(rows.isEmpty() || !passwords.matches(pass,str(rows.get(0),"password_hash"))) throw fail(401,"Incorrect username or password.");
        byte[] bytes=new byte[32]; new SecureRandom().nextBytes(bytes); String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        db.update("INSERT INTO sessions(token_hash,username,expires_at) VALUES (?,?,?)",Security.hash(token),username,System.currentTimeMillis()+86_400_000L);
        var out=userView(rows.get(0),false); out.put("token",token); return out;
    }
    @Transactional public Object review(String actor,String username,String action) {
        role(user(actor),"ADMIN"); var target=user(username); if(str(target,"role").equals("ADMIN")) throw fail(400,"Cannot review an admin.");
        db.update("UPDATE app_users SET verified=?,rejected=? WHERE username=?",action.equals("verify"),action.equals("reject"),username); return Map.of("ok",true);
    }
    Map<String,Object> donationView(Map<String,Object> d) {
        var out=new LinkedHashMap<String,Object>();
        for(String k:List.of("id","donor","name","category","quantity","unit","location","lat","lng")) out.put(k,d.get(k));
        out.put("donorName",str(user(str(d,"donor")),"name")); out.put("expiryAt",d.get("expiry_at"));
        out.put("coversDelivery",d.get("covers_delivery"));
        out.put("originalQty",d.get("total_qty"));
        out.put("status",id(d,"expiry_at")<=System.currentTimeMillis()?"EXPIRED":num(d,"quantity")<=0?"ALLOCATED":"AVAILABLE");
        out.put("urgency",id(d,"expiry_at")-System.currentTimeMillis()<7_200_000?"HIGH":"NORMAL"); return out;
    }
    public Object donations(String actor,boolean mine) {
        var all=db.queryForList("SELECT * FROM donations WHERE deleted=FALSE ORDER BY id");
        return all.stream().filter(d -> mine?str(d,"donor").equals(actor):(num(d,"quantity")>0 && id(d,"expiry_at")>System.currentTimeMillis())).map(this::donationView).toList();
    }
    @Transactional public Object donate(String actor,Map<String,Object> b) {
        var u=user(actor); role(u,"DONOR"); verified(u); lock();
        double qty=number(b,"quantity",0.001,1_000_000), hours=number(b,"expiryHours",0.01,168);
        String unit=text(b,"unit",20,true); if(!List.of("kg","packets","plates","pieces","litres").contains(unit)) throw fail(400,"Invalid unit.");
        db.update("INSERT INTO donations(donor,name,category,quantity,total_qty,unit,location,lat,lng,expiry_at,covers_delivery) VALUES (?,?,?,?,?,?,?,?,?,?,?)",actor,text(b,"name",160,true),text(b,"category",60,true).toLowerCase(Locale.ROOT),qty,qty,unit,text(b,"location",500,true),number(b,"lat",-90,90),number(b,"lng",-180,180),System.currentTimeMillis()+(long)(hours*3_600_000),Boolean.TRUE.equals(b.get("coversDelivery")));
        return donationView(one("SELECT * FROM donations WHERE donor=? ORDER BY id DESC LIMIT 1",actor));
    }
    @Transactional public Object edit(String actor,long donationId,Map<String,Object> b,boolean delete) {
        role(user(actor),"DONOR"); lock(); var d=one("SELECT * FROM donations WHERE id=? AND deleted=FALSE",donationId);
        if(!str(d,"donor").equals(actor)) throw fail(403,"This donation belongs to another donor.");
        if(delete) db.update("UPDATE donations SET deleted=TRUE WHERE id=?",donationId);
        else { double q=number(b,"quantity",0,1_000_000); db.update("UPDATE donations SET quantity=?,total_qty=total_qty+? WHERE id=?",q,q-num(d,"quantity"),donationId); }
        return Map.of("ok",true);
    }
    Map<String,Object> requestView(Map<String,Object> r) {
        var out=new LinkedHashMap<String,Object>();
        for(String k:List.of("id","category","quantity","status","mode","rider","fee")) out.put(k,r.get(k));
        out.put("ngo",r.get("receiver")); out.put("ngoName",user(str(r,"receiver")).get("name"));
        out.put("feePayer",r.get("fee_payer")); out.put("dropLat",r.get("drop_lat")); out.put("dropLng",r.get("drop_lng")); out.put("dropAddress",r.get("drop_address"));
        if(r.get("donation_id")!=null) { var d=one("SELECT * FROM donations WHERE id=?",r.get("donation_id")); out.put("matchedFood",d.get("name")); out.put("donor",d.get("donor")); out.put("donorName",user(str(d,"donor")).get("name")); out.put("pickAddress",d.get("location")); out.put("pickLat",d.get("lat")); out.put("pickLng",d.get("lng")); }
        return out;
    }
    boolean involved(String actor,Map<String,Object> r) {
        if(str(r,"receiver").equals(actor)||str(r,"rider").equals(actor)) return true;
        return r.get("donation_id")!=null && str(one("SELECT * FROM donations WHERE id=?",r.get("donation_id")),"donor").equals(actor);
    }
    public Object requests(String actor) {
        var u=user(actor); String role=str(u,"role");
        return db.queryForList("SELECT * FROM food_requests ORDER BY id").stream().filter(r -> role.equals("ADMIN") || involved(actor,r) || (role.equals("RIDER") && yes(u,"verified") && !yes(u,"rejected") && str(r,"mode").equals("DELIVERY") && str(r,"status").equals("ALLOCATED") && r.get("rider")==null)).map(this::requestView).toList();
    }
    @Transactional public Object order(String actor,Map<String,Object> b) {
        var u=user(actor); role(u,"NGO","INDIVIDUAL"); verified(u); lock(); double q=number(b,"quantity",0.001,1_000_000);
        String mode=text(b,"mode",20,false); if(mode.isEmpty()) mode="PICKUP";
        if(!List.of("PICKUP","DELIVERY").contains(mode)) throw fail(400,"Invalid collection mode.");
        Object donation=null; String cat; String status="PENDING",payer="RECEIVER"; double fee=0;
        Double lat=null,lng=null; String addr="";
        if(mode.equals("DELIVERY")) { lat=number(b,"dropLat",-90,90); lng=number(b,"dropLng",-180,180); addr=text(b,"dropAddress",500,true); }
        if(b.get("donationId")!=null) {
            long did=(long)number(b,"donationId",1,Long.MAX_VALUE); var d=one("SELECT * FROM donations WHERE id=?",did);
            reserve(d,q); donation=did; cat=str(d,"category"); status="ALLOCATED";
            if(mode.equals("DELIVERY")) { fee=Math.round(30+distance(num(d,"lat"),num(d,"lng"),lat,lng)*15); payer=yes(d,"covers_delivery")?"DONOR":"RECEIVER"; }
        } else { if(mode.equals("DELIVERY")) throw fail(400,"Select a donation before requesting delivery."); cat=text(b,"category",60,true).toLowerCase(Locale.ROOT); }
        db.update("INSERT INTO food_requests(receiver,donation_id,category,quantity,status,mode,drop_lat,drop_lng,drop_address,fee,fee_payer) VALUES (?,?,?,?,?,?,?,?,?,?,?)",actor,donation,cat,q,status,mode,lat,lng,addr,fee,payer);
        return requestView(one("SELECT * FROM food_requests WHERE receiver=? ORDER BY id DESC LIMIT 1",actor));
    }
    void reserve(Map<String,Object> d,double q) {
        if(yes(d,"deleted")||id(d,"expiry_at")<=System.currentTimeMillis()||num(d,"quantity")<q) throw fail(409,"This food is expired or the requested quantity is no longer available.");
        db.update("UPDATE donations SET quantity=quantity-? WHERE id=?",q,d.get("id"));
    }
    @Transactional public Object action(String actor,long rid,String action,Map<String,Object> b) {
        lock(); var u=user(actor); var r=one("SELECT * FROM food_requests WHERE id=?",rid); String status=str(r,"status");
        if(action.equals("accept")) {
            role(u,"RIDER"); verified(u);
            if(!str(r,"mode").equals("DELIVERY")||!status.equals("ALLOCATED")||r.get("rider")!=null) throw fail(409,"This delivery is no longer available.");
            db.update("UPDATE food_requests SET rider=? WHERE id=?",actor,rid);
        } else if(action.equals("pickup")||action.equals("location")) {
            role(u,"RIDER"); verified(u); if(!str(r,"rider").equals(actor)) throw fail(403,"You are not the assigned rider.");
            if(action.equals("pickup")) { if(!status.equals("ALLOCATED")) throw fail(409,"Cannot pick up this order."); db.update("UPDATE food_requests SET status='ON_THE_WAY' WHERE id=?",rid); }
            else { if(!status.equals("ON_THE_WAY")) throw fail(409,"Location can only be sent while delivering."); db.update("UPDATE food_requests SET rider_lat=?,rider_lng=? WHERE id=?",number(b,"lat",-90,90),number(b,"lng",-180,180),rid); }
        } else if(action.equals("cancel")) {
            if(!str(r,"receiver").equals(actor) && !str(u,"role").equals("ADMIN")) throw fail(403,"Only the receiver or admin can cancel.");
            if(!List.of("PENDING","ALLOCATED").contains(status)) throw fail(409,"Cannot cancel this order at this stage.");
            if(r.get("donation_id")!=null) db.update("UPDATE donations SET quantity=quantity+? WHERE id=?",r.get("quantity"),r.get("donation_id"));
            db.update("UPDATE food_requests SET status='CANCELLED' WHERE id=?",rid);
        } else if(action.equals("complete")) {
            var d=r.get("donation_id")==null?Map.<String,Object>of():one("SELECT * FROM donations WHERE id=?",r.get("donation_id"));
            if(str(r,"mode").equals("DELIVERY")) { if(!str(r,"rider").equals(actor)) throw fail(403,"Only the assigned rider can complete delivery."); verified(u); if(!status.equals("ON_THE_WAY")) throw fail(409,"Pick up the order first."); }
            else { if(!str(d,"donor").equals(actor)) throw fail(403,"Only the donor can confirm handover."); if(!status.equals("ALLOCATED")) throw fail(409,"Order is not ready for handover."); }
            db.update("UPDATE food_requests SET status='COMPLETED' WHERE id=?",rid);
        }
        return Map.of("ok",true);
    }
    public Object track(String actor,long rid) {
        var r=one("SELECT * FROM food_requests WHERE id=?",rid);
        if(!str(user(actor),"role").equals("ADMIN")&&!involved(actor,r)) throw fail(403,"This order is private.");
        if(r.get("donation_id")==null) throw fail(409,"Waiting for food allocation.");
        var d=one("SELECT * FROM donations WHERE id=?",r.get("donation_id")); var out=requestView(r);
        out.put("food",d.get("name")); out.put("qty",r.get("quantity"));
        out.put("pick",Map.of("lat",d.get("lat"),"lng",d.get("lng"),"address",d.get("location")));
        if(r.get("drop_lat")!=null) out.put("drop",Map.of("lat",r.get("drop_lat"),"lng",r.get("drop_lng"),"address",str(r,"drop_address")));
        if(r.get("rider")!=null) {
            var rider=user(str(r,"rider")); double lat=r.get("rider_lat")==null?num(d,"lat"):num(r,"rider_lat"),lng=r.get("rider_lng")==null?num(d,"lng"):num(r,"rider_lng");
            out.put("rider",Map.of("name",rider.get("name"),"phone",rider.get("phone"),"vehicle",str(rider,"vehicle"),"lat",lat,"lng",lng));
            if(r.get("drop_lat")!=null) out.put("etaMin",Math.max(1,Math.round(distance(lat,lng,num(r,"drop_lat"),num(r,"drop_lng"))/15*60)));
        }
        return out;
    }
    static double distance(double a,double b,double c,double d) { double x=Math.pow(Math.sin(Math.toRadians(c-a)/2),2)+Math.cos(Math.toRadians(a))*Math.cos(Math.toRadians(c))*Math.pow(Math.sin(Math.toRadians(d-b)/2),2); return 6371*2*Math.asin(Math.min(1,Math.sqrt(x))); }
    @Transactional public int match() {
        lock(); int count=0;
        for(var r:db.queryForList("SELECT r.* FROM food_requests r JOIN app_users u ON u.username=r.receiver WHERE r.status='PENDING' AND u.verified=TRUE AND u.rejected=FALSE ORDER BY r.id")) {
            var ds=db.queryForList("SELECT * FROM donations WHERE deleted=FALSE AND category=? AND quantity>=? AND expiry_at>? ORDER BY expiry_at,id LIMIT 1",r.get("category"),r.get("quantity"),System.currentTimeMillis());
            if(!ds.isEmpty()) { var d=ds.get(0); reserve(d,num(r,"quantity")); db.update("UPDATE food_requests SET donation_id=?,status='ALLOCATED' WHERE id=?",d.get("id"),r.get("id")); count++; }
        }
        return count;
    }
    public Object report(String actor) {
        role(user(actor),"ADMIN"); var out=new LinkedHashMap<String,Object>();
        out.put("donations",db.queryForObject("SELECT COUNT(*) FROM donations WHERE deleted=FALSE",Long.class));
        out.put("requests",db.queryForObject("SELECT COUNT(*) FROM food_requests",Long.class));
        out.put("users",db.queryForObject("SELECT COUNT(*) FROM app_users",Long.class));
        out.put("unverified",db.queryForObject("SELECT COUNT(*) FROM app_users WHERE verified=FALSE AND rejected=FALSE",Long.class));
        out.put("allocated",db.queryForObject("SELECT COUNT(*) FROM food_requests WHERE status IN ('ALLOCATED','ON_THE_WAY','COMPLETED')",Long.class));
        out.put("totalQty",db.queryForObject("SELECT COALESCE(SUM(total_qty),0) FROM donations WHERE deleted=FALSE",Double.class));
        out.put("remainingQty",db.queryForObject("SELECT COALESCE(SUM(quantity),0) FROM donations WHERE deleted=FALSE AND expiry_at>?",Double.class,System.currentTimeMillis())); return out;
    }
}

@org.springframework.stereotype.Component
class MatchingSchedule {
    final Rescue rescue;
    MatchingSchedule(Rescue rescue) { this.rescue=rescue; }
    @Scheduled(fixedDelay=30000,initialDelay=30000) public void allocate() { rescue.match(); rescue.cleanup(); }
}
