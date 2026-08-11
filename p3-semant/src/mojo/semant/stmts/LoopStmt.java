/* Copyright (C) 1997-2026, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.stmts;

import mojo.misc.Error;
import mojo.semant.builtinTypes.Bool;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.exprs.Expr;
import mojo.semant.types.Type;

public abstract class LoopStmt extends mojo.absyn.stmts.LoopStmt {
    static {
        Stmt.Methods(T.class, (t,c) -> Check((T)t, c));
    }

    protected static Type.T Check(T p, Stmt.CheckContext c) {
        // TODO:
        // - check whileExpr
        // - if type of whileExpr is not boolean
        //   error: "loop while condition must be a boolean"
        // - check stmt
        // - check untilExpr
        // - if type of untilExpr is not boolean
        //   error: "loop until condition must be a boolean"
        // Check while condition if present
        if (p.whileExpr != null) {
            Expr.TypeCheck(p.whileExpr);
            Type.T whileType = Expr.TypeOf(p.whileExpr);
            if (whileType != ErrType.T && !Type.IsEqual(whileType, Bool.T, null)) {
                Error.Msg(p.whileExpr.token, "loop while condition must be a boolean");
            }
        }

        // Check until condition if present
        if (p.untilExpr != null) {
            Expr.TypeCheck(p.untilExpr);
            Type.T untilType = Expr.TypeOf(p.untilExpr);
            if (untilType != ErrType.T && !Type.IsEqual(untilType, Bool.T, null)) {
                Error.Msg(p.untilExpr.token, "loop until condition must be a boolean");
            }
        }

        // Check the loop body with a new context that records this loop for break statements
        Stmt.CheckContext loopCtx = new Stmt.CheckContext(c.returnOK(), c.returnType(), p);
        Stmt.TypeCheck(p.stmt, loopCtx);

        return null; // Loop statement has no type
    }
}
