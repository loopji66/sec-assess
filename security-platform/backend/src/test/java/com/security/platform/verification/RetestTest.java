package com.security.platform.verification;
import com.security.platform.verification.VerificationService.Run;
import com.security.platform.remediation.RetestComparison;
import com.security.platform.report.MarkdownReport;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class RetestTest {
    private Run run(String rev,String hash,long start,String state){return new Run(rev,"lab","http://127.0.0.1:8091",hash,rev,"COMPLETED",Instant.EPOCH.plusSeconds(start),Instant.EPOCH.plusSeconds(start+1),List.of(new PolicyEngine.Check("ID","[title] <tag>","ACTOR_DENIED","CWE-639","loc","fix",state,"reason",List.of())));}
    @Test void successfulRetestRequiresSamePlanAndOrderedRuns(){var b=run("before","hash",0,"FAIL");var a=run("after","hash",2,"PASS");assertEquals("RETEST_PASSED",RetestComparison.compare(b,a).rows().get(0).result());assertThrows(IllegalArgumentException.class,()->RetestComparison.compare(a,b));assertThrows(IllegalArgumentException.class,()->RetestComparison.compare(b,run("after","other",2,"PASS")));}
    @Test void inconclusiveIsNotFixed(){assertEquals("UNDETERMINED",RetestComparison.compare(run("before","hash",0,"FAIL"),run("after","hash",2,"INCONCLUSIVE")).rows().get(0).result());}
    @Test void regressionDistinguished(){assertEquals("REGRESSION",RetestComparison.compare(run("before","hash",0,"PASS"),run("after","hash",2,"FAIL")).rows().get(0).result());}
    @Test void reportEscapesUntrustedTitle(){var b=run("before","hash",0,"FAIL");assertFalse(MarkdownReport.render(b,null,null,null).contains("<tag>"));}
    @Test void nonLoopbackRejected(){assertThrows(IllegalArgumentException.class,()->PolicyEngine.load("base=http://192.0.2.1:8091".getBytes()));}
}
