/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Tree;
import mojo.translate.values.Value;

public abstract class NamedExpr extends mojo.semant.exprs.NamedExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NoBranch,
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        return Value.Load(Split(p), p);
    }
}
