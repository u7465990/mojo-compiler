/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import org.antlr.v4.runtime.Token;

/**
 * Expr = Expr "[" Expr "]".
 */
public abstract class SubscriptExpr extends Expr {
    protected static final class T extends Expr.T {
        public Expr.T expr; // not final to allow for auto-magic dereference rewrite
        public Expr.T index; // not final to allow for bounds check rewrite
        private T(Token t, Expr.T expr, Expr.T index) {
            super(t, Op.BRACK.precedence);
            this.expr = expr;
            this.index = index;
        }
        public Expr.T biased; // non-zero-based index bias
        public int depth; // open array depth before subscripting
    }

    public static T New(Token t, Expr.T a, Expr.T b) {
        return new T(t, a, b);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        if (t.expr.precedence >= t.precedence) {
            ps.print("(");
            Expr.Print(t.expr, i+2, ps);
            ps.print(")");
        } else Expr.Print(t.expr, i+2, ps);
        ps.print(t.token.getText());
        Expr.Print(t.index, i+2, ps);
        ps.print("]");
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
