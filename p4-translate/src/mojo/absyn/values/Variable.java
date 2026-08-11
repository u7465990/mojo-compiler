/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.values;

import mojo.absyn.exprs.Expr;
import mojo.absyn.types.Type;
import mojo.misc.TInt;
import org.antlr.v4.runtime.Token;

public abstract class Variable extends Value {
    public static final class T extends Value.T {
        public final Type.T tipe;   // type inferred from init if null
        public Value.T formal;
        public Expr.T init;     // not final to allow compile-time constant
        private T(Token id, Type.T type, Expr.T init) {
            super(id, id.getText());
            this.tipe = type;
            this.init = init;
        }
        private T(Token t, String name) {
            super(t, name);
            this.tipe = null;
            this.init = null;
        }
        public Type.Stripped.T type;

        public boolean indirect = false;
        public boolean needsAddress = false;
        public boolean global = false;
        public boolean initDone = false;
        public boolean initZero = false;
        public boolean initPending = false;
        public boolean initStatic = false;
        public boolean openOK = false;

        public TInt.T min, max;
    }

    public static T New(Token t, Type.T type, Expr.T init) {
        return new T(t, type, init);
    }

    public static T New(Token t, String name) {
        return new T(t, name);
    }

    public static void SetBounds(T t, TInt.T min, TInt.T max) {
        t.min = min;
        t.max = max;
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i) + "var " + t.token.getText());
        if (t.tipe != null) {
            ps.print(": ");
            Type.Print(ps, t.tipe, i+2);
        }
        if (t.init != null) {
            ps.print(" = ");
            Expr.Print(t.init, i+2, ps);
        }
        ps.println(";");
    }

    static {
        Value.Methods(T.class, (t,i,ps) -> Print((T)t, i, ps));
    }
}
