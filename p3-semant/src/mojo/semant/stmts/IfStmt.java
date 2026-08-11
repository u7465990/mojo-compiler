/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.stmts;

import mojo.misc.Error;
import mojo.semant.builtinTypes.Bool;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.exprs.Expr;
import mojo.semant.types.Type;

public abstract class IfStmt extends mojo.absyn.stmts.IfStmt {
    static {
        Stmt.Methods(T.class, (t,c) -> Check((T)t, c));
    }

    protected static Type.T Check(T p, Stmt.CheckContext c) {
        // TODO:
        // - check expr
        // - if type of expr not boolean
        //   error "if condition must be a boolean"
        // - check thenStmt
        // - check elseStmt
        // - return null if either checks null otherwise ErrType.T
        // Type-check the condition expression
        Expr.TypeCheck(p.expr);
        Type.T condType = Expr.TypeOf(p.expr);

        // Condition must be boolean
        if (condType != ErrType.T && !Type.IsEqual(condType, Bool.T, null)) {
            Error.Msg(p.expr.token, "if condition must be a boolean");
        }

        // Type-check the then branch
        Stmt.TypeCheck(p.thenStmt, c);

        // Type-check the else branch if present
        if (p.elseStmt != null) {
            Stmt.TypeCheck(p.elseStmt, c);
        }

        return null; // If statement has no type
    }
}
