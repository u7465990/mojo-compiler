/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.types;

import mojo.translate.builtinTypes.Bool;
import mojo.translate.builtinTypes.Char;
import mojo.translate.Tree;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.MOVE;

public abstract class EnumType extends mojo.semant.types.EnumType {
    private static void Compile(T t) {
        assert t != null;
    }

    private static Tree.Stm GenInit(T t, Tree.Exp lvalue, boolean zeroed) {
        assert t != null;
        if (zeroed) return null;
        return MOVE(lvalue, CONST(0));
    }

    private static int hash(T p) {
        var hash = 37;
        for (var v: p.scope)
            hash = hash * 67 + v.name.hashCode();
        return hash;
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        if (Type.IsEqual(p, Char.T, null)) {
            x.tag = "$char";
            x.nodes = new Type.T[0];
        } else if (Type.IsEqual(p, Bool.T, null)) {
            x.tag = "$boolean";
            x.nodes = new Type.T[0];
        } else {
            x.buf.append("ENUM");
            for (var v: p.elements) {
                x.buf.append(' ');
                x.buf.append(v.name);
            }
            x.nodes = new Type.T[0];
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
