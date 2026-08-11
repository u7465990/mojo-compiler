/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.builtinTypes.Text;
import org.antlr.v4.runtime.Token;

/**
 * Expr = TextLiteral.
 */
public abstract class TextExpr extends Expr {
    protected static final class T extends Expr.T {
        public final String value;
        private T(Token t, String value) {
            super(t, 0);
            this.value = value;
            this.type = Text.T;
            this.checked = true;
        }
    }

    public static T New(Token t, String value) {
        return new T(t, value);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        assert i >= 0;
        ps.print(t.token.getText() + " (* ");
        for (byte b : t.value.getBytes()) {
            ps.print(String.format("%02X", b));
        }
        ps.print(" *)");
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
