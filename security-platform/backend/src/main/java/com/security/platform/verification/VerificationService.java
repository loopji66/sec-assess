package com.security.platform.verification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.security.platform.scan.engine.ScanSettings;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

@Service
public class VerificationService {
    public record ConfigView(boolean enabled,String targetId,String base,String fingerprint,List<ScenarioView> scenarios,String message) {}
    public record ScenarioView(String id,String title,String kind,String cwe) {}
    public record Run(String id,String targetId,String base,String fingerprint,String revision,String status,Instant startedAt,Instant finishedAt,List<PolicyEngine.Check> checks) {}
    private final ScanSettings settings;private final ObjectMapper mapper;private final Path config;private final boolean enabled;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();private volatile Run active;
    public VerificationService(ScanSettings settings,ObjectMapper mapper,@Value("${platform.verification.config}")String config,@Value("${platform.verification.enabled:false}")boolean enabled){this.settings=settings;this.mapper=mapper;this.config=Path.of(config).toAbsolutePath().normalize();this.enabled=enabled;}
    private PolicyEngine.Plan plan()throws IOException{if(!Files.isRegularFile(config)||Files.size(config)>65536)throw new IOException("Scenario configuration missing or oversized");return PolicyEngine.load(Files.readAllBytes(config));}
    public ConfigView config(){try{var p=plan();return new ConfigView(enabled,p.targetId(),p.base().toString(),p.fingerprint(),p.scenarios().stream().map(s->new ScenarioView(s.id(),s.title(),s.kind(),s.cwe())).toList(),enabled?"Local synthetic lab only":"Set ASSESSMENT_VERIFICATION_ENABLED=true and restart backend after starting the authorized lab");}catch(Exception e){return new ConfigView(false,null,null,null,List.of(),"Invalid scenario configuration: "+e.getClass().getSimpleName());}}
    private Path root()throws IOException{Path parent=Files.createDirectories(settings.workspace).toRealPath();Path dir=parent.resolve("verification");Files.createDirectories(dir);if(!dir.toRealPath().equals(dir)||!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS))throw new IOException("Invalid verification storage");return dir;}
    private Path file(String id)throws IOException{if(!UUID.fromString(id).toString().equals(id))throw new IllegalArgumentException("Invalid verification ID");return root().resolve(id+".json");}
    private void persist(Run r)throws IOException{Path out=file(r.id()),tmp=Files.createTempFile(out.getParent(),"verification-",".tmp");try{mapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(),r);try{Files.move(tmp,out,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,out,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}}
    public synchronized Run start(String revision)throws IOException{
        if(!enabled)throw new IllegalStateException("Verification disabled; enable explicitly for authorized synthetic local lab");if(active!=null&&active.status().equals("RUNNING"))throw new IllegalStateException("Verification is running");
        if(revision==null||!revision.matches("[A-Za-z0-9_.-]{1,64}"))throw new IllegalArgumentException("Revision label: 1–64 ASCII letters, numbers, dot, dash, underscore");
        var p=plan();for(var actor:p.actors().values())if(System.getenv(actor.passwordEnv())==null||System.getenv(actor.passwordEnv()).isBlank())throw new IllegalArgumentException("Missing test credential environment variable: "+actor.passwordEnv());
        Run r=new Run(UUID.randomUUID().toString(),p.targetId(),p.base().toString(),p.fingerprint(),revision,"RUNNING",Instant.now(),null,List.of());persist(r);active=r;
        worker.submit(()->{Run done;try{var checks=new PolicyEngine().run(p,System.getenv());done=new Run(r.id(),r.targetId(),r.base(),r.fingerprint(),r.revision(),checks.stream().allMatch(c->c.status().equals("INCONCLUSIVE"))?"INCONCLUSIVE":"COMPLETED",r.startedAt(),Instant.now(),checks);}catch(Exception ex){done=new Run(r.id(),r.targetId(),r.base(),r.fingerprint(),r.revision(),"FAILED",r.startedAt(),Instant.now(),List.of());}try{persist(done);active=done;}catch(IOException e){active=new Run(r.id(),r.targetId(),r.base(),r.fingerprint(),r.revision(),"FAILED",r.startedAt(),Instant.now(),List.of());}});return r;
    }
    public Optional<Run> find(String id)throws IOException{Path f=file(id);if(active!=null&&active.id().equals(id))return Optional.of(active);if(!Files.isRegularFile(f,LinkOption.NOFOLLOW_LINKS)||!f.toRealPath().equals(f)||Files.size(f)>4*1024*1024)return Optional.empty();Run r=mapper.readValue(f.toFile(),Run.class);if(!r.id().equals(id))throw new IOException("Verification ID mismatch");if(r.status().equals("RUNNING"))r=new Run(r.id(),r.targetId(),r.base(),r.fingerprint(),r.revision(),"INTERRUPTED",r.startedAt(),null,List.of());return Optional.of(r);}
    public List<Run> history()throws IOException{List<Run> runs=new ArrayList<>();try(var stream=Files.list(root())){for(Path f:stream.filter(p->p.getFileName().toString().matches("[0-9a-f-]{36}\\.json")).toList())try{find(f.getFileName().toString().substring(0,36)).ifPresent(runs::add);}catch(IllegalArgumentException|IOException e){System.err.println("Unreadable verification record");}}return runs.stream().sorted(Comparator.comparing(Run::startedAt).reversed()).limit(100).toList();}
    @PreDestroy public void close(){worker.shutdownNow();}
}
