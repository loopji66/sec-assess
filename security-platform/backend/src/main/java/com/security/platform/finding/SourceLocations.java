package com.security.platform.finding;

import java.net.URI;
import java.util.*;
import static com.security.platform.finding.FindingModels.Scope;

/** Lexical path mapping only: never opens source files named by tool reports. */
final class SourceLocations {
    record Location(String file, Scope scope) {}
    private final String root, javaSource;
    private final List<String> sources;
    SourceLocations(String root, String javaSource, List<String> sources) {
        this.root=clean(root); this.javaSource=clean(javaSource); this.sources=sources.stream().map(SourceLocations::clean).toList();
    }
    Location locate(String raw, boolean relativeToJava) {
        if(raw==null||raw.isBlank())return new Location(null,Scope.UNKNOWN);
        String p=raw;
        try {
            if(p.startsWith("file:")) {URI uri=URI.create(p);if(uri.getAuthority()!=null&&!uri.getAuthority().isEmpty())return unknown();p=uri.getPath();}
            else if(p.matches("^[a-zA-Z][a-zA-Z0-9+.-]*:.*")&&!p.matches("^[A-Za-z]:[\\\\/].*"))return unknown();
            else if(relativeToJava&&!p.matches("^[A-Za-z]:[\\\\/].*")) p=URI.create(p.replace('\\','/').replace(" ","%20")).getPath();
        } catch(IllegalArgumentException e){return unknown();}
        p=clean(p); if(p.startsWith("/")&&p.matches("^/[A-Za-z]:/.*"))p=p.substring(1);
        if(p.isBlank()||Arrays.asList(p.split("/")).contains(".."))return unknown();
        if(p.startsWith("/")||p.matches("^[A-Za-z]:/.*")) {
            if(!within(p,root))return new Location(null,Scope.OUTSIDE_DECLARED_SCOPE);
            p=p.substring(root.length()).replaceFirst("^/+", "");
        } else if(relativeToJava&&!javaSource.isBlank()&&!within(p,javaSource)) p=javaSource+"/"+p;
        if(p.isBlank())return unknown();
        String file=p;
        return new Location(file,sources.stream().anyMatch(s->within(file,s))?Scope.IN_DECLARED_SCOPE:Scope.OUTSIDE_DECLARED_SCOPE);
    }
    private boolean within(String p,String base){
        if(base.isBlank())return false;
        // Windows path comparison is case-insensitive; preserve display spelling.
        if(root.matches("^[A-Za-z]:/.*")){p=p.toLowerCase(Locale.ROOT);base=base.toLowerCase(Locale.ROOT);}
        return p.equals(base)||p.startsWith(base+"/");
    }
    private static Location unknown(){return new Location(null,Scope.UNKNOWN);}
    private static String clean(String p){return p==null?"":p.replace('\\','/').replaceAll("/+","/").replaceFirst("^(\\./)+", "").replaceAll("/+$", "");}
}
