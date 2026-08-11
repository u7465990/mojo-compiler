/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import mojo.semant.builtinTypes.ErrType;
import mojo.semant.builtinTypes.Int;
import mojo.semant.types.Type;
import mojo.misc.Error;

public abstract class MultiplyExpr extends mojo.absyn.exprs.MultiplyExpr {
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
        return Expr.TypeOf(p.lhs);
    }

    private static void Check(T p) {
        // TODO: check expression and set type
        // Recursively type-check left and right subexpressions
        Expr.TypeCheck(p.lhs);
        Expr.TypeCheck(p.rhs);

        Type.T tl = Expr.TypeOf(p.lhs);
        Type.T tr = Expr.TypeOf(p.rhs);

        // If either operand is already an error type, propagate
        if (tl == ErrType.T || tr == ErrType.T) {
            p.type = ErrType.T;
            return;
        }

        // Check that both operands are integers (ordinal with base type int)
        boolean leftIsInt = Type.IsOrdinal(tl) && Type.IsEqual(Type.Base(tl), Int.T, null);
        boolean rightIsInt = Type.IsOrdinal(tr) && Type.IsEqual(Type.Base(tr), Int.T, null);

        // Check that the base types are the same
        boolean sameBase = Type.IsEqual(Type.Base(tl), Type.Base(tr), null);

        if (leftIsInt && rightIsInt && sameBase) {
            p.type = Type.Strip(Type.Base(tl));
        } else {
            Error.Msg(p.token, "illegal operand(s) for *");
            p.type = ErrType.T;
        }
    }

    private static Expr.T Fold(T p) {
        // TODO
        var e1 = Expr.ConstValue(p.lhs);
        var e2 = Expr.ConstValue(p.rhs);
        if (e1 == null || e2 == null) return null;
        return IntExpr.Multiply(e1, e2);

    }
}
