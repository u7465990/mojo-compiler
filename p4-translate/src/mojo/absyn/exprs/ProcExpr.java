/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.values.Value;

public abstract class ProcExpr extends Expr {
    protected static final class T extends Expr.T {
        public final Value.T proc;
        private T(Value.T proc) {
            super(null, 0);
            this.proc = proc;
        }
    }

    public static T New(Value.T proc) {
        return new T(proc);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        assert i >= 0;
        ps.print(t.proc.name);
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
