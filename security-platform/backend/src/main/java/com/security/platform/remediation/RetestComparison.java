package com.security.platform.remediation;
import com.security.platform.verification.VerificationService.Run;
import com.security.platform.verification.PolicyEngine.Check;
import java.util.*;
public final class RetestComparison {
    public record Row(String scenarioId,String title,String before,String after,String result,String reason){}
    public record Comparison(String baselineId,String retestId,String targetId,String beforeRevision,String afterRevision,List<Row> rows){}
    public static Comparison compare(Run before,Run after){
        if(!Set.of("COMPLETED","INCONCLUSIVE").contains(before.status())||!Set.of("COMPLETED","INCONCLUSIVE").contains(after.status())||before.finishedAt()==null||!before.finishedAt().isBefore(after.startedAt())||!before.targetId().equals(after.targetId())||!before.base().equals(after.base())||!before.fingerprint().equals(after.fingerprint())||before.revision().equals(after.revision()))throw new IllegalArgumentException("Choose sequential completed runs with identical target/config and different revision labels");
        Map<String,Check> a=new LinkedHashMap<>(),b=new LinkedHashMap<>();before.checks().forEach(c->a.put(c.id(),c));after.checks().forEach(c->b.put(c.id(),c));if(!a.keySet().equals(b.keySet())||a.isEmpty())throw new IllegalArgumentException("Scenario set mismatch");
        List<Row> rows=new ArrayList<>();for(var x:a.values()){var y=b.get(x.id());String result,reason;
            if(x.status().equals("INCONCLUSIVE")||y.status().equals("INCONCLUSIVE")){result="UNDETERMINED";reason="A control or verification was inconclusive";}
            else if(x.status().equals("FAIL")&&y.status().equals("PASS")){result="RETEST_PASSED";reason="Previously violated policy now passes with authorized positive control";}
            else if(y.status().equals("FAIL")){result=x.status().equals("PASS")?"REGRESSION":"STILL_FAILING";reason="Forbidden access observed in retest";}
            else{result="STILL_PASSING";reason="Both runs passed the defined policy";}
            rows.add(new Row(x.id(),x.title(),x.status(),y.status(),result,reason));}
        return new Comparison(before.id(),after.id(),before.targetId(),before.revision(),after.revision(),List.copyOf(rows));
    }
}
