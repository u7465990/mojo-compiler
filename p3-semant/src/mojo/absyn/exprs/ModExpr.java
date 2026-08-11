/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.builtinTypes.Int;
import org.antlr.v4.runtime.Token;

public abstract class ModExpr extends InfixExpr {
    protected static final class T extends InfixExpr.T {
        private T(Token t, Expr.T lhs, Expr.T rhs) {
            super(t, Expr.Op.MOD, lhs, rhs);
            this.type = Int.T;
        }
    }

    public static T New(Token t, Expr.T a, Expr.T b) {
        return new T(t, a, b);
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
