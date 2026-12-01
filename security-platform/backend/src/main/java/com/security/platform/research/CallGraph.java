package com.security.platform.research;
import java.util.*;

/** Directed, descriptor-qualified declared bytecode invocation graph. */
public final class CallGraph {
    public record Edge(String from,String to,String opcode,int offset) {}
    public record PathResult(String status,List<String> nodes,List<Edge> edges) {}
    private final SortedSet<String> methods=new TreeSet<>();
    private final Map<String,List<Edge>> adjacency=new TreeMap<>();
    private int dynamicCalls;
    public void method(String id){methods.add(id);}
    public void edge(Edge e){methods.add(e.from());adjacency.computeIfAbsent(e.from(),k->new ArrayList<>()).add(e);}
    public void dynamic(){dynamicCalls++;}
    public int dynamicCalls(){return dynamicCalls;}
    public List<String> methods(){return List.copyOf(methods);}
    public List<String> targets(){var out=new TreeSet<String>();adjacency.values().forEach(es->es.forEach(e->out.add(e.to())));return List.copyOf(out);}
    public int edgeCount(){return adjacency.values().stream().mapToInt(List::size).sum();}
    public PathResult find(String entry,String sink){
        if(!methods.contains(entry)||!targets().contains(sink)&&!methods.contains(sink)) throw new IllegalArgumentException("Select a known entry and sink from the graph");
        var q=new ArrayDeque<String>();var seen=new HashSet<String>();var parent=new HashMap<String,Edge>();q.add(entry);seen.add(entry);
        while(!q.isEmpty()){
            String cur=q.remove();if(cur.equals(sink)){
                var nodes=new ArrayList<String>();var edges=new ArrayList<Edge>();nodes.add(cur);
                while(!cur.equals(entry)){Edge edge=parent.get(cur);edges.add(edge);cur=edge.from();nodes.add(cur);}
                Collections.reverse(nodes);Collections.reverse(edges);return new PathResult("REACHABLE",List.copyOf(nodes),List.copyOf(edges));
            }
            for(Edge edge:adjacency.getOrDefault(cur,List.of()))if(seen.add(edge.to())){parent.put(edge.to(),edge);q.add(edge.to());}
        }
        return new PathResult("UNKNOWN",List.of(),List.of());
    }
}
