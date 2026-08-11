/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.values;

import mojo.absyn.types.Type;
import org.antlr.v4.runtime.Token;

public abstract class Tipe extends Value {
    protected static final class T extends Value.T {
        public Type.T value;
        private T(Token id, Type.T value) {
            super(id, id.getText());
            this.value = value;
            this.readonly = true;
        }
    }

    public static T New(Token id, Type.T type) {
        var t = new T(id, type);
        type.tipe = t;
        return t;
    }

    public static boolean Is(Value.T v) {
        return v instanceof T;
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i) + "type " + t.token.getText() + " = ");
        Type.Print(ps, t.value, i+2);
        ps.println(";");
    }

    static {
        Value.Methods(T.class, (t,i,ps) -> Print((T)t, i, ps));
    }
}
