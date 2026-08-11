/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.builtinOps;

import mojo.translate.Tree;
import mojo.translate.exprs.CallExpr;
import mojo.translate.exprs.Expr;
import mojo.translate.exprs.TypeExpr;
import mojo.translate.types.Type;

public abstract class Val extends mojo.semant.builtinOps.Val {
    private static Tree.Exp Compile(CallExpr.T ce) {
        var e = ce.args[1];
        var t = TypeExpr.Split(e);
        if (t != null) Type.Compile(t);
        return Expr.Compile(ce.args[0]);
    }

    static {
        CallExpr.Methods(T, Val::Compile, CallExpr::NoBranch);
    }
}
