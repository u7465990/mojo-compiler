/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.builtinTypes.Bool;
import org.antlr.v4.runtime.Token;

public abstract class CompareExpr extends InfixExpr {
    protected static final class T extends InfixExpr.T {
        private T(Token t, Expr.Op op, Expr.T lhs, Expr.T rhs) {
            super(t, op, lhs, rhs);
            this.type = Bool.T;
        }
    }

    public static T New(Token t, Expr.Op op, Expr.T a, Expr.T b) {
        return new T(t, op, a, b);
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
