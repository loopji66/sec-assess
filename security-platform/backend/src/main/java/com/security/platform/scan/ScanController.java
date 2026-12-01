package com.security.platform.scan;

import com.security.platform.scan.engine.ScanService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.*;

@RestController
@RequestMapping("/api/scans")
public class ScanController {
    private final ScanService service;
    public ScanController(ScanService service){this.service=service;}
    public record ErrorResponse(String status,String message){}
    @GetMapping public List<ScanService.RunView> history()throws IOException{return service.history();}
    @GetMapping("/target") public ScanService.TargetView target(){return service.target();}
    @GetMapping("/{id}") public ResponseEntity<ScanService.RunView> get(@PathVariable String id)throws IOException{return ResponseEntity.of(service.find(id));}
    // A custom header prevents cross-origin simple form POSTs; no CORS enabled.
    // Local-only development service, not authenticated production access control.
    @PostMapping public ResponseEntity<?> start(@RequestHeader(value="X-Assessment-Action",required=false)String action){
        if(!"local-scan".equals(action))return ResponseEntity.status(403).body(new ErrorResponse("DENIED","Required local action header missing"));
        try{return ResponseEntity.accepted().body(service.start());}
        catch(IllegalStateException e){return ResponseEntity.status(409).body(new ErrorResponse("BUSY",e.getMessage()));}
        catch(IOException|IllegalArgumentException e){return ResponseEntity.badRequest().body(new ErrorResponse("INVALID_TARGET",e.getMessage()));}
    }
}
