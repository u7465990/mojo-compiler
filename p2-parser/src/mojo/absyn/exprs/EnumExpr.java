/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.types.Type;
import mojo.misc.TInt;
import org.antlr.v4.runtime.Token;

public abstract class EnumExpr extends Expr {
    protected static final class T extends Expr.T {
        public final TInt.T value;
        private T(Token t, Type.Stripped.T type, TInt.T value) {
            super(t, 0);
            this.value = value;
            this.type = type;
            this.checked = true;
        }
    }

    public static T New(Token t, Type.Stripped.T type, TInt.T value) {
        return new T(t, type, value);
    }

    private static void Print(T p, int i, java.io.PrintStream ps) {
        assert i >= 0;
        ps.print(p.token.getText() + " (* 0x" + p.value.toString(16) + " *)");
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
