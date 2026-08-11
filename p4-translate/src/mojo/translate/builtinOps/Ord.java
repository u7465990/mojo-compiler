/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.builtinOps;

import mojo.translate.Tree;
import mojo.translate.exprs.CallExpr;
import mojo.translate.exprs.Expr;

public abstract class Ord extends mojo.semant.builtinOps.Ord {
    private static Tree.Exp Compile(CallExpr.T ce) {
        return Expr.Compile(ce.args[0]);
    }

    static {
        CallExpr.Methods(T, Ord::Compile, CallExpr::NotBoolean);
    }
}
