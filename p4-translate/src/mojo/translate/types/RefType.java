/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.types;

import mojo.translate.Tree;
import mojo.translate.builtinTypes.Addr;
import mojo.translate.builtinTypes.Null;
import mojo.translate.builtinTypes.Refany;
import mojo.translate.builtinTypes.Text;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.MOVE;

public abstract class RefType extends mojo.semant.types.RefType {
    private static void Compile(T t) {
        Type.Compile(t.target);
    }

    private static Tree.Stm GenInit(T t, Tree.Exp lvalue, boolean zeroed) {
        assert t != null;
        if (zeroed) return null;
        return MOVE(lvalue, CONST(0));
    }

    private static int hash(T p) {
        var hash = 839;
        var target = Type.Strip(p.target);
        if (target != null)
            hash = hash * 43 + target.getClass().hashCode();
        return hash;
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        if (Type.IsEqual(p, Text.T, null)) {
            x.tag = "$text";
            x.nodes = new Type.T[0];
        } else if (Type.IsEqual(p, Refany.T, null)) {
            x.tag = "$refany";
            x.nodes = new Type.T[0];
        } else if (Type.IsEqual(p, Addr.T, null)) {
            x.tag = "$address";
            x.nodes = new Type.T[0];
        } else if (Type.IsEqual(p, Null.T, null)) {
            x.tag = "$null";
            x.nodes = new Type.T[0];
        } else {
            x.buf.append("REF");
            x.nodes = new Type.T[]{p.target};
        }
    }

    static {
        Type.Methods(T.class,
                     t -> Compile((T)t),
                     (t,e,z) -> GenInit((T)t,e,z),
                     t -> hash((T)t),
                     (t,info) -> FPrint((T)t,info));
    }
}
