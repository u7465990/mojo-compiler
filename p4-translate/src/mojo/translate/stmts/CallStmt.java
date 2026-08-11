/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.stmts;

import Translate.Tree;
import static mojo.translate.Tree.EXP;
import mojo.translate.exprs.Expr;

public abstract class CallStmt extends mojo.semant.stmts.CallStmt {
    static {
        Stmt.Methods(T.class, (t,_) -> Compile((T)t));
    }

    private static Tree.Stm Compile(T p) {
        return EXP(Expr.Compile(p.expr));
    }
}
