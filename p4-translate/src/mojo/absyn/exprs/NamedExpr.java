/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.values.Value;
import org.antlr.v4.runtime.Token;

/**
 * Expr = Id.
 */
public abstract class NamedExpr extends Expr {
    protected static final class T extends Expr.T {
        public final String name;
        private T(Token id) {
            super(id, 0);
            this.name = id.getText();
        }
        public Value.T value;
        public boolean inFold = false;
        public boolean inIsZeroes = false;
        public boolean inGetBounds = false;
        public boolean inTypeOf = false;
    }

    public static T New(Token id) {
        return new T(id);
    }

    public static Token SplitName(Expr.T e) {
        if (!(e instanceof T p)) return null;
        return p.token;
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        assert i >= 0;
        ps.print(t.token.getText());
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
