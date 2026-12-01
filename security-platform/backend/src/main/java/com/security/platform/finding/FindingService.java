package com.security.platform.finding;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.security.platform.scan.engine.ScanService;
import com.security.platform.scan.engine.ScanSettings;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import static com.security.platform.finding.FindingModels.*;

/** Import only artifacts from the selected recorded scan. Never accepts file paths from HTTP. */
@Service
public class FindingService {
    private static final long MAX_REPORT_BYTES=64L*1024*1024;
    private static final Map<String,String> ARTIFACTS=Map.of("SEMGREP","semgrep/semgrep.json","SYFT","syft/sbom.cdx.json","GRYPE","grype/grype.json","CODEQL","codeql/codeql.sarif","SPOTBUGS","spotbugs/spotbugs.xml");
    private final ScanService scans;private final ScanSettings settings;private final ObjectMapper mapper;private final ReportParser parser;
    private final FindingGrouper grouper=new FindingGrouper();
    public FindingService(ScanService scans,ScanSettings settings,ObjectMapper mapper){this.scans=scans;this.settings=settings;this.mapper=mapper;this.parser=new ReportParser(mapper);}
    public Optional<Report> find(String id)throws IOException {
        var run=scans.find(id);if(run.isEmpty())return Optional.empty();
        return Optional.of(build(run.get()));
    }
    private Path directory(String id)throws IOException{
        if(!UUID.fromString(id).toString().equals(id))throw new IOException("Invalid scan ID");
        Path root=settings.workspace.toRealPath(),dir=root.resolve(id);
        if(!Files.isDirectory(dir,LinkOption.NOFOLLOW_LINKS)||!dir.toRealPath().equals(dir))throw new IOException("Invalid scan directory");return dir;
    }
    private Path safeFile(Path dir,String path)throws IOException{
        Path p=dir.resolve(path).normalize();if(!p.startsWith(dir)||!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||!p.toRealPath().equals(p))throw new IOException("Artifact missing or outside run directory");
        if(Files.size(p)>MAX_REPORT_BYTES)throw new IOException("Artifact exceeds 64 MiB import limit");return p;
    }
    private Report build(ScanService.RunView run)throws IOException{
        if(run.status().equals("RUNNING"))return new Report(run.id(),run.targetId(),run.status(),"WAITING",null,null,null,null,List.of(),List.of(),List.of());
        Path dir=directory(run.id());var target=mapper.readValue(safeFile(dir,"target.json").toFile(),ScanService.TargetView.class);
        var locations=new SourceLocations(target.root(),target.javaSource(),target.sources());
        List<Observation> observations=new ArrayList<>();List<Component> components=new ArrayList<>();List<Coverage> coverage=new ArrayList<>();
        for(var tool:run.tools()){
            String expected=ARTIFACTS.get(tool.tool());
            if(expected==null||!Set.of("COMPLETED","PARTIAL").contains(tool.status())||!expected.equals(tool.artifact())){
                coverage.add(new Coverage(tool.tool(),tool.status(),"NOT_IMPORTED",tool.rawCount(),null,tool.artifact(),"No accepted artifact from this tool execution"));continue;
            }
            try{
                var parsed=parser.parse(tool.tool(),safeFile(dir,expected),expected,locations);
                int n=parsed.observations().size()+parsed.components().size();boolean mismatch=tool.rawCount()!=null&&n!=tool.rawCount();
                observations.addAll(parsed.observations());components.addAll(parsed.components());
                coverage.add(new Coverage(tool.tool(),tool.status(),mismatch?"COUNT_MISMATCH":"IMPORTED",tool.rawCount(),n,expected,mismatch?"Manifest count differs from parsed count; inspect original artifact":"Native records preserved"));
            }catch(Exception e){coverage.add(new Coverage(tool.tool(),tool.status(),"IMPORT_FAILED",tool.rawCount(),null,expected,e.getClass().getSimpleName()+": "+Objects.toString(e.getMessage(),"")));}
        }
        var groups=grouper.group(observations,readReviews(dir));
        boolean findingImported=coverage.stream().anyMatch(c->!c.tool().equals("SYFT")&&Set.of("IMPORTED","COUNT_MISMATCH").contains(c.importStatus()));
        boolean componentImported=coverage.stream().anyMatch(c->c.tool().equals("SYFT")&&Set.of("IMPORTED","COUNT_MISMATCH").contains(c.importStatus()));
        boolean any=findingImported||componentImported;
        boolean complete=!coverage.isEmpty()&&coverage.stream().allMatch(c->c.importStatus().equals("IMPORTED")&&c.scanStatus().equals("COMPLETED"));
        return new Report(run.id(),run.targetId(),run.status(),complete?"COMPLETE":any?"PARTIAL":"UNAVAILABLE",findingImported?observations.size():null,findingImported?groups.size():null,findingImported?observations.size()-groups.size():null,componentImported?components.size():null,List.copyOf(coverage),groups,List.copyOf(components));
    }
    public record ReviewEntry(String findingId,Review review) {}
    private Map<String,Review> readReviews(Path dir)throws IOException{
        Path p=dir.resolve("finding-reviews.json");if(!Files.exists(p,LinkOption.NOFOLLOW_LINKS))return new HashMap<>();
        Map<String,Review> result=new HashMap<>();for(ReviewEntry entry:mapper.readValue(safeFile(dir,"finding-reviews.json").toFile(),ReviewEntry[].class))result.put(entry.findingId(),entry.review());return result;
    }
    public synchronized Optional<Review> review(String runId,String findingId,Verdict verdict,String note)throws IOException{
        if(verdict==null||note==null||note.length()>4000|| (verdict!=Verdict.UNVERIFIED&&note.isBlank()))throw new IllegalArgumentException("Review requires a reason (max 4000 characters)");
        var report=find(runId);if(report.isEmpty()||report.get().findings().stream().noneMatch(f->f.id().equals(findingId)))return Optional.empty();
        Path dir=directory(runId);var reviews=readReviews(dir);var review=new Review(verdict,note.strip(),Instant.now());reviews.put(findingId,review);
        Path tmp=Files.createTempFile(dir,"review-",".tmp");try{
            mapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(),reviews.entrySet().stream().map(e->new ReviewEntry(e.getKey(),e.getValue())).toList());
            Path out=dir.resolve("finding-reviews.json");try{Files.move(tmp,out,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,out,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(tmp);}return Optional.of(review);
    }
}
