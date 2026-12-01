package com.security.platform.finding;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.security.platform.finding.FindingModels.*;

class FindingEngineTest {
    @TempDir Path temp;
    private final SourceLocations locations=new SourceLocations("C:/dev/lab","src/main/java",List.of("src","ai/app.py"));
    private final ReportParser parser=new ReportParser(new ObjectMapper());
    private ReportParser.Parsed parse(String tool,String content)throws Exception{
        Path f=Files.writeString(temp.resolve(tool+".report"),content);return parser.parse(tool,f,tool+".report",locations);
    }
    @Test void semgrepMapsMetadataAndScope()throws Exception{
        var p=parse("SEMGREP", """
            {"results":[{"check_id":"rule-1","path":"C:/dev/lab/src/main/java/demo/A.java","start":{"line":12},"end":{"line":12},"extra":{"message":"Test match","severity":"ERROR","metadata":{"cwe":["CWE-089: SQL Injection"]}}},{"check_id":"rule-2","path":"logs/test.log","extra":{"severity":"WARNING"}}],"errors":[]}
            """);
        assertEquals(2,p.observations().size());var first=p.observations().get(0);assertEquals(List.of("CWE-89"),first.cwes());assertEquals("src/main/java/demo/A.java",first.file());assertEquals(12,first.line());assertEquals(Severity.HIGH,first.severity());assertEquals(Scope.OUTSIDE_DECLARED_SCOPE,p.observations().get(1).scope());
    }
    @Test void sarifAndSemgrepGroupOnlyAsCandidate()throws Exception{
        var s=parse("SEMGREP","""
            {"results":[{"check_id":"s","path":"src/main/java/demo/A.java","start":{"line":12},"extra":{"metadata":{"cwe":"CWE-89"}}}]}
            """).observations();
        var c=parse("CODEQL","""
            {"runs":[{"tool":{"driver":{"rules":[{"id":"java/sql-injection","properties":{"tags":["external/cwe/cwe-089"],"security-severity":"8.8"}}]}},"results":[{"ruleId":"java/sql-injection","message":{"text":"Test SARIF"},"locations":[{"physicalLocation":{"artifactLocation":{"uri":"demo/A.java","uriBaseId":"%SRCROOT%"},"region":{"startLine":12}}}]}]}]}
            """).observations();
        List<Observation> all=new ArrayList<>(s);all.addAll(c);var g=new FindingGrouper().group(all,Map.of());assertEquals(1,g.size());assertEquals(2,g.get(0).evidence().size());assertEquals(Verdict.UNVERIFIED,g.get(0).review().verdict());assertEquals("SAME_CWE_AND_LOCATION_CANDIDATE",g.get(0).grouping());
        assertEquals(g.get(0).id(),new FindingGrouper().group(List.of(c.get(0),s.get(0)),Map.of()).get(0).id());
    }
    @Test void unknownCweOrDifferentLocationDoesNotMerge()throws Exception{
        var p=parse("SEMGREP","""
            {"results":[{"check_id":"s","path":"src/A.java","start":{"line":2}},{"check_id":"s","path":"src/A.java","start":{"line":2}},{"check_id":"s","path":"src/A.java","start":{"line":3},"extra":{"metadata":{"cwe":"CWE-89"}}}]}
            """);assertEquals(3,new FindingGrouper().group(p.observations(),Map.of()).size());
    }
    @Test void spotbugsDoesNotEquatePriorityWithSeverity()throws Exception{
        var p=parse("SPOTBUGS","""
            <BugCollection><BugInstance type="SQL" priority="1" rank="5"><Class classname="A"><SourceLine sourcepath="Wrong.java" start="1"/></Class><SourceLine sourcepath="demo/A.java" start="12" end="13" primary="true"/><LongMessage>Fixture</LongMessage></BugInstance><BugPattern type="SQL" cweid="89"><ShortDescription>SQL issue</ShortDescription></BugPattern></BugCollection>
            """);var e=p.observations().get(0);assertEquals(Severity.UNKNOWN,e.severity());assertEquals("src/main/java/demo/A.java",e.file());assertEquals(12,e.line());assertEquals(List.of("CWE-89"),e.cwes());
    }
    @Test void rejectsXmlDoctype() {assertThrows(Exception.class,()->parse("SPOTBUGS","<!DOCTYPE BugCollection [<!ENTITY x SYSTEM 'file:///etc/passwd'>]><BugCollection>&x;</BugCollection>"));}
    @Test void syftComponentsSeparateFromGrypeFindings()throws Exception{
        var syft=parse("SYFT","""
            {"bomFormat":"CycloneDX","components":[{"name":"example","version":"1","purl":"pkg:maven/test/example@1"}]}
            """);assertEquals(1,syft.components().size());assertTrue(syft.observations().isEmpty());
        var grype=parse("GRYPE","""
            {"matches":[{"vulnerability":{"id":"CVE-TEST","severity":"High"},"artifact":{"name":"example","version":"1","purl":"pkg:maven/test/example@1"}},{"vulnerability":{"id":"CVE-TEST","severity":"High"},"artifact":{"name":"example","version":"1","purl":"pkg:maven/test/example@1"}},{"vulnerability":{"id":"CVE-TEST","severity":"High"},"artifact":{"name":"example","version":"2","purl":"pkg:maven/test/example@2"}}]}
            """);assertEquals(3,grype.observations().size());assertEquals(2,new FindingGrouper().group(grype.observations(),Map.of()).size());
    }
    @Test void sourceScopeNeverUsesUntrustedPathForFileAccess(){
        assertEquals(Scope.OUTSIDE_DECLARED_SCOPE,locations.locate("C:/outside/A.java",false).scope());assertEquals(Scope.UNKNOWN,locations.locate("../outside.java",false).scope());assertEquals("src/main/java/demo/A.java",locations.locate("file:///C:/dev/lab/src/main/java/demo/A.java",true).file());assertEquals("src/main/java/demo/A.java",locations.locate("demo\\A.java",true).file());
    }
    @Test void rejectsInvalidReportShape(){assertThrows(Exception.class,()->parse("GRYPE","{}"));}
}
