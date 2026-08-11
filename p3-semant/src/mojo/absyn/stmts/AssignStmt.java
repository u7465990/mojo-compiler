/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.stmts;

import mojo.absyn.exprs.Expr;
import org.antlr.v4.runtime.Token;

public abstract class AssignStmt extends Stmt {
    protected static final class T extends Stmt.T {
        public final Expr.T lhs, rhs;
        private T(Token t, Expr.T lhs, Expr.T rhs) {
            super(t);
            this.lhs = lhs;
            this.rhs = rhs;
        }
    }

    public static T New(Token t, Expr.T lhs, Expr.T rhs) {
        return new T(t, lhs, rhs);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i));
        Expr.Print(t.lhs, i+2, ps);
        ps.print(" " + t.token.getText() + " ");
        Expr.Print(t.rhs, i+2, ps);
        ps.println(";");
    }

    static {
        Stmt.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
