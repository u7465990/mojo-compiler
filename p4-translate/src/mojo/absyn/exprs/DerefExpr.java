/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import org.antlr.v4.runtime.Token;

/**
 * Expr = Expr "^"
 */
public abstract class DerefExpr extends Expr {
    protected static final class T extends Expr.T {
        public final Expr.T expr;
        private T(Token t, Expr.T expr) {
            super(t, Op.DEREF.precedence);
            this.expr = expr;
        }
    }

    public static T New(Token t, Expr.T a) {
        return new T(t, a);
    }

    private static void Print(T p, int i, java.io.PrintStream ps) {
        if (p.expr.precedence >= p.precedence) {
            ps.print("(");
            Expr.Print(p.expr, i+2, ps);
            ps.print(")");
        } else Expr.Print(p.expr, i+2, ps);
        ps.print(p.token.getText());
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
