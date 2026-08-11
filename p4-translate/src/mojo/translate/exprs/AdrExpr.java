/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Tree;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.CONST;

public abstract class AdrExpr extends mojo.semant.exprs.AdrExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NotBoolean,
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        // TODO
        return Expr.CompileAddress(p.expr);
    }
}
