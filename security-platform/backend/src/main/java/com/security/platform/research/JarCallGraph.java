package com.security.platform.research;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;
import java.util.regex.*;
import java.util.spi.ToolProvider;

/** Reads application bytecode only with the JDK's javap. Does not load/execute target classes. */
public final class JarCallGraph {
    private static final Pattern INVOKE=Pattern.compile("^\\s*(\\d+):\\s+(invokevirtual|invokespecial|invokestatic|invokeinterface)\\s+.*?//\\s+(?:InterfaceMethod|Method)\\s+(.+)$");
    private static final Pattern DYNAMIC=Pattern.compile("^\\s*\\d+:\\s+invokedynamic\\b.*");
    public record Analysis(CallGraph graph,int classes,List<String> warnings){}
    public static Analysis read(Path jar)throws IOException{
        var javap=ToolProvider.findFirst("javap").orElseThrow(()->new IOException("A full JDK with javap is required"));
        var graph=new CallGraph();var warnings=new ArrayList<String>();int classes=0;long total=0;
        Path temp=Files.createTempFile("assessment-class-",".class");
        try(var zip=new JarFile(jar.toFile(),false)){
            var entries=zip.entries();while(entries.hasMoreElements()){
                var entry=entries.nextElement();String name=entry.getName();
                if(!name.startsWith("BOOT-INF/classes/")||!name.endsWith(".class")||entry.isDirectory())continue;
                String owner=name.substring("BOOT-INF/classes/".length(),name.length()-6);
                if(owner.equals("module-info")||owner.endsWith("/package-info"))continue;
                if(++classes>2000)throw new IOException("Application class limit exceeded (2000)");
                byte[] bytes;try(var input=zip.getInputStream(entry)){bytes=input.readNBytes(8*1024*1024+1);}
                total+=bytes.length;if(bytes.length>8*1024*1024||total>64L*1024*1024)throw new IOException("Bytecode analysis size limit exceeded");
                Files.write(temp,bytes);var out=new StringWriter();var err=new StringWriter();
                int rc=javap.run(new PrintWriter(out),new PrintWriter(err),"-p","-c","-s",temp.toString());
                if(rc!=0){warnings.add("javap failed: "+owner);continue;}
                parse(owner,out.toString(),graph);
            }
        }finally{Files.deleteIfExists(temp);}
        if(classes==0||graph.methods().isEmpty())throw new IOException("No application bytecode found in Spring Boot JAR");
        return new Analysis(graph,classes,List.copyOf(warnings));
    }
    static void parse(String owner,String output,CallGraph graph){
        String header=null,method=null;
        for(String line:output.split("\\R")){
            // javap prints declarations at exactly two spaces, then descriptor and Code.
            if(line.startsWith("  ")&&!line.startsWith("   ")&&line.strip().endsWith(";")){
                header=line.strip();method=null;continue;
            }
            String stripped=line.strip();
            if(stripped.startsWith("descriptor:")&&header!=null){
                String desc=stripped.substring("descriptor:".length()).trim();
                if(!desc.startsWith("(")){header=null;continue;}
                String name;
                if(header.equals("static {};"))name="<clinit>";
                else {int par=header.indexOf('(');if(par<0){header=null;continue;}String before=header.substring(0,par).strip();name=before.substring(before.lastIndexOf(' ')+1);if(name.equals(owner.replace('/','.')))name="<init>";}
                method=owner.replace('/','.')+"#"+name+desc;graph.method(method);header=null;continue;
            }
            if(method==null)continue;
            if(DYNAMIC.matcher(line).matches()){graph.dynamic();continue;}
            Matcher m=INVOKE.matcher(line);if(!m.matches())continue;
            String ref=m.group(3).trim();int colon=ref.indexOf(":(");if(colon<0)continue;
            String qualified=ref.substring(0,colon);int dot=qualified.lastIndexOf('.');
            String toOwner=dot<0?owner:qualified.substring(0,dot);String name=qualified.substring(dot+1).replace("\"","");
            String target=toOwner.replace('/','.')+"#"+name+ref.substring(colon+1);
            graph.edge(new CallGraph.Edge(method,target,m.group(2),Integer.parseInt(m.group(1))));
        }
    }
}
