/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.builtinTypes.Int;
import mojo.misc.TInt;
import org.antlr.v4.runtime.Token;

/**
 * Expr = Number.
 */
public abstract class IntExpr extends Expr {
    protected static final class T extends Expr.T {
        public final TInt.T value;
        private T(Token t, TInt.T value) {
            super(t, 0);
            this.value = value;
            this.type = Int.T;
            this.checked = true;
        }
    }

    public static T New(Token t, TInt.T value) {
        return new T(t, value);
    }
    public static T New(Token t, int value) {
        return new T(t, TInt.FromInt(value));
    }
    public static T New(Token t, long value) {
        return new T(t, TInt.FromInt(value));
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        assert i >= 0;
        ps.print(t.value.toString());
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
