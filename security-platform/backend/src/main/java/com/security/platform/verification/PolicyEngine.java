package com.security.platform.verification;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.Flow;
import java.nio.ByteBuffer;

/** Read-only policy checks against one explicitly configured loopback lab. No redirects, raw secrets or bodies in evidence. */
public final class PolicyEngine {
    public record Actor(String alias,String username,String passwordEnv,String identityMarker,String roleMarker) {}
    public record Scenario(String id,String title,String kind,String actor,String controlActor,String path,String marker,
                           String cwe,String location,String recommendation) {}
    public record Evidence(String step,String actor,String method,String endpoint,Integer status,Boolean markerMatched,
                           boolean recognizedDenial,long durationMillis,String note) {}
    public record Check(String id,String title,String kind,String cwe,String location,String recommendation,
                        String status,String reason,List<Evidence> evidence) {}
    public record Plan(String targetId,URI base,String loginPath,String logoutPath,String userField,String passwordField,
                       String loginMarker,String logoutMarker,String logoutRedirect,List<String> denyPaths,Map<String,Actor> actors,List<Scenario> scenarios,String fingerprint) {}
    private record Reply(int status,String body,String redirect,long ms) {}
    private record Session(HttpClient client,CookieManager cookies) {}
    private static final int MAX_BODY=1024*1024;
    public static Plan load(byte[] bytes) throws IOException {
        if(new String(bytes,StandardCharsets.UTF_8).contains("REPLACE_WITH_"))throw new IllegalArgumentException("Replace all sample placeholders with synthetic lab data first");
        if(bytes.length>65536)throw new IllegalArgumentException("Scenario config exceeds 64 KiB");
        Properties p=new Properties();p.load(new StringReader(new String(bytes,StandardCharsets.UTF_8)));
        URI base=URI.create(req(p,"base"));
        if(!"http".equals(base.getScheme())||!"127.0.0.1".equals(base.getHost())||base.getPort()<1024||base.getPort()==8080||base.getPort()==5173||base.getRawUserInfo()!=null||base.getRawQuery()!=null||base.getRawFragment()!=null||!(base.getPath().isEmpty()||base.getPath().equals("/")))throw new IllegalArgumentException("Only explicit HTTP 127.0.0.1 lab port (not platform ports) is allowed");
        Map<String,Actor> actors=new LinkedHashMap<>();Set<String> usernames=new HashSet<>();Set<String> identities=new HashSet<>();
        for(String a:csv(req(p,"actors"))){id(a);String k="actor."+a+".";Actor actor=new Actor(a,req(p,k+"username"),req(p,k+"passwordEnv"),req(p,k+"identityMarker"),req(p,k+"roleMarker"));
            if(!actor.passwordEnv().matches("[A-Z][A-Z0-9_]{2,80}")||!usernames.add(actor.username())||!identities.add(actor.identityMarker())||actors.put(a,actor)!=null)throw new IllegalArgumentException("Distinct synthetic actors and environment variable names required");}
        List<Scenario> scenarios=new ArrayList<>();Set<String> ids=new HashSet<>();
        for(String s:csv(req(p,"scenarios"))){id(s);String k="scenario."+s+".";String kind=req(p,k+"kind"),actor=req(p,k+"actor"),control=req(p,k+"controlActor");
            if(!Set.of("ANONYMOUS_DENIED","ACTOR_DENIED","LOGOUT_INVALIDATION").contains(kind)||!actors.containsKey(control)||(!kind.equals("ANONYMOUS_DENIED")&&!actors.containsKey(actor))||(kind.equals("ACTOR_DENIED")&&actor.equals(control))||(kind.equals("LOGOUT_INVALIDATION")&&!actor.equals(control))||!ids.add(s))throw new IllegalArgumentException("Invalid scenario actors or kind: "+s);
            scenarios.add(new Scenario(s,req(p,k+"title"),kind,actor,control,path(req(p,k+"path")),req(p,k+"marker"),req(p,k+"cwe"),req(p,k+"location"),req(p,k+"recommendation")));}
        if(actors.size()>8||scenarios.isEmpty()||scenarios.size()>8)throw new IllegalArgumentException("Maximum 8 actors and 8 scenarios");
        String login=path(req(p,"loginPath")),logout=path(req(p,"logoutPath"));if(login.equals(logout))throw new IllegalArgumentException("Login and logout paths must differ");
        for(Scenario s:scenarios)if(s.path().split("\\?",2)[0].equals(login)||s.path().split("\\?",2)[0].equals(logout))throw new IllegalArgumentException("Protected GET cannot be a login/logout endpoint");
        return new Plan(id(req(p,"targetId")),base,login,logout,req(p,"userField"),req(p,"passwordField"),req(p,"loginMarker"),req(p,"logoutMarker"),path(req(p,"logoutRedirect")),csv(req(p,"denyPaths")).stream().map(PolicyEngine::path).toList(),Map.copyOf(actors),List.copyOf(scenarios),sha(bytes));
    }
    private static String req(Properties p,String key){String v=p.getProperty(key);if(v==null||v.isBlank()||v.length()>500||v.chars().anyMatch(c->c<32))throw new IllegalArgumentException("Invalid/missing config: "+key);return v.strip();}
    private static List<String> csv(String v){return Arrays.stream(v.split(",")).map(String::strip).filter(s->!s.isEmpty()).toList();}
    private static String id(String v){if(!v.matches("[A-Za-z0-9_-]{1,64}"))throw new IllegalArgumentException("Invalid ID");return v;}
    private static String path(String v){URI u=URI.create(v);if(!v.startsWith("/")||v.startsWith("//")||v.contains("\\")||v.contains("%")||u.isAbsolute()||u.getRawAuthority()!=null||u.getFragment()!=null||!u.normalize().equals(u)||v.contains(".."))throw new IllegalArgumentException("Unsafe endpoint path");return v;}
    private static String sha(byte[] b){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}catch(Exception e){throw new IllegalStateException(e);}}
    private static Session session(){CookieManager jar=new CookieManager(null,CookiePolicy.ACCEPT_ORIGINAL_SERVER);return new Session(HttpClient.newBuilder().cookieHandler(jar).followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(3)).proxy(new ProxySelector(){public List<Proxy> select(URI u){return List.of(Proxy.NO_PROXY);}public void connectFailed(URI u,SocketAddress a,IOException e){}}).build(),jar);}
    private static HttpResponse.BodySubscriber<byte[]> bounded(){
        var delegate=HttpResponse.BodySubscribers.ofByteArray();
        return new HttpResponse.BodySubscriber<>(){Flow.Subscription sub;int count;
            public CompletionStage<byte[]> getBody(){return delegate.getBody();}
            public void onSubscribe(Flow.Subscription s){sub=s;delegate.onSubscribe(s);}
            public void onNext(List<ByteBuffer> buffers){long size=buffers.stream().mapToLong(ByteBuffer::remaining).sum();if(size>MAX_BODY-count){sub.cancel();delegate.onError(new IOException("Response exceeds 1 MiB"));return;}count+=(int)size;delegate.onNext(buffers);}
            public void onError(Throwable t){delegate.onError(t);}public void onComplete(){delegate.onComplete();}};
    }
    private Reply request(Plan p,Session s,String method,String endpoint,String form)throws Exception{
        URI uri=p.base().resolve(path(endpoint));if(!Objects.equals(uri.getHost(),p.base().getHost())||uri.getPort()!=p.base().getPort()||!uri.getScheme().equals(p.base().getScheme()))throw new IOException("Scope rejected");
        var b=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(7)).header("Accept","application/json, text/html");
        if(method.equals("POST"))b.header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form));else b.GET();
        long start=System.nanoTime();var future=s.client().sendAsync(b.build(),info->bounded());
        try{var r=future.get(8,TimeUnit.SECONDS);return new Reply(r.statusCode(),new String(r.body(),StandardCharsets.UTF_8),r.headers().firstValue("Location").orElse(""),TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start));}finally{if(!future.isDone())future.cancel(true);}
    }
    private boolean denied(Plan p,Reply r){if(r.status()==401||r.status()==403)return true;if(r.status()<300||r.status()>399||r.redirect().isBlank())return false;
        try{URI u=p.base().resolve(r.redirect());return u.getHost().equals(p.base().getHost())&&u.getPort()==p.base().getPort()&&u.getScheme().equals(p.base().getScheme())&&u.getRawUserInfo()==null&&p.denyPaths().contains(u.getPath());}catch(Exception e){return false;}}
    private static boolean ok(Reply r){return r.status()>=200&&r.status()<300;}
    private static String enc(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
    private Session login(Plan p,String alias,Map<String,String> env,List<Evidence> evidence)throws Exception{
        Actor a=p.actors().get(alias);String pw=env.get(a.passwordEnv());if(pw==null||pw.isBlank())throw new IOException("Missing credential environment variable for "+alias);
        Session session=session();Reply r=request(p,session,"POST",p.loginPath(),enc(p.userField())+"="+enc(a.username())+"&"+enc(p.passwordField())+"="+enc(pw));
        boolean match=ok(r)&&r.body().contains(p.loginMarker())&&r.body().contains(a.identityMarker())&&r.body().contains(a.roleMarker())&&!session.cookies().getCookieStore().getCookies().isEmpty();
        evidence.add(new Evidence("LOGIN",alias,"POST",p.loginPath(),r.status(),match,false,r.ms(),"Expected identity/role and session cookie; no credentials or cookie values stored"));
        if(!match)throw new IOException("Login control failed for "+alias);return session;
    }
    private void record(List<Evidence> e,Plan p,Scenario s,Reply r,String step,String actor){e.add(new Evidence(step,actor,"GET",s.path(),r.status(),r.body().contains(s.marker()),denied(p,r),r.ms(),"Synthetic marker matched: "+r.body().contains(s.marker())));}
    public List<Check> run(Plan p,Map<String,String> env){List<Check> checks=new ArrayList<>();for(Scenario s:p.scenarios())checks.add(check(p,s,env));return List.copyOf(checks);}
    private Check check(Plan p,Scenario s,Map<String,String> env){List<Evidence> e=new ArrayList<>();String status="INCONCLUSIVE",reason="Control or response did not establish a verdict";
        try{
            Session control=login(p,s.controlActor(),env,e);Reply positive=request(p,control,"GET",s.path(),"");record(e,p,s,positive,"POSITIVE_CONTROL",s.controlActor());
            if(!ok(positive)||!positive.body().contains(s.marker()))return result(s,status,"Authorized control did not return the synthetic marker",e);
            Session actor;String alias=s.actor();
            if(s.kind().equals("ANONYMOUS_DENIED")){actor=session();alias="ANONYMOUS";}
            else if(s.kind().equals("LOGOUT_INVALIDATION")){
                // Only replay the same synthetic account's old cookie, in memory, after its own logout.
                Session old=session();for(HttpCookie cookie:control.cookies().getCookieStore().getCookies())old.cookies().getCookieStore().add(p.base(),(HttpCookie)cookie.clone());
                Reply logout=request(p,control,"POST",p.logoutPath(),"");boolean logoutOk=(ok(logout)&&logout.body().contains(p.logoutMarker()))||(logout.status()>=300&&logout.status()<400&&!logout.redirect().isBlank()&&sameOrigin(p,logout.redirect())&&p.logoutRedirect().equals(p.base().resolve(logout.redirect()).getPath()));
                e.add(new Evidence("LOGOUT",alias,"POST",p.logoutPath(),logout.status(),null,false,logout.ms(),"Logout response accepted: "+logoutOk));if(!logoutOk)return result(s,status,"Logout did not return a recognized success response",e);actor=old;
            }else actor=login(p,alias,env,e);
            Reply actual=request(p,actor,"GET",s.path(),"");record(e,p,s,actual,"POLICY_CHECK",alias);
            boolean marker=actual.body().contains(s.marker());if(ok(actual)&&marker){status="FAIL";reason="Forbidden actor/session received the synthetic protected resource";}else if(!marker&&denied(p,actual)){status="PASS";reason="Authorized positive control succeeded; forbidden access explicitly denied";}else reason="Unexpected status or missing marker without explicit denial; manual review required";
        }catch(InterruptedException ex){Thread.currentThread().interrupt();reason="Interrupted";}catch(Exception ex){reason=ex instanceof IOException&&ex.getMessage()!=null&&ex.getMessage().startsWith("Missing credential")?ex.getMessage():"Precondition or request failed ("+ex.getClass().getSimpleName()+"); inspect lab and credentials locally";}
        return result(s,status,reason,e);}
    private boolean sameOrigin(Plan p,String redirect){try{URI u=p.base().resolve(redirect);return p.base().getHost().equals(u.getHost())&&p.base().getPort()==u.getPort()&&p.base().getScheme().equals(u.getScheme())&&u.getRawUserInfo()==null;}catch(Exception e){return false;}}
    private Check result(Scenario s,String status,String reason,List<Evidence> e){return new Check(s.id(),s.title(),s.kind(),s.cwe(),s.location(),s.recommendation(),status,reason,List.copyOf(e));}
}
