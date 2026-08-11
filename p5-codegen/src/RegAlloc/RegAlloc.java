/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package RegAlloc;

import Assem.Instr;
import Translate.Temp;
import Translate.Tree;
import Translate.Tree.Exp.TEMP;
import Translate.Tree.Stm.MOVE;
import java.util.*;

public class RegAlloc implements Temp.Map {
    FlowGraph.AssemFlowGraph cfg;
    Liveness ig;
    public Temp[] spills;
    Color color;

    @Override
    public Temp get(Temp temp) {
        Temp t = ig.get(temp).color;
        if (t == null)
            t = temp;
        return t;
    }

    public RegAlloc(Translate.Frame frame, List<Instr> insns,
            java.io.PrintWriter out) {
        for (;;) {
            out.println("# Control Flow Graph:");
            cfg = new FlowGraph.AssemFlowGraph(insns);
            cfg.show(out);
            ig = new Liveness(cfg, frame);
            out.println("# Liveness:");
            cfg.show(out);
            out.println("# Interference Graph:");
            ig.show(out);
            color = new Color(ig, frame);
            spills = color.spills();
            if (spills == null)
                break;
            out.println("# Spills:");
            for (Temp s : spills)
                out.println(s);
            out.flush();
            throw new Error("Spilling unimplemented");
        }
        out.println("# Register Allocation:");
        for (Node n : ig.nodes()) {
            out.print(n.temp);
            out.print("->");
            out.println(n.color);
        }
    }
}
