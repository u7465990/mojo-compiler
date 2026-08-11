/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import mojo.misc.Error;
import mojo.semant.builtinTypes.Bool;
import mojo.semant.builtinTypes.Text;
import mojo.semant.types.Type;
import mojo.semant.builtinTypes.ErrType;

public abstract class EqualExpr extends mojo.absyn.exprs.EqualExpr {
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
        // Type-check the left and right subexpressions
        Expr.TypeCheck(p.lhs);
        Expr.TypeCheck(p.rhs);

        Type.T tl = Expr.TypeOf(p.lhs);
        Type.T tr = Expr.TypeOf(p.rhs);

        // If either operand is already an error type, propagate it
        if (tl == ErrType.T || tr == ErrType.T) {
            p.type = ErrType.T;
            return;
        }

        // Check for mutual assignability
        if (Type.IsAssignable(tl, tr) && Type.IsAssignable(tr, tl)) {
            p.type = Bool.T;
        } else {
            Error.Msg(p.token, "illegal operand(s) for ==");
            p.type = ErrType.T;
        }
    }


    private static Expr.T Fold(T p) {
        var e1 = Expr.ConstValue(p.lhs);
        var e2 = Expr.ConstValue(p.rhs);
        if (e1 == null || e2 == null) return null;
        Integer sign;
        if ((sign = IntExpr.Compare(e1, e2)) != null ||
            (sign = EnumExpr.Compare(e1, e2)) != null ||
            (sign = AddressExpr.Compare(e1, e2)) != null ||
            (sign = ProcExpr.Compare(e1, e2)) != null) {
            return switch (p.op) {
            case EQ -> sign == 0 ? Bool.True : Bool.False;
            case NE -> sign != 0 ? Bool.True : Bool.False;
            default -> null;
            };
        }
        return null;
    }
}
