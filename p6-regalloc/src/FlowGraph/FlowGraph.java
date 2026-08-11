/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package FlowGraph;

import Graph.Graph;
import Translate.Temp;
import java.util.Set;

/**
 * A control flow graph is a directed graph in which each edge indicates a
 * possible flow of control. Also, each node in the graph defines a set of
 * temporaries; each node uses a set of temporaries; and each node is, or is
 * not, a <strong>move</strong> instruction.
 * 
 * @see AssemFlowGraph
 */

public abstract class FlowGraph<K,N> extends Graph<K,N> {
    /**
     * The set of temporaries defined by this instruction or block
     */
    public abstract Set<Temp> def(N node);

    /**
     * The set of temporaries used by this instruction or block
     */
    public abstract Set<Temp> use(N node);

    /**
     * Print a human-readable dump for debugging.
     */
    @Override
    public void show(java.io.PrintWriter out) {
        for (var n : nodes()) {
            out.print(n);
            out.print(":");
            for (Temp t : def(n)) {
                out.print(" ");
                out.print(t);
            }
            out.print(" <-");
            for (Temp t : use(n)) {
                out.print(" ");
                out.print(t);
            }
            out.print("; goto");
            for (N s : succs(n)) {
                out.print(" ");
                out.print(s);
            }
            out.println();
        }
        out.flush();
    }
}
