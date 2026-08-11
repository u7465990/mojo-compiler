/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.builtinTypes.*;
import org.antlr.v4.runtime.Token;

public abstract class NotExpr extends PrefixExpr {
    protected static final class T extends PrefixExpr.T {
        private T(Token t, Expr.T expr) {
            super(t, Expr.Op.NOT, expr);
            type = Bool.T;
        }
    }

    public static T New(Token t, Expr.T a) {
        return new T(t, a);
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
