/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.stmts;

import mojo.absyn.exprs.Expr;
import org.antlr.v4.runtime.Token;

public abstract class IfStmt extends Stmt {
    protected static final class T extends Stmt.T {
        public final Expr.T expr;
        public final Stmt.T thenStmt, elseStmt;
        private T(Token t, Expr.T expr, Stmt.T thenStmt, Stmt.T elseStmt) {
            super(t);
            this.expr = expr;
            this.thenStmt = thenStmt;
            this.elseStmt = elseStmt;
        }
    }

    public static T New(Token t, Expr.T expr, Stmt.T thenStmt, Stmt.T elseStmt) {
        return new T(t, expr, thenStmt, elseStmt);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i) + t.token.getText() + " ");
        Expr.Print(t.expr, i+2, ps);
        ps.println(" then");
        Stmt.Print(t.thenStmt, i+2, ps);
        if (t.elseStmt != null) {
            ps.println(" ".repeat(i) + "else");
            Stmt.Print(t.elseStmt, i+2, ps);
        }
    }

    static {
        Stmt.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
