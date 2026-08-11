/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Tree;

public abstract class PlusExpr extends mojo.semant.exprs.PlusExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NotBoolean,
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        return Expr.Compile(p.expr);
    }
}
