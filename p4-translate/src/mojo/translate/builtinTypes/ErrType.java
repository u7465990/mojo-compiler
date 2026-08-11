/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.builtinTypes;

import mojo.translate.Tree;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.MOVE;
import mojo.translate.types.Type;
import mojo.translate.types.TypeFP;

public abstract class ErrType extends mojo.semant.builtinTypes.ErrType {
    static {
        Type.Methods(T.class,
                     (t) -> Compiler((T)t),
                     (t,e,z) -> GenInit((T)t,e,z),
                     _ -> 4,
                     (t,x) -> FPrint((T)t,x));
    }

    private static void Compiler(T p) { assert p != null; }

    private static Tree.Stm GenInit(T t, Tree.Exp lvalue, boolean zeroed) {
        assert t != null;
        if (zeroed) return null;
        return MOVE(lvalue, CONST(0));
    }    

    private static void FPrint(T t, TypeFP.FPInfo x) {
        assert t != null;
        x.tag = "$ErrType";
        x.nodes = new Type.T[0];
    }
}
