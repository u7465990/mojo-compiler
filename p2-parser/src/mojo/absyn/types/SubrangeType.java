/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.types;

import mojo.absyn.exprs.Expr;
import mojo.misc.TInt;
import org.antlr.v4.runtime.Token;

public abstract class SubrangeType extends Type {
    protected static final class T extends Stripped.T {
        public Expr.T minExp, maxExp;
        private T(Token t, Expr.T min, Expr.T max) {
            super(t);
            this.minExp = min;
            this.maxExp = max;
        }
        public TInt.T min, max;
        public Stripped.T base; // null => unsealed
    }

    public static T New(Token token, Expr.T min, Expr.T max) {
        return new T(token, min, max);
    }

    static {
        Type.NewMethods(T.class, (t,ps,i) -> Print((T)t, ps, i));
    }

    public static void Print(T p, java.io.PrintStream ps, int i) {
        Expr.Print(p.minExp, i+2, ps);
        ps.print(p.token.getText());
        Expr.Print(p.maxExp, i+2, ps);
    }
}
