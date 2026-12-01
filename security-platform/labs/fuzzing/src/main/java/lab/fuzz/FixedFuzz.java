package lab.fuzz;
import java.nio.charset.StandardCharsets;
public final class FixedFuzz {
    public static void fuzzerTestOneInput(byte[] data){
        String name=new String(data,StandardCharsets.UTF_8);
        if(FilenamePolicy.fixed(name)!=FilenamePolicy.expected(name))throw new AssertionError("POLICY_VIOLATION_FILENAME");
    }
}
