/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import org.antlr.v4.runtime.Token;

/**
 * Expr = Expr op Expr
 */
public abstract class InfixExpr extends Expr {
    public abstract static class T extends Expr.T {
        public final Op op;
        public final Expr.T lhs, rhs;
        protected T(Token t, Op op, Expr.T lhs, Expr.T rhs) {
            super(t, op.precedence);
            this.op = op;
            this.lhs = lhs;
            this.rhs = rhs;
        }
    }

    protected static void Print(T t, int i, java.io.PrintStream ps) {
        if (t.lhs.precedence >= t.precedence) {
            ps.print("(");
            Expr.Print(t.lhs, i+2, ps);
            ps.print(")");
        } else Expr.Print(t.lhs, i+2, ps);
        ps.print(" " + t.token.getText() + " ");
        if (t.rhs.precedence >= t.precedence) {
            ps.print("(");
            Expr.Print(t.rhs, i+2, ps);
            ps.print(")");
        } else Expr.Print(t.rhs, i+2, ps);
    }
}
