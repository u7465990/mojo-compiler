/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import java.util.List;
import mojo.absyn.types.Type;
import org.antlr.v4.runtime.Token;

/**
 * Expr = Expr "(" [ Actual { "," Actual } ] ")".
 */
public abstract class CallExpr extends Expr {
    public static final class T extends Expr.T {
        public final Expr.T proc;
        public final Expr.T[] args;
        private T(Token t, Expr.T proc, List<Expr.T> args) {
            super(t, Op.PAREN.precedence);
            this.proc = proc;
            this.args = args.toArray(Expr.T[]::new);
        }
        public Type.T procType;
    }

    public static T New(Token t, Expr.T proc, List<Expr.T> args) {
        return new T(t, proc, args);
    }

    private static void Print(T p, int i, java.io.PrintStream ps) {
        boolean first = true;
        if (p.proc.precedence >= p.precedence) {
            ps.print("(");
            Expr.Print(p.proc, i+2, ps);
            ps.print(")");
        } else Expr.Print(p.proc, i+2, ps);
        ps.print(p.token.getText());
        for (var e: p.args) {
            if (first) first = false; else ps.print(", ");
            Expr.Print(e, i+2, ps);
        }
        ps.print(")");
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
