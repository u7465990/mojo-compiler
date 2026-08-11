/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package Graph;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class Graph<K,N> {
    private final Map<K,N> nodes = new LinkedHashMap<>();
    public Collection<N> nodes() { return nodes.values(); }

    private final Map<N, Set<N>> succs = new LinkedHashMap<>();
    private final Map<N, Set<N>> preds = new LinkedHashMap<>();

    public Set<N> succs(N n) { return succs.get(n); }
    public Set<N> preds(N n) { return preds.get(n); }

   public boolean put(K k, N n) {
        return nodes.putIfAbsent(k,n) == null
            && succs.putIfAbsent(n, new LinkedHashSet<>()) == null
            && preds.putIfAbsent(n, new LinkedHashSet<>()) == null;
    }

    public N get(K k) { return nodes.get(k); }

    public N remove(K k) {
        N n = nodes.remove(k);
        succs.values().stream().forEach(s -> s.remove(n));
        preds.values().stream().forEach(p -> p.remove(n));
        return n;
    }

    public int size() {
        return nodes.size();
    }

    public int inDegree (N n) { return preds(n).size(); }
    public int outDegree(N n) { return succs(n).size(); }
    public int degree   (N n) { return inDegree(n) + outDegree(n); }

    public boolean adj(N a, N b) {
        return succs(a).contains(b) || preds(a).contains(b);
    }

    public Set<N> adj(N n) {
        Set<N> result = new LinkedHashSet<>();
        result.addAll(succs(n));
        result.addAll(preds(n));
        return result;
    }

    private void check(N n) {
        if (nodes.containsValue(n)) return;
        throw new Error("Graph.addEdge using nodes from the wrong graph");
    }

    public boolean addEdge(N from, N to) {
        check(from); check(to);
        return succs(from).add(to) && preds(to).add(from);
    }

    public boolean removeEdge(N from, N to) {
        check(from); check(to);
        return succs(from).remove(to) && preds(to).remove(from);
    }

    /**
     * Print a human-readable dump for debugging.
     */
    public void show(java.io.PrintWriter out) {
        for (N n: nodes()) {
            out.print(n);
            out.print(":");
            for (N s: succs(n)) {
                out.print(" ");
                out.print(s);
            }
            out.println();
        }
        out.flush();
    }
}
