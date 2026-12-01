package com.security.platform.scan.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.security.platform.scan.ScanContext;
import com.security.platform.scan.scanner.*;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Stream;

/** One local scan at a time; durable manifests retain partial results. */
@Service
public class ScanService {
    public record TargetView(String id,String name,String root,List<String> sources,String javaSource,boolean trustedBuild,boolean codeqlEnabled) {}
    public record ToolView(String tool,String status,Integer exitCode,Long durationMillis,Integer rawCount,String artifact,String version,String message,List<LocalScanners.Step> steps) {}
    public record RunView(String id,String targetId,String targetName,String status,Instant startedAt,Instant finishedAt,String directory,List<ToolView> tools) {}
    private final ScanSettings settings; private final LocalScanners scanners; private final ObjectMapper mapper;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile RunView active;
    public ScanService(ScanSettings settings,LocalScanners scanners,ObjectMapper mapper){this.settings=settings;this.scanners=scanners;this.mapper=mapper;}
    public TargetView target(){return new TargetView(settings.id,settings.name,settings.root.toString(),Arrays.stream(settings.sources.split(",")).map(String::trim).toList(),settings.javaSource,settings.trustedBuild,settings.codeqlEnabled);}
    public synchronized RunView start() throws IOException {
        if(active!=null&&!terminal(active.status()))throw new IllegalStateException("Another scan is already running");
        var target=settings.target();
        Files.createDirectories(settings.workspace);
        ScanContext c=ScanContext.create(target,settings.workspace);
        var list=Arrays.stream(ToolId.values()).map(id->new ToolView(id.name(),"QUEUED",null,null,null,null,null,"Waiting",List.of())).toList();
        RunView run=new RunView(c.scanId().toString(),target.id(),target.name(),"RUNNING",Instant.now(),null,c.runDirectory().toString(),list);
        mapper.writerWithDefaultPrettyPrinter().writeValue(c.runDirectory().resolve("target.json").toFile(), target());
        persist(run); active=run;
        worker.submit(()->execute(c,run));return run;
    }
    private void execute(ScanContext c,RunView initial){
        RunView run=initial;
        try {
            for(SecurityScanner scanner:scanners.scanners()){
                ToolId id=scanner.tool();
                run=replace(run,new ToolView(id.name(),"RUNNING",null,null,null,null,null,"Executing",List.of()));update(run);
                ToolView view;
                try{
                    ToolScanResult r=scanner.scan(c);
                    var s=scanners.summary(c,id); var e=r.execution();
                    long total=s.steps().stream().mapToLong(LocalScanners.Step::durationMillis).sum();
                    view=new ToolView(id.name(),r.status().name(),e==null?null:e.exitCode(),s.steps().isEmpty()?null:total,s.rawCount(),s.artifact(),s.version(),r.message(),s.steps());
                } catch(InterruptedException e){Thread.currentThread().interrupt();throw e;}
                catch(Exception e){view=new ToolView(id.name(),"FAILED",null,null,null,null,null,e.getClass().getSimpleName()+": "+e.getMessage(),List.of());}
                run=replace(run,view);update(run);
            }
            boolean all=run.tools().stream().allMatch(t->t.status().equals("COMPLETED"));
            boolean any=run.tools().stream().anyMatch(t->t.status().equals("COMPLETED")||t.status().equals("PARTIAL"));
            update(finish(run,all?"COMPLETED":any?"PARTIAL":"FAILED"));
        }catch(Exception e){
            RunView failed=finish(interrupted(run,"Run interrupted or manifest write failed"),"FAILED");
            try{update(failed);}catch(IOException ignored){active=failed;}
        }
    }
    private RunView replace(RunView r,ToolView t){return new RunView(r.id(),r.targetId(),r.targetName(),r.status(),r.startedAt(),r.finishedAt(),r.directory(),r.tools().stream().map(old->old.tool().equals(t.tool())?t:old).toList());}
    private RunView finish(RunView r,String status){return new RunView(r.id(),r.targetId(),r.targetName(),status,r.startedAt(),Instant.now(),r.directory(),r.tools());}
    private RunView interrupted(RunView r,String msg){var tools=r.tools().stream().map(t->t.status().equals("QUEUED")||t.status().equals("RUNNING")?new ToolView(t.tool(),"NOT_RUN",null,null,null,null,null,msg,List.of()):t).toList();return new RunView(r.id(),r.targetId(),r.targetName(),r.status(),r.startedAt(),r.finishedAt(),r.directory(),tools);}
    private void update(RunView r)throws IOException{persist(r);active=r;}
    private void persist(RunView r)throws IOException{
        Path dir=Path.of(r.directory()); Path temp=dir.resolve("manifest.tmp");Path out=dir.resolve("manifest.json");
        mapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(),r);
        try{Files.move(temp,out,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,out,StandardCopyOption.REPLACE_EXISTING);}
    }
    public List<RunView> history() throws IOException {
        if(!Files.isDirectory(settings.workspace))return List.of();
        List<RunView> runs=new ArrayList<>();RunView current=active;
        try(Stream<Path> paths=Files.list(settings.workspace)){
            for(Path dir:paths.toList()){
                if(!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS))continue;
                try{UUID.fromString(dir.getFileName().toString());}catch(IllegalArgumentException e){continue;}
                Path p=dir.resolve("manifest.json");if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))continue;
                if(current!=null&&dir.getFileName().toString().equals(current.id())){runs.add(current);continue;}
                try{RunView r=mapper.readValue(p.toFile(),RunView.class);if(!terminal(r.status()))r=finish(interrupted(r,"Backend restarted; inspect saved logs"),"INTERRUPTED");runs.add(r);}catch(IOException e){System.err.println("Unreadable scan manifest: "+p);}
            }
        }
        return runs.stream().sorted(Comparator.comparing(RunView::startedAt).reversed()).limit(100).toList();
    }
    public Optional<RunView> find(String id)throws IOException{return history().stream().filter(r->r.id().equals(id)).findFirst();}
    private boolean terminal(String status){return !"RUNNING".equals(status);}
    @PreDestroy public void close(){worker.shutdownNow();}
}
