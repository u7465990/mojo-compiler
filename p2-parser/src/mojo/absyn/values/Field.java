/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.values;

import mojo.absyn.exprs.Expr;
import mojo.absyn.types.Type;
import org.antlr.v4.runtime.Token;

public abstract class Field extends Value {
    protected static final class T extends Value.T {
        public final Type.T parent;
        public final Type.T tipe;
        public final Expr.T expr;
        private T(Token id, Type.T parent, Type.T type) {
            super(id, id.getText());
            this.parent = parent;
            this.tipe = type;
            this.expr = null;
        }
        public Type.Stripped.T type;
        public int offset = 0;
    }

    public static T New(Token id, Type.T parent, Type.T type) {
        var t = new T(id, parent, type);
        return t;
    } 

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i) + t.token.getText() + ": ");
        Type.Print(ps, t.tipe, i+2);
        ps.println(";");
    }

    static {
        Value.Methods(T.class, (t,i,ps) -> Print((T)t, i, ps));
    }
}
