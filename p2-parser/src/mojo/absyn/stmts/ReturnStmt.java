/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.stmts;

import mojo.absyn.exprs.Expr;
import org.antlr.v4.runtime.Token;

public abstract class ReturnStmt extends Stmt {
    protected static final class T extends Stmt.T {
        public final Expr.T expr;
        private T(Token t, Expr.T expr) {
            super(t);
            this.expr = expr;
        }
    }

    public static T New(Token t, Expr.T expr) {
        return new T(t, expr);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i) + t.token.getText());
        if (t.expr != null) {
            ps.print(" ");
            Expr.Print(t.expr, i+2, ps);
        }
        ps.println(";");
    }

    static {
        Stmt.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
