/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.types;

import mojo.absyn.values.Value;
import org.antlr.v4.runtime.Token;

public abstract class NamedType extends Type {
    protected static final class T extends Type.T {
        public final String name;
        private T(Token id) {
            super(id);
            name = id.getText();
        }
        public Type.T type;
        public Value.T value;
    }

    public static T New(Token id) {
        return new T(id);
    }

    static {
        Type.NewMethods(T.class, (t,ps,i) -> Print((T)t, ps, i));
    }

    private static void Print(T p, java.io.PrintStream ps, int i) {
        assert i >= 0;
        ps.print(p.token.getText());
    }
}
