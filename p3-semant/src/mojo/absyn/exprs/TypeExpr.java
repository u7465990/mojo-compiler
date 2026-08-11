/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.types.Type;

/**
 * Actual = Type.
 *
 * This allows us to parse a type expression where we expect to
 * find an expression.
 */
public abstract class TypeExpr extends Expr {
    protected static final class T extends Expr.T {
        public Type.T value;
        private T(Type.T value) {
            super(value.token, 0);
            this.value = value;
            this.type = null;
        }
    }

    public static T New(Type.T value) {
        return new T(value);
    }

    public static boolean Is(Expr.T e) {
        return e instanceof T;
    }

    public static Type.T Split(Expr.T e) {
        if (e instanceof T p) return p.value;
        return null;
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        Type.Print(ps, t.value, i);
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
