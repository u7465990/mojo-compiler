/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.types.Type;
import mojo.absyn.values.Value;

public abstract class MethodExpr extends Expr {
    protected static final class T extends Expr.T {
        public Type.T object;
        public final String name;
        public final Value.T method;
        private T(Type.T object, String name, Value.T method) {
            super(null, 0);
            this.object = object;
            this.name = name;
            this.method = method;
        }
    }

    public static Expr.T New(Type.T object, String name, Value.T method) {
        return new T(object, name, method);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        Type.Print(ps, t.object, i);
        ps.print("." + t.name);
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
