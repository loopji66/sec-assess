package com.security.platform.finding;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.Map;
import static com.security.platform.finding.FindingModels.*;

@RestController
@RequestMapping("/api/scans/{runId}/findings")
public class FindingController {
    private final FindingService service;
    public FindingController(FindingService service){this.service=service;}
    public record ReviewRequest(Verdict verdict,String note) {}
    @GetMapping public ResponseEntity<Report> get(@PathVariable String runId)throws IOException{return ResponseEntity.of(service.find(runId));}
    @PostMapping("/{findingId}/review") public ResponseEntity<?> review(@PathVariable String runId,@PathVariable String findingId,@RequestHeader(value="X-Assessment-Action",required=false)String action,@RequestBody ReviewRequest request)throws IOException{
        if(!"local-review".equals(action))return ResponseEntity.status(403).body(Map.of("message","Required local review header missing"));
        try{return ResponseEntity.of(service.review(runId,findingId,request.verdict(),request.note()));}
        catch(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("message",e.getMessage()));}
    }
}
