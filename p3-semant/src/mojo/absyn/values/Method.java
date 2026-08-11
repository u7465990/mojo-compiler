/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.values;

import mojo.absyn.exprs.Expr;
import mojo.absyn.types.ProcType;
import mojo.absyn.types.Type;
import org.antlr.v4.runtime.Token;

public abstract class Method extends Value {
    protected static final class T extends Value.T {
        public final Type.T parent;
        public Type.T sig;
        public final Expr.T expr;
        public final boolean override;
        private T(Token id, Type.T parent, Type.T sig, Expr.T expr) {
            super(id, id.getText());
            this.parent = parent;
            this.sig = sig;
            this.expr = expr;
            this.override = sig == null;
            this.readonly = true;
        }
        public int offset = 0;
        public Procedure.T value;
    }

    public static T New(Token id, Type.T parent, Type.T sig, Expr.T expr) {
        return new T(id, parent, sig, expr);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i) + t.token.getText());
        ProcType.PrintSig(t.sig, ps, i);
        if (t.expr != null) {
            ps.print(" = ");
            Expr.Print(t.expr, i+2, ps);
        }
        ps.println(";");
    }

    static {
        Value.Methods(T.class, (t,i,ps) -> Print((T)t, i, ps));
    }
}
