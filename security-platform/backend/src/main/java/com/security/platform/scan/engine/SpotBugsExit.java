package com.security.platform.scan.engine;
import java.util.Locale;
import java.util.regex.Pattern;
/** SpotBugs 4.8.6 ExitCodes: bugs=1, missing=2, errors=4. Unknown bits are conservative. */
public final class SpotBugsExit {
    private SpotBugsExit() {}
    public static boolean incomplete(String log) {
        String lower=log.toLowerCase(Locale.ROOT);
        if(lower.contains("classes needed for analysis were missing") || lower.contains("missing classes")) return true;
        var m=Pattern.compile("SpotBugs ended with exit code (\\d+)",Pattern.CASE_INSENSITIVE).matcher(log);
        while(m.find()) {try {if((Integer.parseInt(m.group(1)) & ~1)!=0) return true;} catch(NumberFormatException e){return true;}}
        return false;
    }
}
