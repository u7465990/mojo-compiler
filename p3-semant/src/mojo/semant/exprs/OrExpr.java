/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import mojo.semant.builtinTypes.Bool;
import mojo.semant.types.Type;
import mojo.misc.Error;
import mojo.semant.builtinTypes.ErrType;

public abstract class OrExpr extends mojo.absyn.exprs.OrExpr {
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
        return e instanceof T b
            && Expr.IsEqual(a.lhs, b.lhs, x)
            && Expr.IsEqual(a.rhs, b.rhs, x);
    }

    private static void Check(T p) {
        // TODO: check expression and set type
        // Type-check both operands
        Expr.TypeCheck(p.lhs);
        Expr.TypeCheck(p.rhs);

        Type.T tl = Expr.TypeOf(p.lhs);
        Type.T tr = Expr.TypeOf(p.rhs);

        // Propagate error if either operand is already erroneous
        if (tl == ErrType.T || tr == ErrType.T) {
            p.type = ErrType.T;
            return;
        }

        // Both operands must be boolean
        if (!Type.IsEqual(tl, Bool.T, null)) {
            Error.Msg(p.lhs.token, "illegal operand(s) for ||");
        }
        if (!Type.IsEqual(tr, Bool.T, null)) {
            Error.Msg(p.rhs.token, "illegal operand(s) for ||");
        }

        p.type = Bool.T;
    }

    private static Expr.T Fold(T p) {
        // TODO
        // Constant folding: if both operands are constant booleans, compute the result
        var e1 = Expr.ConstValue(p.lhs);
        var e2 = Expr.ConstValue(p.rhs);
        if (e1 == null || e2 == null) return null;
        return EnumExpr.Or(e1, e2);
    }
}
