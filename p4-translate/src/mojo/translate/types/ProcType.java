/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.types;

import mojo.translate.Tree;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.MOVE;
import mojo.translate.values.Formal;
import mojo.translate.values.Value;

public abstract class ProcType extends mojo.semant.types.ProcType {
    private static void Compile(T t) {
        Type.Compile(t.result);
        for (var v : t.scope) Type.Compile(Value.TypeOf(v));
    }

    private static Tree.Stm GenInit(T t, Tree.Exp lvalue, boolean zeroed) {
        assert t != null;
        if (zeroed) return null;
        return MOVE(lvalue, CONST(0));
    }


    private static int hash(T p) {
        var hash = 0;
        for (var v: p.scope) {
            var f = Formal.Split(v);
            hash = hash * 23 + v.name.hashCode();
            hash = hash * 37 + f.mode().ordinal();
        }
        return hash;
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        x.buf.append("PROC(");

        /* count the nodes */
        {
            var n = 0;
            for (var v: p.scope) n += Value.AddFPTag(v, x);
            x.buf.append(")");
            if (p.result != null) { x.buf.append(" => ?"); n += 1; }
            x.nodes = new Type.T[n];
        }

        var n = 0;
        for (var v: p.scope) n = Value.AddFPEdges(v, x, n);
        if (p.result != null) { x.nodes[n++] = p.result; }
        // n = ESet.AddFPEdges(p.raises, x, n);
    }

    static {
        Type.Methods(T.class,
                     t -> Compile((T)t),
                     (t,e,z) -> GenInit((T)t,e,z),
                     t -> hash((T)t),
                     (t,info) -> FPrint((T)t, info));
    }
}
