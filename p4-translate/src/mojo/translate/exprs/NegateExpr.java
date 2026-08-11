/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Tree;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.SUB;

public abstract class NegateExpr extends mojo.semant.exprs.NegateExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NotBoolean,
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        // TODO
        Tree.Exp sub = Expr.Compile(p.expr);
        return SUB(CONST(0), sub);
    }
}
