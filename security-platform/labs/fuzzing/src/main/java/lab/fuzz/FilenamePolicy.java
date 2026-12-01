package lab.fuzz;
/** Synthetic policy fixture only; performs no file I/O. */
public final class FilenamePolicy {
    private FilenamePolicy(){}
    public static boolean baseline(String name) {
        // Deliberate fixture defect: allows characters outside the agreed filename alphabet.
        return !name.isEmpty() && name.length() <= 64 && !name.contains("/") && !name.contains("\\");
    }
    public static boolean fixed(String name) {
        return name.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,63}");
    }
    public static boolean expected(String name) {
        if(name.isEmpty()||name.length()>64||!alnum(name.charAt(0)))return false;
        for(int i=1;i<name.length();i++) {char c=name.charAt(i);if(!alnum(c)&&c!='.'&&c!='_'&&c!='-')return false;}
        return true;
    }
    private static boolean alnum(char c){return c>='a'&&c<='z'||c>='A'&&c<='Z'||c>='0'&&c<='9';}
}
