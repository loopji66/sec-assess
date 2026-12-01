package com.security.platform.finding;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import static com.security.platform.finding.FindingModels.*;

/** Conservative candidate grouping, not a proof of identical root cause. */
final class FindingGrouper {
    List<Finding> group(List<Observation> observations,Map<String,Review> reviews){
        Map<String,List<Observation>> groups=new LinkedHashMap<>();
        for(Observation o:observations)groups.computeIfAbsent(key(o),ignored->new ArrayList<>()).add(o);
        List<Finding> out=new ArrayList<>();
        for(var entry:groups.entrySet()){
            var evidence=List.copyOf(entry.getValue());var first=evidence.get(0);
            // Include evidence identities: a changed group cannot silently inherit an old manual verdict.
            String id=hash(entry.getKey()+"\n"+evidence.stream().map(o->o.tool()+":"+o.pointer()+":"+o).sorted().toList());
            Severity severity=evidence.stream().map(Observation::severity).min(Comparator.comparingInt(Enum::ordinal)).orElse(Severity.UNKNOWN);
            String grouping=evidence.size()==1?"SINGLE":first.category().equals("SCA")?"SAME_COMPONENT_AND_VULNERABILITY": "SAME_CWE_AND_LOCATION_CANDIDATE";
            out.add(new Finding(id,first.category(),first.title(),severity,grouping,evidence,reviews.getOrDefault(id,new Review(Verdict.UNVERIFIED,"",null))));
        }
        return out.stream().sorted(Comparator.comparing(Finding::severity).thenComparing(Finding::id)).toList();
    }
    private String key(Observation o){
        if(o.category().equals("SCA")&&!o.purl().isBlank()&&!o.version().isBlank()&&!o.vulnerabilityId().isBlank())
            return parts("SCA",o.purl(),o.version(),o.vulnerabilityId());
        // One explicit CWE and exact normalized start line; candidates only, not verified equivalence.
        if(o.category().equals("SAST")&&o.scope()==Scope.IN_DECLARED_SCOPE&&o.file()!=null&&o.line()!=null&&o.cwes().size()==1)
            return parts("SAST",o.file(),o.line().toString(),o.cwes().get(0));
        return parts("SINGLE",o.tool(),o.artifact(),o.pointer());
    }
    private static String parts(String... values){StringBuilder b=new StringBuilder();for(String v:values)b.append(v.length()).append(':').append(v);return b.toString();}
    private static String hash(String s){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
}
