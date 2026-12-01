package com.security.platform.scan.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.security.platform.scan.ScanContext;
import com.security.platform.scan.execution.ProcessRunner;
import com.security.platform.scan.scanner.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/** Fixed tool adapters; no client-supplied executable or command arguments. */
@Component
public class LocalScanners {
    private final ScanSettings settings;
    private final ObjectMapper mapper;
    private final ProcessRunner runner = new ProcessRunner();
    public LocalScanners(ScanSettings settings,ObjectMapper mapper){this.settings=settings;this.mapper=mapper;}
    public record Step(String name, String status, Integer exitCode, long durationMillis, String stdout, String stderr) {}
    public record Summary(Integer rawCount,String artifact,String version,List<Step> steps) {}
    public List<SecurityScanner> scanners(){return Arrays.stream(ToolId.values()).map(this::adapter).toList();}
    public SecurityScanner adapter(ToolId id){return new SecurityScanner(){
        public ToolId tool(){return id;}
        public ToolScanResult scan(ScanContext c) throws IOException,InterruptedException {return new Execution(c,id).run();}
    };}
    public Summary summary(ScanContext c,ToolId id) throws IOException {
        Path p=c.toolDirectory(id).resolve("tool-summary.json");
        return Files.isRegularFile(p)?mapper.readValue(p.toFile(),Summary.class):new Summary(null,null,null,List.of());
    }
    private final class Execution {
        final ScanContext c; final ToolId id; final Path dir; final List<Step> steps=new ArrayList<>();
        ProcessRunner.Result last; Integer count; String artifact,version;
        Execution(ScanContext c,ToolId id){this.c=c;this.id=id;this.dir=c.toolDirectory(id);}
        ToolScanResult run() throws IOException,InterruptedException {
            Files.createDirectories(dir);
            try {
                if(id==ToolId.CODEQL&&!settings.codeqlEnabled) return outcome(ToolScanResult.Status.NOT_RUN,"CodeQL disabled; enable only for a licensed target");
                if((id==ToolId.SYFT||id==ToolId.SPOTBUGS)&&!settings.trustedBuild) return outcome(ToolScanResult.Status.NOT_RUN,"Gradle build not authorized for this target");
                if(id==ToolId.GRYPE&&!Files.isRegularFile(c.toolDirectory(ToolId.SYFT).resolve("sbom.ready"))) return outcome(ToolScanResult.Status.NOT_RUN,"Requires validated fresh Syft SBOM from this run");
                if(id==ToolId.SPOTBUGS) return spotbugs();
                String exe=settings.executable(id.name()).toString();
                List<String> versionCommand=List.of(exe,id==ToolId.SEMGREP?"--version":"version");
                if(!step("version",versionCommand,30)) return failure("Version probe did not complete successfully");
                version=readPrefix(last.stdout(),4096).strip();
                return switch(id){
                    case SEMGREP -> semgrep(exe);
                    case SYFT -> syft(exe);
                    case GRYPE -> grype(exe);
                    case CODEQL -> codeql(exe);
                    default -> throw new IllegalStateException();
                };
            }catch(InterruptedException e){throw e;}
            catch(Exception e){return failure(e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage()));}
            finally {saveSummary();}
        }
        boolean step(String name,List<String> command,long seconds) throws IOException,InterruptedException {
            last=runner.run(command,c.target().root(),dir.resolve(name),Duration.ofSeconds(seconds));
            steps.add(new Step(name,last.status().name(),last.exitCode(),last.durationMillis(),rel(last.stdout()),rel(last.stderr())));
            saveSummary();
            return last.status()==ProcessRunner.Status.EXITED && Objects.equals(last.exitCode(),0);
        }
        ToolScanResult semgrep(String exe) throws Exception {
            Path out=dir.resolve("semgrep.json");
            var args=new ArrayList<>(List.of(exe,"scan","--config",settings.semgrepConfig,"--metrics=off","--json","--output",out.toString(),"--"));
            c.target().sourcePaths().forEach(p->args.add(p.toString()));
            boolean ok=step("scan",args,300);
            return jsonResult(out,ok);
        }
        ToolScanResult syft(String exe) throws Exception {
            if(!step("build",gradle("bootJar"),300))return failure("Fresh bootJar failed");
            Path jarDir=dir.resolve("jar");
            List<Path> jars;
            try(Stream<Path> stream=Files.list(jarDir)){jars=stream.filter(p->Files.isRegularFile(p)&&p.toString().endsWith(".jar")&&!p.toString().endsWith("-plain.jar")).toList();}
            if(jars.size()!=1)return failure("Expected exactly one fresh bootJar, found "+jars.size());
            Path out=dir.resolve("sbom.cdx.json");
            boolean ok=step("scan",List.of(exe,"scan","file:"+jars.get(0),"-o","cyclonedx-json="+out),300);
            ToolScanResult result=jsonResult(out,ok);
            if(result.status()==ToolScanResult.Status.COMPLETED)Files.writeString(dir.resolve("sbom.ready"),"Validated this run\n",StandardOpenOption.CREATE_NEW);
            return result;
        }
        ToolScanResult grype(String exe) throws Exception {
            // Record database status (not a replacement for scan success).
            if(!step("db-status",List.of(exe,"db","status","-o","json"),30)) {
                if(last.status()==ProcessRunner.Status.TIMED_OUT)return failure("Grype DB status probe timed out");
                // A missing DB can be downloaded during the actual scan.
            }
            Path sbom=c.toolDirectory(ToolId.SYFT).resolve("sbom.cdx.json");
            Path out=dir.resolve("grype.json");
            boolean ok=step("scan",List.of(exe,"sbom:"+sbom,"-o","json"),600);
            Files.copy(last.stdout(),out);
            return jsonResult(out,ok);
        }
        ToolScanResult codeql(String exe) throws Exception {
            if(!step("languages",List.of(exe,"resolve","languages"),30))return failure("CodeQL language resolution failed");
            if(!step("packs",List.of(exe,"resolve","packs"),60))return failure("CodeQL pack resolution failed");
            Path source=c.target().root().resolve(settings.javaSource).toRealPath();
            if(!Files.isDirectory(source)||c.target().sourcePaths().stream().noneMatch(source::startsWith))return failure("Java source root is outside selected scope");
            Path db=dir.resolve("db"),out=dir.resolve("codeql.sarif");
            if(!step("database-create",List.of(exe,"database","create",db.toString(),"--language=java-kotlin","--build-mode=none","--source-root="+source,"--threads=2"),900))return failure("CodeQL database creation failed");
            boolean ok=step("database-analyze",List.of(exe,"database","analyze",db.toString(),"java-code-scanning.qls","--format=sarifv2.1.0","--output="+out,"--threads=2"),1200);
            return jsonResult(out,ok);
        }
        ToolScanResult spotbugs() throws Exception {
            boolean ok=step("gradle-version",gradleVersion(),60);
            if(!ok)return failure("Gradle wrapper version probe failed");
            version=readPrefix(last.stdout(),4096).strip();
            Path out=dir.resolve("spotbugs.xml");
            ok=step("scan",gradle("spotbugsMain"),600);
            if(last.status()==ProcessRunner.Status.TIMED_OUT)return failure("SpotBugs timed out");
            if(!Files.isRegularFile(out))return failure("No fresh SpotBugs XML report");
            ArtifactChecks.Check check=ArtifactChecks.spotbugs(out);
            count=check.count();artifact=rel(out);
            String logs=readPrefix(last.stdout(),262144)+"\n"+readPrefix(last.stderr(),262144);
            boolean warning=SpotBugsExit.incomplete(logs);
            return outcome(!ok||check.partial()||warning?ToolScanResult.Status.PARTIAL:ToolScanResult.Status.COMPLETED,
                check.note()+(!ok||check.partial()||warning?"; Gradle failure or analysis error/missing-class diagnostic":"; findings-only exit is not an analysis failure")+"; version text is Gradle wrapper version, analyzer versions in XML/build configuration");
        }
        List<String> gradleVersion() throws IOException {
            var args=new ArrayList<>(wrapper());args.add("--version");return args;
        }
        List<String> gradle(String task) throws IOException {
            Path init=dir.resolve("assessment.gradle");
            try(InputStream in=LocalScanners.class.getResourceAsStream("/assessment.gradle")){
                if(in==null)throw new IOException("Missing bundled Gradle init script");
                Files.copy(in,init,StandardCopyOption.REPLACE_EXISTING);
            }
            var args=new ArrayList<>(wrapper());
            args.addAll(List.of("--no-daemon","--console=plain","--no-build-cache","--rerun-tasks","-I",init.toString(),"-PassessmentOutput="+dir,task));return args;
        }
        List<String> wrapper() throws IOException {
            boolean win=System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
            Path java=Path.of(System.getProperty("java.home"),"bin",win?"java.exe":"java").toRealPath();
            Path wrapper=c.target().root().resolve("gradle/wrapper/gradle-wrapper.jar").toRealPath();
            if(!wrapper.startsWith(c.target().root())||!Files.isRegularFile(wrapper))throw new IOException("Trusted Gradle wrapper not found");
            return List.of(java.toString(),"-classpath",wrapper.toString(),"org.gradle.wrapper.GradleWrapperMain");
        }
        ToolScanResult jsonResult(Path out,boolean ok) throws Exception {
            if(last.status()==ProcessRunner.Status.TIMED_OUT)return failure("Tool timed out; raw output retained if present");
            if(!Files.isRegularFile(out))return failure("No fresh report generated");
            ArtifactChecks.Check check=ArtifactChecks.json(mapper,out,id.name());count=check.count();artifact=rel(out);
            return outcome(ok&&!check.partial()?ToolScanResult.Status.COMPLETED:ToolScanResult.Status.PARTIAL,check.note()+(!ok?"; nonzero process exit":""));
        }
        ToolScanResult failure(String msg){return outcome(last!=null&&last.status()==ProcessRunner.Status.TIMED_OUT?ToolScanResult.Status.TIMED_OUT:ToolScanResult.Status.FAILED,msg);}
        ToolScanResult outcome(ToolScanResult.Status status,String msg){return new ToolScanResult(id,status,status==ToolScanResult.Status.NOT_RUN?null:last,msg);}
        String rel(Path p){return c.runDirectory().relativize(p.toAbsolutePath()).toString().replace('\\','/');}
        void saveSummary() throws IOException {mapper.writerWithDefaultPrettyPrinter().writeValue(dir.resolve("tool-summary.json").toFile(),new Summary(count,artifact,version,List.copyOf(steps)));}
    }
    static String readPrefix(Path p,int max)throws IOException{try(InputStream in=Files.newInputStream(p)){return new String(in.readNBytes(max),StandardCharsets.UTF_8);}}
}
