package com.security.platform.verification;
import com.security.platform.finding.FindingService;
import com.security.platform.finding.FindingModels.Report;
import com.security.platform.remediation.RetestComparison;
import com.security.platform.report.MarkdownReport;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
@RestController
@RequestMapping("/api/verification")
public class VerificationController {
    private final VerificationService service;private final FindingService findings;
    public VerificationController(VerificationService service,FindingService findings){this.service=service;this.findings=findings;}
    public record Start(String revision){}
    @GetMapping("/config") public VerificationService.ConfigView config(){return service.config();}
    @GetMapping public List<VerificationService.Run> history()throws IOException{return service.history();}
    @PostMapping public ResponseEntity<?> start(@RequestHeader(value="X-Assessment-Action",required=false)String action,@RequestBody Start req)throws IOException{
        if(!"local-verification".equals(action))return ResponseEntity.status(403).body(Map.of("message","Required local action header missing"));
        try{return ResponseEntity.accepted().body(service.start(req.revision()));}catch(IllegalArgumentException e){return bad(e);}catch(IllegalStateException e){return ResponseEntity.status(409).body(Map.of("message",e.getMessage()));}}
    private VerificationService.Run run(String id)throws IOException{return service.find(id).orElseThrow(()->new IllegalArgumentException("Verification run not found"));}
    private ResponseEntity<?> bad(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("message",Objects.toString(e.getMessage(),"Invalid request")));}
    @GetMapping("/compare") public ResponseEntity<?> compare(@RequestParam String before,@RequestParam String after)throws IOException{try{return ResponseEntity.ok(RetestComparison.compare(run(before),run(after)));}catch(IllegalArgumentException e){return bad(e);}}
    @GetMapping("/report") public ResponseEntity<?> report(@RequestParam String before,@RequestParam(required=false)String after,@RequestParam(required=false)String scan)throws IOException{
        try{var baseline=run(before);if(!Set.of("COMPLETED","INCONCLUSIVE").contains(baseline.status()))throw new IllegalArgumentException("Select a completed verification run");var retest=after==null||after.isBlank()?null:run(after);var comparison=retest==null?null:RetestComparison.compare(baseline,retest);Report statics=null;if(scan!=null&&!scan.isBlank()){statics=findings.find(scan).orElseThrow(()->new IllegalArgumentException("Static scan not found"));if(!statics.targetId().equals(baseline.targetId())||statics.scanStatus().equals("RUNNING"))throw new IllegalArgumentException("Static scan must be completed and use the same target ID");}
            byte[] content=MarkdownReport.render(baseline,retest,comparison,statics).getBytes(StandardCharsets.UTF_8);return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=assessment-"+baseline.id()+".md").header("X-Content-Type-Options","nosniff").body(content);
        }catch(IllegalArgumentException e){return bad(e);}}
}
