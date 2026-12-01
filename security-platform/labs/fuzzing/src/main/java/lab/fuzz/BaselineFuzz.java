package lab.fuzz;
import java.nio.charset.StandardCharsets;
public final class BaselineFuzz {
    public static void fuzzerTestOneInput(byte[] data){
        String name=new String(data,StandardCharsets.UTF_8);
        if(FilenamePolicy.baseline(name)!=FilenamePolicy.expected(name))throw new AssertionError("POLICY_VIOLATION_FILENAME");
    }
}
