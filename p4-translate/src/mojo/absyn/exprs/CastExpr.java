/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import mojo.absyn.types.Type;
import org.antlr.v4.runtime.Token;

public abstract class CastExpr extends Expr {
    protected static final class T extends Expr.T {
        public Expr.T expr;
        public final Type.T tipe;
        private T(Token t, Expr.T expr, Type.T type) {
            super(t, 0);
            this.expr = expr;
            this.tipe = type;
        }
        public Kind kind;
    }

    public static T New(Token t, Expr.T expr, Type.T type) {
        return new T(t, expr, type);
    }
    
    public enum Kind {
        NOP,            // code generator cannot tell the difference
        DA,             // designator -> open array
        SA,             // structure -> open array
        VA,             // value -> open array
        DS,             // designator -> structure
        SS,             // structure -> structure
        VS,             // value -> structure
        DV,             // designator -> value
        SV,             // structure -> value
        VV;             // value -> value
    }

    static {
        Expr.Methods(T.class, Expr::NotPrintable);
    }
}
