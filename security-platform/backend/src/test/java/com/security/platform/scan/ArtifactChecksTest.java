package com.security.platform.scan;
import com.security.platform.scan.engine.ArtifactChecks;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
class ArtifactChecksTest {
    @TempDir Path temp;
    final ObjectMapper mapper=new ObjectMapper();
    Path report(String name,String body)throws Exception{return Files.writeString(temp.resolve(name),body);}
    @Test void semgrepErrorsArePartial()throws Exception{
        var r=ArtifactChecks.json(mapper,report("s.json","{\"results\":[],\"errors\":[{}]}"),"SEMGREP");assertTrue(r.partial());assertEquals(0,r.count());
    }
    @Test void grypeCountIsRawMatches()throws Exception{assertEquals(2,ArtifactChecks.json(mapper,report("g.json","{\"matches\":[{},{}]}"),"GRYPE").count());}
    @Test void malformedOrWrongReportFails()throws Exception{assertThrows(Exception.class,()->ArtifactChecks.json(mapper,report("bad.json","{}"),"GRYPE"));}
    @Test void spotbugsMissingClassesArePartial()throws Exception{var r=ArtifactChecks.spotbugs(report("s.xml","<BugCollection><BugInstance/><Errors missingClasses=\"1\"><MissingClass>X</MissingClass></Errors></BugCollection>"));assertTrue(r.partial());assertEquals(1,r.count());}
    @Test void spotbugsRejectsDoctype()throws Exception{assertThrows(Exception.class,()->ArtifactChecks.spotbugs(report("x.xml","<!DOCTYPE x [<!ENTITY e SYSTEM 'file:///etc/passwd'>]><BugCollection>&e;</BugCollection>")));}
    @Test void sarifCountsAllRuns()throws Exception{assertEquals(3,ArtifactChecks.json(mapper,report("q.sarif","{\"runs\":[{\"results\":[{}]},{\"results\":[{},{}]}]}"),"CODEQL").count());}
}
