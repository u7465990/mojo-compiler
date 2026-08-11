/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.values;

import mojo.absyn.Node;
import mojo.absyn.exprs.Expr;
import mojo.absyn.types.Type;
import mojo.misc.Scope;
import org.antlr.v4.runtime.Token;

public abstract class Const extends Value {
    protected static final class T extends Value.T {
        public final Type.T tipe;
        public Expr.T value;
        private T(Token id, Type.T type, Expr.T value) {
            super(id, id.getText());
            this.tipe = type;
            this.value = value;
            this.readonly = true;
        }
        public Type.Stripped.T type;
    }

    public static T New(Token id, Type.T type, Expr.T value) {
        var t = new T(id, type, value);
        return t;
    }
    public static void Declare(String name, Type.T type, Expr.T valExpr) {
        var t = new T(Node.ID(name), type, valExpr);
        Scope.Insert(t);
    }

    public static boolean Is(Value.T v) {
        return v instanceof T;
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i) + "const " + t.token.getText());
        if (t.tipe != null) {
            ps.print(": ");
            Type.Print(ps, t.tipe, i+2);
        }
        if (t.value != null) {
            ps.print(" = ");
            Expr.Print(t.value, i+2, ps);
        }
        ps.println(";");
    }

    static {
        Value.Methods(T.class, (t,i,ps) -> Print((T)t, i, ps));
    }
}
