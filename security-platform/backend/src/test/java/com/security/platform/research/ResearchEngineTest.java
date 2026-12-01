package com.security.platform.research;
import com.security.platform.scan.engine.SpotBugsExit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.jar.*;
import static org.junit.jupiter.api.Assertions.*;
class ResearchEngineTest {
    @TempDir Path temp;
    @Test void findingsOnlyDoesNotMeanIncomplete(){for(int i=0;i<8;i++)assertEquals(i>=2,SpotBugsExit.incomplete("SpotBugs ended with exit code "+i));assertTrue(SpotBugsExit.incomplete("The following classes needed for analysis were missing:"));}
    @Test void bfsHandlesCyclesAndSelectsShortestPath(){var g=new CallGraph();g.edge(new CallGraph.Edge("a","b","invokestatic",1));g.edge(new CallGraph.Edge("b","a","invokestatic",2));g.edge(new CallGraph.Edge("b","c","invokestatic",3));g.edge(new CallGraph.Edge("a","c","invokestatic",4));g.method("isolated");assertEquals(1,g.find("a","c").edges().size());assertEquals("UNKNOWN",g.find("isolated","c").status());}
    static class Sample {static int entry(String s){return helper(s);}static int helper(String s){return s.length();}static int isolated(){return 0;}}
    @Test void readsActualCompiledBytecode()throws Exception{
        String owner=Sample.class.getName();String name=owner.replace('.','/')+".class";Path p=temp.resolve("fixture.jar");
        try(var out=new JarOutputStream(Files.newOutputStream(p));var in=Sample.class.getClassLoader().getResourceAsStream(name)){assertNotNull(in);out.putNextEntry(new JarEntry("BOOT-INF/classes/"+name));in.transferTo(out);out.closeEntry();}
        var a=JarCallGraph.read(p);var g=a.graph();var r=g.find(owner+"#entry(Ljava/lang/String;)I","java.lang.String#length()I");assertEquals("REACHABLE",r.status());assertEquals(2,r.edges().size());assertEquals("UNKNOWN",g.find(owner+"#isolated()I","java.lang.String#length()I").status());
    }
}
