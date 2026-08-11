/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.stmts;

import org.antlr.v4.runtime.Token;

public abstract class BreakStmt extends Stmt {
    protected static final class T extends Stmt.T {
        private T(Token t) { super(t); }
    }

    public static T New(Token t) {
        return new T(t);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.println(" ".repeat(i) + t.token.getText() + ";");
    }

    static {
        Stmt.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
