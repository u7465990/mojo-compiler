/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.types;

import mojo.misc.TInt;
import mojo.translate.Tree;
import mojo.translate.builtinTypes.Int;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.MOVE;

public abstract class SubrangeType extends mojo.semant.types.SubrangeType {
    private static void Compile(T p) {
        Type.Compile(p.base);
    }

    private static Tree.Stm GenInit(T p, Tree.Exp lvalue, boolean zeroed) {
        Type.Check(p);
        if (TInt.LT(TInt.Zero, p.min) || TInt.LT(p.max, TInt.Zero))
            return MOVE(lvalue, CONST(p.min));
        if (zeroed) return null;
        return MOVE(lvalue, CONST(0));
    }

    private static int hash(T p) {
        var hash = Type.Hash(p.base);
        var min = TInt.ToInt(p.min);
        hash = hash * 487 + ((min == null) ? 19 : min);
        var max = TInt.ToInt(p.max);
        hash = hash * 487 + ((max == null) ? 23 : min);
        return hash;
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        x.buf.append("SUBRANGE ");
        x.buf.append(p.min);
        x.buf.append(' ');
        x.buf.append(p.max);
        if (p.base == Int.T || Type.Base(p.base) == Int.T)
            x.nodes = new Type.T[0];
        else
            x.nodes = new Type.T[]{p.base};
    }

    static {
        Type.Methods(T.class,
                     t -> Compile((T)t),
                     (t,e,z) -> GenInit((T)t,e,z),
                     t -> hash((T)t),
                     (t,info) -> FPrint((T)t,info));
    }
}
