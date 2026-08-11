/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.values;

import mojo.absyn.types.Type;
import mojo.misc.TInt;
import org.antlr.v4.runtime.Token;

public abstract class EnumElt extends Value {
    protected static final class T extends Value.T {
        public final TInt.T value;
        public final Type.Stripped.T parent;
        private T(Token id, TInt.T value, Type.Stripped.T parent) {
            super(id, id.getText());
            this.value = value;
            this.parent = parent;
            this.readonly = true;
        }
    }
    public static T New(Token id, int value, Type.Stripped.T parent) {
        return new T(id, TInt.FromInt(value), parent);
    }

    public static boolean Is(Value.T v) {
        return v instanceof T;
    }

    private static void Print(T p, int i, java.io.PrintStream ps) {
        assert i >= 0;
        ps.println(p.name);
    }

    static {
        Value.Methods(T.class, (t,i,ps) ->  Print((T)t,i,ps));
    }
}
