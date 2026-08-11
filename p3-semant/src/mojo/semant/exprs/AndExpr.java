/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import mojo.misc.Error;
import mojo.semant.builtinTypes.Bool;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.types.Type;


public abstract class AndExpr extends mojo.absyn.exprs.AndExpr {
    static {
        Expr.Methods(T.class,
                     t -> TypeOf((T)t),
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
        return e instanceof T b
            && Expr.IsEqual(a.lhs, b.lhs, x)
            && Expr.IsEqual(a.rhs, b.rhs, x);
    }

    private static Type.Stripped.T TypeOf(T p) {
        assert p != null;
        return Bool.T;
    }

    private static void Check(T p) {
        // TODO: check expression and set type
        // Check left and right subexpressions
        Expr.TypeCheck(p.lhs);
        Expr.TypeCheck(p.rhs);

        Type.T tl = Expr.TypeOf(p.lhs);
        Type.T tr = Expr.TypeOf(p.rhs);

        // If either operand is already an error type, skip further checks
        if (tl != ErrType.T && !Type.IsEqual(tl, Bool.T, null)) {
            Error.Msg(p.lhs.token, "illegal operand(s) for &&");
        }
        if (tr != ErrType.T && !Type.IsEqual(tr, Bool.T, null)) {
            Error.Msg(p.rhs.token, "illegal operand(s) for &&");
        }

        // Result type is boolean
        p.type = Bool.T;
    }

    private static Expr.T Fold(T p) {
        var e1 = Expr.ConstValue(p.lhs);
        var e2 = Expr.ConstValue(p.rhs);
        if (e1 == null || e2 == null) return null;
        return EnumExpr.And(e1, e2);
    }
}
