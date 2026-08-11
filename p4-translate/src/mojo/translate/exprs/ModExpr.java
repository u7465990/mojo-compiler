/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Tree;
import static mojo.translate.Tree.MOD;

public abstract class ModExpr extends mojo.semant.exprs.ModExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NotBoolean,
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        return MOD(Expr.Compile(p.lhs), Expr.Compile(p.rhs));
    }
}
