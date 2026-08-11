/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.stmts;

import mojo.absyn.exprs.Expr;
import mojo.absyn.exprs.IntExpr;
import mojo.absyn.values.Variable;
import mojo.misc.Scope;
import mojo.misc.TInt;
import org.antlr.v4.runtime.Token;

public abstract class ForStmt extends Stmt {
    protected static final class T extends Stmt.T {
        public final Token id;
        public Expr.T from, to, by;
        public final Stmt.T stmt;
        public final Variable.T variable;
        private T(Token t, Token id, Expr.T from, Expr.T to, Expr.T by, Stmt.T stmt) {
            super(t);
            this.id = id;
            this.from = from;
            this.to = to;
            if (by == null) by = IntExpr.New(t, TInt.One);
            this.by = by;
            this.stmt = stmt;
            this.variable = Variable.New(id, id.getText());
        }
        public Scope.T scope;
    }

    public static T New(Token t, Token id, Expr.T from, Expr.T to, Expr.T by, Stmt.T stmt) {
        return new T(t, id, from, to, by, stmt);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i) + t.token.getText() + " " + t.id.getText() + " = ");
        Expr.Print(t.from, i+2, ps);
        ps.print(" to ");
        Expr.Print(t.to, i+2, ps);
        if (t.by != null) {
            ps.print(" by ");
            Expr.Print(t.by, i+2, ps);
        }
        ps.println(" loop");
        Stmt.Print(t.stmt, i+2, ps);
    }

    static {
        Stmt.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}

