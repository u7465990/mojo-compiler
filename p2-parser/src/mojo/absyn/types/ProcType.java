/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.types;

import java.util.LinkedList;
import java.util.List;
import mojo.absyn.values.Formal;
import mojo.absyn.values.Value;
import mojo.misc.Scope;
import org.antlr.v4.runtime.Token;

public abstract class ProcType extends Type {
    protected static class T extends Base.T {
        public final List<Value.T> formals;
        public Type.T result;
        private T(Token t, List<Value.T> formals, Type.T result) {
            super(t);
            this.formals = formals;
            this.result = result;
        }
        public Scope.T scope;
    }

    public static T New(Token token, List<Value.T> formals, Type.T result) {
        if (formals == null) formals = new LinkedList<>();
        return new T(token, formals, result);
    }

    public static T New(Type.T result) {
         return new T(null, null, result);
    }

    static {
        Type.NewMethods(T.class, (t,ps,i) -> Print((T)t, ps, i));
    }

    private static void Print(T p, java.io.PrintStream ps, int i) {
        ps.print("proc ");
        PrintSig(p, ps, i);
    }

    public static void PrintSig(Type.T t, java.io.PrintStream ps, int i) {
        if (!(t instanceof T p)) return;
        if (p.formals == null)
            ps.print("(...)");
        else if (p.formals.isEmpty()) {
            ps.print(p.token.getText()); ps.print(")");
        } else {
            ps.println(p.token.getText());
            for (var f: p.formals) Formal.Print(f, i+2, ps);
            ps.print(" ".repeat(i) + ")");
        }
        if (p.result != null) {
            ps.print(": ");
            Type.Print(ps, p.result, i+2);
        }
    }
}
