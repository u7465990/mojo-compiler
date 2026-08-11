/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.stmts;

import java.util.LinkedList;
import java.util.List;
import mojo.absyn.values.Value;
import mojo.misc.Scope;
import org.antlr.v4.runtime.Token;

public abstract class BlockStmt extends Stmt {
    public static final class T extends Stmt.T {
        public final List<Value.T> decls;
        public final List<Stmt.T> body;
        private T(Token t, List<Value.T> decls, List<Stmt.T> body) {
            super(t);
            if (decls == null)
                decls = new LinkedList<>();
            this.decls = decls;
            if (body == null)
                body = new LinkedList<>();
            this.body = body;
        }
        public Scope.T scope;
    }

    public static T New(Token t, List<Value.T> decls, List<Stmt.T> body) {
        return new T(t, decls, body);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.println(" ".repeat(i) + "{");
        for (var v: t.decls) Value.Print(v, i+2, ps);
        for (var s: t.body) Stmt.Print(s, i+2, ps);
        ps.println(" ".repeat(i) + "}");
    }

    static {
        Stmt.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
