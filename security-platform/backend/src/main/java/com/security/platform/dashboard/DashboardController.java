package com.security.platform.dashboard;

import java.util.List;
import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DashboardController {
    public record Health(String status, Instant checkedAt) {}
    public record Module(String id, String name, String status) {}
    public record Tool(String name, String status) {}
    public record Overview(String stage, boolean scanAvailable, List<Module> modules, List<Tool> tools) {}

    @GetMapping("/health")
    public Health health() { return new Health("UP", Instant.now()); }

    @GetMapping("/overview")
    public Overview overview() {
        return new Overview("MVP", true, List.of(
            new Module("overview", "Overview", "AVAILABLE"),
            new Module("scan", "Security Scan", "AVAILABLE"),
            new Module("findings", "Findings", "AVAILABLE"),
            new Module("sbom", "SBOM & CVE", "AVAILABLE"),
            new Module("verification", "Dynamic Verification", "AVAILABLE"),
            new Module("remediation", "Remediation", "AVAILABLE"),
            new Module("reports", "Reports", "AVAILABLE"),
            new Module("reachability", "Reachability", "AVAILABLE_MVP"),
            new Module("fuzzing", "Jazzer Fuzzing", "AVAILABLE_MVP")
        ), List.of("Semgrep", "Syft", "Grype", "CodeQL", "SpotBugs / FindSecBugs")
            .stream().map(name -> new Tool(name, "CHECKED_PER_SCAN")).toList());
    }
}
