/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.types.Type;
import mojo.absyn.values.Value;
import org.antlr.v4.runtime.Token;

/**
 * Expr = Expr "." Id.
 */
public abstract class QualifyExpr extends Expr {
    protected static final class T extends Expr.T {
        public Expr.T expr; // not final to allow for auto-magic dereference
        public final Token name;
        private T(Token t, Expr.T expr, Token name) {
            super(t, Op.DOT.precedence);
            this.expr = expr;
            this.name = name;
        }
        public Value.T value;
        public Type.T objType;
        public boolean inFold = false;
        public boolean inIsZeroes = false;
        public boolean inGetBounds = false;
        public boolean inTypeOf = false;
    }

    public static T New(Token t, Expr.T a, Token name) {
        return new T(t, a, name);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        if (t.expr.precedence >= t.precedence) {
            ps.print("(");
            Expr.Print(t.expr, i+2, ps);
            ps.print(")");
        } else Expr.Print(t.expr, i+2, ps);
        ps.print(t.token.getText());
        ps.print(t.name.getText());
    }

    static {
        Expr.Methods(T.class, (t,i,ps) -> Print((T)t,i,ps));
    }
}
