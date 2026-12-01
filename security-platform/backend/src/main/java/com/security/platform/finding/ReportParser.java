package com.security.platform.finding;

import com.fasterxml.jackson.databind.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import static com.security.platform.finding.FindingModels.*;

/** Parse native tool formats; preserve every observation and its original record pointer. */
final class ReportParser {
    record Parsed(List<Observation> observations,List<Component> components) {}
    private static final Pattern CWE=Pattern.compile("(?i)cwe[-/ :_]*(0*[1-9][0-9]*)\\b");
    private final ObjectMapper mapper;
    ReportParser(ObjectMapper mapper){this.mapper=mapper;}
    Parsed parse(String tool,Path path,String artifact,SourceLocations locations)throws Exception {
        if(tool.equals("SPOTBUGS"))return new Parsed(spotbugs(path,artifact,locations),List.of());
        JsonNode root=mapper.readTree(path.toFile());
        if(root==null||!root.isObject())throw new IOException("Expected report object");
        return switch(tool){
            case "SEMGREP" -> new Parsed(semgrep(root,artifact,locations),List.of());
            case "CODEQL" -> new Parsed(codeql(root,artifact,locations),List.of());
            case "GRYPE" -> new Parsed(grype(root,artifact),List.of());
            case "SYFT" -> new Parsed(List.of(),syft(root,artifact));
            default -> throw new IOException("Unsupported tool");
        };
    }
    private List<Observation> semgrep(JsonNode root,String artifact,SourceLocations locations)throws IOException {
        List<Observation> out=new ArrayList<>();int i=0;
        for(JsonNode r:array(root,"results")){
            JsonNode extra=r.path("extra"),meta=extra.path("metadata");String rule=text(r,"check_id"),nativeSeverity=text(extra,"severity");
            out.add(sast("SEMGREP",rule,rule,text(extra,"message"),cwes(meta.path("cwe")),semgrepSeverity(nativeSeverity),nativeSeverity,text(r,"path"),number(r.path("start").path("line")),number(r.path("end").path("line")),locations,false,artifact,"/results/"+i++));
        }return out;
    }
    private List<Observation> codeql(JsonNode root,String artifact,SourceLocations locations)throws IOException {
        List<Observation> out=new ArrayList<>();int ri=0;
        for(JsonNode run:array(root,"runs")){
            Map<String,JsonNode> rules=new HashMap<>();
            for(JsonNode rule:run.path("tool").path("driver").path("rules"))rules.put(text(rule,"id"),rule);
            // Preserve one result per SARIF result; additional locations/flows stay in original SARIF.
            int i=0;if(run.has("results")&&!run.path("results").isArray())throw new IOException("Invalid SARIF results");
            for(JsonNode r:run.path("results")){
                String ruleId=text(r,"ruleId");JsonNode rule=rules.getOrDefault(ruleId,r.path("missing"));JsonNode properties=rule.path("properties");
                JsonNode loc=r.path("locations").path(0).path("physicalLocation"), uri=loc.path("artifactLocation"), region=loc.path("region");
                String raw=text(uri,"uri");
                if(raw.isBlank()&&uri.path("index").isIntegralNumber()){int index=uri.path("index").asInt();if(index>=0)raw=text(run.path("artifacts").path(index).path("location"),"uri");}
                String base=text(uri,"uriBaseId");
                if(!base.isBlank()&&!base.equals("%SRCROOT%")) raw="unresolved-base:"+base+":"+raw;
                String score=text(properties,"security-severity"),level=text(r,"level");
                out.add(sast("CODEQL",ruleId,first(text(rule.path("shortDescription"),"text"),text(rule,"name"),ruleId),text(r.path("message"),"text"),cwes(properties.path("tags")),scoreSeverity(score),first(score,level),raw,number(region.path("startLine")),number(region.path("endLine")),locations,true,artifact,"/runs/"+ri+"/results/"+i++));
            }ri++;
        }return out;
    }
    private List<Observation> spotbugs(Path file,String artifact,SourceLocations locations)throws Exception{
        var f=DocumentBuilderFactory.newInstance();f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,"");f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");f.setXIncludeAware(false);f.setExpandEntityReferences(false);
        Element root=f.newDocumentBuilder().parse(file.toFile()).getDocumentElement();if(!root.getTagName().equals("BugCollection"))throw new IOException("Expected BugCollection");
        Map<String,Element> patterns=new HashMap<>();var ps=root.getElementsByTagName("BugPattern");for(int i=0;i<ps.getLength();i++){Element p=(Element)ps.item(i);patterns.put(p.getAttribute("type"),p);}
        var bugs=root.getElementsByTagName("BugInstance");List<Observation> out=new ArrayList<>();
        for(int i=0;i<bugs.getLength();i++){
            Element b=(Element)bugs.item(i),p=patterns.get(b.getAttribute("type"));String rule=b.getAttribute("type"),raw="";Integer start=null,end=null;
            // Only direct SourceLine children: do not accidentally pick a class declaration or unrelated nested annotation.
            Element line=null;for(Node n=b.getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof Element e&&e.getTagName().equals("SourceLine")){if(line==null)line=e;if(e.getAttribute("primary").equals("true")){line=e;break;}}
            if(line!=null){raw=line.getAttribute("sourcepath");start=integer(line.getAttribute("start"));end=integer(line.getAttribute("end"));}
            var cwe=new TreeSet<String>();if(p!=null){Integer id=integer(p.getAttribute("cweid"));if(id!=null)cwe.add("CWE-"+id);}
            Integer id=integer(b.getAttribute("cweid"));if(id!=null)cwe.add("CWE-"+id);
            String title=p==null?rule:first(childText(p,"ShortDescription"),rule);
            out.add(sast("SPOTBUGS",rule,title,first(childText(b,"LongMessage"),childText(b,"ShortMessage")),List.copyOf(cwe),Severity.UNKNOWN,"priority="+b.getAttribute("priority")+"; rank="+b.getAttribute("rank"),raw,start,end,locations,true,artifact,"/BugCollection/BugInstance["+(i+1)+"]"));
        }return out;
    }
    private List<Observation> grype(JsonNode root,String artifact)throws IOException{
        List<Observation> out=new ArrayList<>();int i=0;
        for(JsonNode r:array(root,"matches")){
            JsonNode v=r.path("vulnerability"),a=r.path("artifact");String id=text(v,"id"),name=text(a,"name"),version=text(a,"version"),purl=text(a,"purl"),nativeSeverity=text(v,"severity");
            String fix="";List<String> versions=new ArrayList<>();for(JsonNode ver:v.path("fix").path("versions"))versions.add(ver.asText());if(!versions.isEmpty())fix="\nFixed versions (tool-reported): "+String.join(", ",versions);
            out.add(new Observation("GRYPE","SCA",id,first(id,"Unknown vulnerability")+" · "+name,text(v,"description")+fix,List.of(),namedSeverity(nativeSeverity),nativeSeverity,"",null,null,null,name,version,purl,id,Scope.NOT_APPLICABLE,artifact,"/matches/"+i++));
        }return out;
    }
    private List<Component> syft(JsonNode root,String artifact)throws IOException{
        if(!text(root,"bomFormat").equals("CycloneDX"))throw new IOException("Expected CycloneDX");
        List<Component> out=new ArrayList<>();int i=0;
        if(!root.has("components"))return out;
        for(JsonNode c:array(root,"components"))out.add(new Component(text(c,"name"),text(c,"version"),text(c,"group"),text(c,"purl"),text(c,"bom-ref"),text(c,"type"),artifact,"/components/"+i++));return out;
    }
    private Observation sast(String tool,String rule,String title,String desc,List<String> cwes,Severity severity,String nativeSeverity,String raw,Integer line,Integer end,SourceLocations locations,boolean relativeToJava,String artifact,String pointer){
        var loc=locations.locate(raw,relativeToJava);return new Observation(tool,"SAST",rule,first(title,rule,"Unknown rule"),desc,cwes,severity,nativeSeverity,raw,loc.file(),line,end,"","","","",loc.scope(),artifact,pointer);
    }
    private static List<String> cwes(JsonNode n){var set=new TreeSet<String>();if(n.isArray()){for(JsonNode e:n)extract(e.asText(),set);}else extract(n.asText(""),set);return List.copyOf(set);}
    private static void extract(String s,Set<String> out){var m=CWE.matcher(s);while(m.find()){Integer n=integer(m.group(1));if(n!=null)out.add("CWE-"+n);}}
    private static JsonNode array(JsonNode node,String key)throws IOException{if(!node.path(key).isArray())throw new IOException("Expected array: "+key);return node.path(key);}
    private static String text(JsonNode node,String key){return node.path(key).asText("");}
    private static Integer number(JsonNode n){return n.isIntegralNumber()&&n.canConvertToInt()&&n.asInt()>0?n.asInt():null;}
    private static Integer integer(String n){try{int i=Integer.parseInt(n);return i>0?i:null;}catch(NumberFormatException e){return null;}}
    private static String first(String... values){for(String s:values)if(s!=null&&!s.isBlank())return s;return "";}
    private static String childText(Element parent,String tag){for(Node n=parent.getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof Element e&&e.getTagName().equals(tag))return e.getTextContent();return "";}
    private static Severity namedSeverity(String s){try{return Severity.valueOf(s.toUpperCase(Locale.ROOT));}catch(IllegalArgumentException e){return Severity.UNKNOWN;}}
    private static Severity semgrepSeverity(String s){return switch(s.toUpperCase(Locale.ROOT)){case "ERROR"->Severity.HIGH;case "WARNING"->Severity.MEDIUM;default->namedSeverity(s);};}
    private static Severity scoreSeverity(String s){try{double n=Double.parseDouble(s);if(!Double.isFinite(n)||n<0||n>10)return Severity.UNKNOWN;return n>=9?Severity.CRITICAL:n>=7?Severity.HIGH:n>=4?Severity.MEDIUM:n>0?Severity.LOW:Severity.INFO;}catch(NumberFormatException e){return Severity.UNKNOWN;}}
}
