package com.security.platform.scan.engine;

import com.security.platform.scan.target.AnalysisTarget;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.nio.file.*;
import java.util.*;
import java.io.IOException;

/** Local administrator configuration, never populated from HTTP input. */
@Component
public class ScanSettings {
    public final String id, name, sources, javaSource, semgrepConfig;
    public final Path root, workspace;
    public final boolean trustedBuild, codeqlEnabled;
    private final Map<String,String> executables;
    public ScanSettings(@Value("${platform.target.id}") String id,
                        @Value("${platform.target.name}") String name,
                        @Value("${platform.target.root}") String root,
                        @Value("${platform.target.sources}") String sources,
                        @Value("${platform.target.java-source}") String javaSource,
                        @Value("${platform.workspace}") String workspace,
                        @Value("${platform.target.trusted-build:false}") boolean trustedBuild,
                        @Value("${platform.codeql.enabled:false}") boolean codeqlEnabled,
                        @Value("${platform.semgrep.config}") String semgrepConfig,
                        @Value("${platform.tools.semgrep:semgrep}") String semgrep,
                        @Value("${platform.tools.syft:syft}") String syft,
                        @Value("${platform.tools.grype:grype}") String grype,
                        @Value("${platform.tools.codeql:codeql}") String codeql) {
        this.id=id; this.name=name; this.root=Path.of(root).toAbsolutePath().normalize();
        this.sources=sources; this.javaSource=javaSource; this.workspace=Path.of(workspace).toAbsolutePath().normalize();
        this.trustedBuild=trustedBuild; this.codeqlEnabled=codeqlEnabled; this.semgrepConfig=semgrepConfig;
        executables=Map.of("SEMGREP",semgrep,"SYFT",syft,"GRYPE",grype,"CODEQL",codeql);
    }
    public AnalysisTarget target() throws IOException {
        return AnalysisTarget.register(id,name,root,Arrays.stream(sources.split(",")).map(String::trim)
                .filter(s->!s.isEmpty()).map(Path::of).toList());
    }
    public Path executable(String tool) throws IOException {
        String name=Objects.requireNonNull(executables.get(tool));
        Path requested=Path.of(name);
        boolean windows=System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
        if(requested.isAbsolute()) return checkExecutable(requested,windows);
        if(!name.matches("[A-Za-z0-9_.-]+")) throw new IOException("Invalid tool executable configuration");
        for(String dir: System.getenv().getOrDefault("PATH", "").split(java.io.File.pathSeparator)) {
            if(dir.isBlank()) continue;
            Path p=Path.of(dir.replace("\"", ""));
            if(!p.isAbsolute()) continue;
            Path candidate=p.resolve(windows&&!name.toLowerCase(Locale.ROOT).endsWith(".exe")?name+".exe":name);
            if(Files.isRegularFile(candidate)) return checkExecutable(candidate,windows);
        }
        throw new IOException(tool+" executable not found on backend PATH; configure an absolute executable path");
    }
    private Path checkExecutable(Path path,boolean windows) throws IOException {
        Path real=path.toRealPath();
        if(!Files.isRegularFile(real)||!Files.isExecutable(real)||
                (windows&&!real.toString().toLowerCase(Locale.ROOT).endsWith(".exe")))
            throw new IOException("Executable must be an actual binary (Windows .exe): "+path);
        return real;
    }
}
