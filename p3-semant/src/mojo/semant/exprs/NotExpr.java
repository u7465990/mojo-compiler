/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import mojo.semant.builtinTypes.Bool;
import mojo.semant.types.Type;
import mojo.misc.Error;
import mojo.semant.builtinTypes.ErrType;

public abstract class NotExpr extends mojo.absyn.exprs.NotExpr {
    static {
        Expr.Methods(T.class,
                     Expr::NoType,
                     t -> Check((T)t),
                     Expr::NotAddressable,
                     t -> Fold((T)t),
                     (ts,x) -> EqCheck((T)ts[0],ts[1],x),
                     Expr::NoMin,
                     Expr::NoMax,
                     Expr::IsNever,
                     Expr::IsNever,
                     Expr::NoFPLiteral,
                     Expr::NotPrintable);
    }

    private static boolean EqCheck(T a, Expr.T e, Type.Assumption x) {
        return e instanceof T b && Expr.IsEqual(a.expr, b.expr, x);
    }

    private static void Check(T p) {
        // TODO: check expression and set type
        // Type-check the operand
        Expr.TypeCheck(p.expr);
        Type.T t = Expr.TypeOf(p.expr);

        // Propagate error if operand is already erroneous
        if (t == ErrType.T) {
            p.type = ErrType.T;
            return;
        }

        // Operand must be boolean
        if (Type.IsEqual(t, Bool.T, null)) {
            p.type = Bool.T;
        } else {
            Error.Msg(p.token, "illegal operand(s) for !");
            p.type = ErrType.T;
        }

    }

    private static Expr.T Fold(T p) {
        var e = Expr.ConstValue(p.expr);
        if (e == null) return null;
        return EnumExpr.Not(e);
    }
}
