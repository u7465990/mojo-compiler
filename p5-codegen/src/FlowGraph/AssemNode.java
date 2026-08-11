/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package FlowGraph;

import Assem.Instr;
import Translate.Temp;
import java.util.*;

public class AssemNode {
    public final List<Instr> instrs = new LinkedList<>();
    public final Set<Temp> def = new LinkedHashSet<>();
    public final Set<Temp> use = new LinkedHashSet<>();
    public final int index;
    public AssemNode(int i) {
        index = i;
    }
    public Set<Temp> liveIn, liveOut;
    @Override
    public String toString() { return String.valueOf(index); }
    public boolean equals(AssemNode n) { return index == n.index; }
}
