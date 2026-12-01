import com.sun.net.httpserver.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Deliberately vulnerable synthetic lab. Loopback only, no real accounts or data. */
public class LocalPolicyLab {
    static final Map<String,String> sessions=new ConcurrentHashMap<>();
    static final Map<String,String> passwords=Map.of("lab_a","fixture-a-only","lab_b","fixture-b-only","lab_admin","fixture-admin-only");
    public static void main(String[] args)throws Exception{
        if(args.length!=1||!Set.of("vulnerable","fixed").contains(args[0]))throw new IllegalArgumentException("Use vulnerable or fixed");
        boolean fixed=args[0].equals("fixed");var server=HttpServer.create(new InetSocketAddress("127.0.0.1",8091),0);
        server.createContext("/",x->{try{handle(x,fixed);}finally{x.close();}});server.start();System.out.println("Synthetic lab http://127.0.0.1:8091 mode="+args[0]);
    }
    static void handle(HttpExchange x,boolean fixed)throws java.io.IOException{
        String path=x.getRequestURI().getPath(),method=x.getRequestMethod(),sid=null;String cookie=x.getRequestHeaders().getFirst("Cookie");
        if(cookie!=null)for(String part:cookie.split(";")){String c=part.strip();if(c.startsWith("LABSID="))sid=c.substring(7);}
        String actor=sid==null?null:sessions.get(sid);
        if(path.equals("/login")&&method.equals("POST")){
            Map<String,String> form=new HashMap<>();for(String pair:new String(x.getRequestBody().readNBytes(4096),StandardCharsets.UTF_8).split("&")){String[] kv=pair.split("=",2);if(kv.length==2)form.put(URLDecoder.decode(kv[0],StandardCharsets.UTF_8),URLDecoder.decode(kv[1],StandardCharsets.UTF_8));}
            String user=form.getOrDefault("id","");if(!passwords.containsKey(user)||!Objects.equals(passwords.get(user),form.get("pw"))){send(x,401,"{}");return;}
            if(sessions.size()>10000)sessions.clear();String id=UUID.randomUUID().toString();sessions.put(id,user);x.getResponseHeaders().add("Set-Cookie","LABSID="+id+"; Path=/; HttpOnly; SameSite=Strict");send(x,200,"{\"result\":\"success\",\"id\":\""+user+"\",\"role\":\"ROLE_"+(user.equals("lab_admin")?"ADMIN":"USER")+"\"}");return;
        }
        if(path.equals("/logout")&&method.equals("POST")){
            if(actor==null){send(x,401,"{}");return;}if(fixed)sessions.remove(sid);x.getResponseHeaders().add("Set-Cookie","LABSID=; Path=/; Max-Age=0; HttpOnly");send(x,200,"{\"result\":\"logout\"}");return;
        }
        if(!method.equals("GET")){send(x,405,"{}");return;}
        switch(path){
            case "/private/profile" -> {if(fixed&&actor==null)send(x,401,"{}");else send(x,200,"{\"data\":\"SYNTHETIC_PRIVATE_PROFILE\"}");}
            case "/records/fixture-b" -> {if(actor==null)send(x,401,"{}");else if(fixed&&!actor.equals("lab_b"))send(x,403,"{}");else send(x,200,"{\"data\":\"SYNTHETIC_OWNER_B_RECORD\"}");}
            case "/admin/fixture" -> {if(actor==null)send(x,401,"{}");else if(fixed&&!actor.equals("lab_admin"))send(x,403,"{}");else send(x,200,"{\"data\":\"SYNTHETIC_ADMIN_RECORD\"}");}
            case "/session/profile" -> {if(actor==null)send(x,401,"{}");else send(x,200,"{\"data\":\"SYNTHETIC_SESSION_PROFILE\"}");}
            default -> send(x,404,"{}");
        }
    }
    static void send(HttpExchange x,int status,String body)throws java.io.IOException{byte[] b=body.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json;charset=UTF-8");x.sendResponseHeaders(status,b.length);x.getResponseBody().write(b);}
}
