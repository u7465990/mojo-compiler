/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package FlowGraph;

import Assem.Instr;
import Assem.Instr.LABEL;
import Translate.Temp;
import Translate.Temp.Label;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AssemFlowGraph extends FlowGraph<Instr,AssemNode> {
    @Override
    public Set<Temp> def(AssemNode node) {
        return node.def;
    }

    @Override
    public Set<Temp> use(AssemNode node) {
        return node.use;
    }

    /**
     * My implementaqtion builds a flowgraph node per basic block.
     */
    final Map<Label, AssemNode> blocks = new LinkedHashMap<>();

    public AssemFlowGraph(List<Instr> insns) {
        AssemNode from = null;
        boolean seenStm = false;
        for (Instr i : insns) {
            if (i instanceof LABEL l) {
                if (from == null) {
                    from = new AssemNode(size());
                    put(i, from);
                    seenStm = false;
                } else if (seenStm) {
                    var to = new AssemNode(size());
                    put(i, to);
                    addEdge(from, to);
                    from = to;
                    seenStm = false;
                }
                blocks.put(l.label, from);
            } else {
                assert i != null;
                if (from == null) {
                    from = new AssemNode(size());
                    put(i, from);
                }
                seenStm = true;
                from.instrs.add(i);
                if (i.jumps.length != 0)
                    from = null;
            }
        }
        for (AssemNode n : nodes()) {
            for (Instr i : n.instrs) {
                for (Temp u : i.use)
                    if (!n.def.contains(u))
                        n.use.add(u);
                Collections.addAll(n.def, i.def);
            }
            Instr i = n.instrs.getLast();
            for (Label l : i.jumps) {
                AssemNode to = blocks.get(l);
                if (to != null)
                    addEdge(n, to);
            }
        }
    }

    /**
     * Print a human-readable dump for debugging.
     */
    @Override
    public void show(java.io.PrintWriter out) {
        for (AssemNode n : nodes()) {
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
            for (AssemNode s : succs(n)) {
                out.print(" ");
                out.print(s);
            }
            var live = n.liveOut;
            if (live != null) {
                out.print("; live:");
                for (Temp t : live) {
                    out.print(" ");
                    out.print(t);
                }
            }
            out.println();
        }
        out.flush();
    }
}
