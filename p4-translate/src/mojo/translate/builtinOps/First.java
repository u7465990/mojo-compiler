/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.builtinOps;

import mojo.translate.Tree;
import static mojo.translate.Tree.CONST;
import mojo.translate.exprs.CallExpr;
import mojo.translate.exprs.Expr;
import mojo.translate.exprs.TypeExpr;
import mojo.translate.types.ArrayType;
import mojo.translate.types.Type;

public abstract class First extends mojo.semant.builtinOps.First {
    private static Tree.Exp Compile(CallExpr.T ce) {
        var e = ce.args[0];
        Type.T t = TypeExpr.Split(e);
        if (t == null) t = Expr.TypeOf(e);
        Type.Compile(t);
        var a = ArrayType.Split(t);
        if (a != null) {
            var index = a.index();
            if (index == null) return CONST(0); // open array
            t = index;
        }
        assert Type.IsOrdinal(t);
        return CONST(Type.Min(t));
    }

    static {
        CallExpr.Methods(T, First::Compile, CallExpr::NoBranch);
    }
}
