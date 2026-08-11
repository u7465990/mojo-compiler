/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.misc.TInt;

public abstract class CheckExpr extends Expr {
    protected static final class T extends Expr.T {
        public final Expr.T expr;
        public final TInt.T min, max;
        private T(Expr.T expr, TInt.T min, TInt.T max) {
            super(expr.token, 0);
            this.expr = expr;
            this.min = min;
            this.max = max;
        }
    }

    public static T New(Expr.T a, TInt.T min, TInt.T max) {
        return new T(a, min, max);
    }
    public static T NewLower(Expr.T a, TInt.T min) {
        return new T(a, min, null);
    }
    public static T NewUpper(Expr.T a, TInt.T max) {
        return new T(a, null, max);
    }

    private static void Print(T p, int i, java.io.PrintStream ps) {
        ps.print("_rangecheck_");
        Expr.Print(p.expr, i+2, ps);
        ps.print(", " + p.min + ", " + p.max + ")");
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
