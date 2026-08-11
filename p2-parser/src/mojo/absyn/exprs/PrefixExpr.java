/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import org.antlr.v4.runtime.Token;

public abstract class PrefixExpr extends Expr {
    public abstract static class T extends Expr.T {
        public final Op op;
        public final Expr.T expr;
        protected T(Token t, Op op, Expr.T expr) {
            super(t, op.precedence);
            this.op = op;
            this.expr = expr;
        }
    }

    protected static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(t.token.getText());
        if (t.expr.precedence >= t.precedence) {
            ps.print("(");
            Expr.Print(t.expr, i+2, ps);
            ps.print(")");
        } else Expr.Print(t.expr, i+2, ps);
    }
}
