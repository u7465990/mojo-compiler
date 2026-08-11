/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.stmts;

import mojo.absyn.exprs.Expr;
import org.antlr.v4.runtime.Token;

public abstract class LoopStmt extends Stmt {
    protected static final class T extends Stmt.T {
        public final Stmt.T stmt;
        public final Expr.T whileExpr, untilExpr;
        private T(Token t, Expr.T whileExpr, Stmt.T stmt, Expr.T untilExpr) {
            super(t);
            this.whileExpr = whileExpr;
            this.stmt = stmt;
            this.untilExpr = untilExpr;
        }
    }

    public static T New(Token t, Expr.T whileExpr, Stmt.T stmt, Expr.T untilExpr) {
        return new T(t, whileExpr, stmt, untilExpr);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        if (t.whileExpr != null) {
            ps.print(" ".repeat(i) + "while ");
            Expr.Print(t.whileExpr, i+2, ps);
            ps.println();
        }
        ps.println(" ".repeat(i) + t.token.getText());
        Stmt.Print(t.stmt, i+2, ps);
        if (t.untilExpr != null) {
            ps.print(" ".repeat(i) + "until ");
            Expr.Print(t.untilExpr, i+2, ps);
            ps.println(";");
        }
    }

    static {
        Stmt.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
