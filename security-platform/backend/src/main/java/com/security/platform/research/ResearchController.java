package com.security.platform.research;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.security.platform.scan.engine.ScanSettings;
import com.security.platform.scan.engine.ScanService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.time.Instant;
import java.util.*;

@RestController @RequestMapping("/api/research")
public class ResearchController {
    private final ScanSettings settings;private final ScanService scans;private final ObjectMapper mapper;
    private Cached cached;
    private static final List<String> LIMITS=List.of("Spring Boot BOOT-INF/classes only; dependency method bodies are not traversed", "Declared bytecode invocation edges only; virtual dispatch, reflection, framework wiring and invokedynamic targets are not resolved", "A call path is not proof of attacker input, execution feasibility or exploitability; no path means UNKNOWN", "User-selected entry and sink; not automatic CVE-to-method mapping");
    public record GraphView(String scanId,String jarSha256,int classes,int methods,int edges,int invokedynamic,List<String> warnings,List<String> entries,List<String> sinks,List<String> limitations){}
    private record Cached(String id,String sha,JarCallGraph.Analysis analysis){}
    public record Query(String runId,String entry,String sink){}
    public record Result(String id,String scanId,String jarSha256,Instant checkedAt,String entry,String sink,CallGraph.PathResult path,int classes,int methods,int edges,int invokedynamic,List<String> warnings,List<String> limitations){}
    public ResearchController(ScanSettings settings,ScanService scans,ObjectMapper mapper){this.settings=settings;this.scans=scans;this.mapper=mapper;}
    private Path workspace()throws IOException{return Files.createDirectories(settings.workspace).toRealPath();}
    private Path safe(Path root,Path path)throws IOException{Path real=path.toRealPath();if(!real.startsWith(root)||!real.equals(path.toAbsolutePath().normalize()))throw new IOException("Invalid workspace path");return real;}
    private synchronized Cached load(String id)throws Exception{
        if(id==null||!UUID.fromString(id).toString().equals(id))throw new IllegalArgumentException("Invalid scan ID");
        var run=scans.find(id).orElseThrow(()->new IllegalArgumentException("Scan not found"));
        if(run.status().equals("RUNNING")||run.tools().stream().noneMatch(t->t.tool().equals("SYFT")&&t.status().equals("COMPLETED")))throw new IllegalArgumentException("Select a finished scan with a successful Syft build");
        Path root=workspace();Path dir=safe(root,root.resolve(id).resolve("syft/jar"));List<Path> jars;
        try(var ls=Files.list(dir)){jars=ls.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)&&p.toString().endsWith(".jar")&&!p.toString().endsWith("-plain.jar")).toList();}
        if(jars.size()!=1)throw new IOException("Expected one saved bootJar");Path jar=safe(root,jars.get(0));
        if(Files.size(jar)>256L*1024*1024)throw new IOException("JAR size limit exceeded");
        var md=MessageDigest.getInstance("SHA-256");try(var in=Files.newInputStream(jar);var dig=new DigestInputStream(in,md)){dig.transferTo(OutputStream.nullOutputStream());}String hash=HexFormat.of().formatHex(md.digest());
        if(cached==null||!cached.id().equals(id)||!cached.sha().equals(hash))cached=new Cached(id,hash,JarCallGraph.read(jar));return cached;
    }
    private GraphView view(Cached c){var a=c.analysis();var g=a.graph();return new GraphView(c.id(),c.sha(),a.classes(),g.methods().size(),g.edgeCount(),g.dynamicCalls(),a.warnings(),g.methods(),g.targets(),LIMITS);}
    @GetMapping("/graph") public ResponseEntity<?> graph(@RequestParam String runId){try{return ResponseEntity.ok(view(load(runId)));}catch(Exception e){return bad(e);}}
    @PostMapping("/reachability") public ResponseEntity<?> reach(@RequestHeader(value="X-Assessment-Action",required=false)String action,@RequestBody Query q){
        if(!"local-research".equals(action))return ResponseEntity.status(403).body(Map.of("message","Local action header required"));
        try{var c=load(q.runId());var v=view(c);var path=c.analysis().graph().find(q.entry(),q.sink());
            String id=UUID.randomUUID().toString();var result=new Result(id,c.id(),c.sha(),Instant.now(),q.entry(),q.sink(),path,v.classes(),v.methods(),v.edges(),v.invokedynamic(),v.warnings(),LIMITS);
            Path root=workspace();Path dest=Files.createDirectories(root.resolve("research/reachability"));dest=safe(root,dest);mapper.writerWithDefaultPrettyPrinter().writeValue(dest.resolve(id+".json").toFile(),result);return ResponseEntity.ok(result);
        }catch(Exception e){return bad(e);}
    }
    @GetMapping("/reachability") public ResponseEntity<?> history(){return records("research/reachability",false);}
    @GetMapping("/fuzzing") public ResponseEntity<?> fuzzing(){return records("research/fuzzing",true);}
    private ResponseEntity<?> records(String sub,boolean nested){try{Path root=workspace();Path folder=root.resolve(sub);if(!Files.isDirectory(folder))return ResponseEntity.ok(List.of());folder=safe(root,folder);var rows=new ArrayList<com.fasterxml.jackson.databind.JsonNode>();
        try(var paths=Files.list(folder)){for(Path p:paths.limit(200).toList()){if(nested){if(!Files.isDirectory(p,LinkOption.NOFOLLOW_LINKS))continue;p=p.resolve("run.json");}if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||!p.toString().endsWith(".json")||Files.size(p)>1024*1024)continue;rows.add(mapper.readTree(safe(root,p).toFile()));}}
        rows.sort(Comparator.comparing((com.fasterxml.jackson.databind.JsonNode n)->n.path("checkedAt").asText()).reversed());return ResponseEntity.ok(rows);
    }catch(Exception e){return bad(e);}}
    private ResponseEntity<?> bad(Exception e){return ResponseEntity.badRequest().body(Map.of("message",Objects.toString(e.getMessage(),"Research analysis failed")));}
}
