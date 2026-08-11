/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.values;

import mojo.absyn.Node;
import mojo.absyn.types.Type;
import org.antlr.v4.runtime.Token;

public abstract class Formal extends Value {
    public enum Mode { VALUE, VAR, READONLY }
    protected static final class T extends Value.T {
        public final Mode mode;
        public final Type.T tipe;
        private T(Token id, Mode mode, Type.T type) {
            super(id, id.getText());
            this.mode = mode;
            this.tipe = type;
            this.readonly = mode == Mode.READONLY;
        }
        public Type.Stripped.T type;
        public Type.Stripped.T refType;
    }

    public static Value.T New(Token id, Mode mode, Type.T type) {
        return new T(id, mode, type);
    }

    public static Value.T New(String name, Mode mode, Type.T type) {
        return new T(Node.ID(name), mode, type);
    }

    public static T NewBuiltin(String name, Type.T type) {
        return new T(Node.ID(name), Mode.VALUE, type);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i));
        switch (t.mode) {
        case VALUE -> ps.print("val ");
        case VAR -> ps.print("var ");
        case READONLY -> ps.print("readonly ");
        }
        ps.print(t.token.getText());
        ps.print(": ");
        Type.Print(ps, t.tipe, i+2);
        ps.println(";");
    }

    static {
        Methods(T.class, (t,i,ps) -> Print((T)t, i, ps));
    }
}
