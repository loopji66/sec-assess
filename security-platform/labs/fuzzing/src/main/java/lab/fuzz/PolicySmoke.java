package lab.fuzz;
import java.nio.charset.StandardCharsets;
/** Reproducible seed-only check; not a fuzzing campaign. */
public final class PolicySmoke {
    public static void main(String[] args){
        byte[] seed="sample file.txt".getBytes(StandardCharsets.UTF_8);
        boolean observed=false;
        try{BaselineFuzz.fuzzerTestOneInput(seed);}catch(AssertionError e){if(!"POLICY_VIOLATION_FILENAME".equals(e.getMessage()))throw e;observed=true;}
        if(!observed)throw new AssertionError("Expected baseline policy violation");
        FixedFuzz.fuzzerTestOneInput(seed);
        System.out.println("Seed-only regression: baseline policy violation, fixed policy passes. This is NOT Jazzer fuzzing.");
    }
}
