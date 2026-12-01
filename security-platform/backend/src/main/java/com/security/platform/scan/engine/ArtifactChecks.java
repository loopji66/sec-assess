package com.security.platform.scan.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;

/** Structural report checks only. No vulnerability normalization or verdicts. */
public final class ArtifactChecks {
    private ArtifactChecks() {}
    public record Check(Integer count, boolean partial, String note) {}
    public static Check json(ObjectMapper mapper, Path report, String kind) throws IOException {
        if (!Files.isRegularFile(report) || Files.size(report)==0) throw new IOException("Missing/empty fresh report");
        JsonNode root=mapper.readTree(report.toFile());
        if(root==null||!root.isObject()) throw new IOException("Expected JSON object");
        return switch(kind) {
            case "SEMGREP" -> {
                JsonNode results=arr(root,"results"); JsonNode errors=arr(root,"errors");
                boolean incomplete=!errors.isEmpty();
                yield new Check(results.size(),incomplete,"Semgrep raw matches; reported errors="+errors.size());
            }
            case "SYFT" -> {
                if(!"CycloneDX".equals(root.path("bomFormat").asText())) throw new IOException("Expected CycloneDX");
                JsonNode components=root.path("components");
                if(!components.isMissingNode()&&!components.isArray()) throw new IOException("Invalid components");
                yield new Check(components.size(),false,"CycloneDX top-level components, not vulnerabilities");
            }
            case "GRYPE" -> new Check(arr(root,"matches").size(),false,"Grype raw vulnerability matches, not validated findings");
            case "CODEQL" -> {
                int n=0; boolean partial=false;
                JsonNode runs=arr(root,"runs"); if(runs.isEmpty()) throw new IOException("Empty SARIF runs");
                for(JsonNode run:runs){
                    if(run.has("results")) n+=arr(run,"results").size();
                    for(JsonNode inv:run.path("invocations")) if(inv.has("executionSuccessful")&&!inv.path("executionSuccessful").asBoolean()) partial=true;
                }
                yield new Check(n,partial,"SARIF raw results; Java no-build mode has accuracy limits");
            }
            default -> throw new IOException("Unsupported JSON kind");
        };
    }
    private static JsonNode arr(JsonNode n,String key) throws IOException {
        if(!n.path(key).isArray()) throw new IOException("Missing array: "+key);
        return n.path(key);
    }
    public static Check spotbugs(Path report) throws Exception {
        if(!Files.isRegularFile(report)||Files.size(report)==0) throw new IOException("Missing fresh SpotBugs XML");
        var factory=DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities",false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,"");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");
        factory.setXIncludeAware(false); factory.setExpandEntityReferences(false);
        Element root=factory.newDocumentBuilder().parse(report.toFile()).getDocumentElement();
        if(!"BugCollection".equals(root.getTagName())) throw new IOException("Expected BugCollection");
        boolean partial=root.getElementsByTagName("MissingClass").getLength()>0||root.getElementsByTagName("Error").getLength()>0;
        var errors=root.getElementsByTagName("Errors");
        if(errors.getLength()>0){Element e=(Element)errors.item(0);for(String attr:new String[]{"errors","missingClasses"}) if(e.hasAttribute(attr)&&!"0".equals(e.getAttribute(attr))) partial=true;}
        return new Check(root.getElementsByTagName("BugInstance").getLength(),partial,"SpotBugs raw bug instances");
    }
}
