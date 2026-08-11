/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import mojo.misc.TInt;
import mojo.semant.builtinTypes.Int;
import mojo.semant.types.Type;
import mojo.misc.Error;
import mojo.semant.builtinTypes.ErrType;

public abstract class ModExpr extends mojo.absyn.exprs.ModExpr {
    static {
        Expr.Methods(T.class,
                     Expr::NoType,
                     t -> Check((T)t),
                     Expr::NotAddressable,
                     t -> Fold((T)t),
                     (ts,x) -> EqCheck((T)ts[0],ts[1],x),
                     t -> Min((T)t),
                     t -> Max((T)t),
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
        // Recursively type-check the left and right subexpressions
        Expr.TypeCheck(p.lhs);
        Expr.TypeCheck(p.rhs);

        Type.T tl = Expr.TypeOf(p.lhs);
        Type.T tr = Expr.TypeOf(p.rhs);

        // If either operand is already an error type, propagate it
        if (tl == ErrType.T || tr == ErrType.T) {
            p.type = ErrType.T;
            return;
        }

        // Check whether both operands are integers (ordinal with base type int)
        boolean leftIsInt = Type.IsOrdinal(tl) && Type.IsEqual(Type.Base(tl), Int.T, null);
        boolean rightIsInt = Type.IsOrdinal(tr) && Type.IsEqual(Type.Base(tr), Int.T, null);

        if (!leftIsInt || !rightIsInt) {
            Error.Msg(p.token, "illegal operand(s) for %");
            p.type = ErrType.T;
            return;
        }

        // // Check if the right operand is the constant 0 (static division by zero error)
        // Expr.T constRhs = Expr.ConstValue(p.rhs);
        // if (constRhs != null) {
        //     Integer rhsVal = IntExpr.ToInt(constRhs);
        //     if (rhsVal != null && rhsVal == 0) {
        //         Error.Msg(p.rhs.token, "illegal operand(s) for %");
        //         p.type = ErrType.T;
        //         return;
        //     }
        // }

        // Result type is int
        p.type = Int.T;
    }

    private static Expr.T Fold(T p) {
        var e1 = Expr.ConstValue(p.lhs);
        var e2 = Expr.ConstValue(p.rhs);
        if (e1 == null || e2 == null) return null;
        return IntExpr.Mod(e1, e2);
    }

    private static TInt.T Min(T p) {
        var bmin = Expr.Min(p.rhs);
        var bmax = Expr.Max(p.rhs);
        if (p.type != Int.T) return Expr.NoMin(p);
        if (TInt.LT(bmin, TInt.Zero) || TInt.LT(bmax, TInt.Zero))
            return Expr.NoMin(p);
        return TInt.Zero;
    }

    private static TInt.T Max(T p) {
        var tmin = Type.Min(p.type);
        var tmax = Type.Max(p.type);
        var bmin = Expr.Min(p.rhs);
        var bmax = Expr.Max(p.rhs);
        if (p.type != Int.T) return Expr.NoMax(p);
        if (TInt.LT(bmin, TInt.Zero) || TInt.LT(bmax, TInt.Zero))
            return Expr.NoMax(p);
        var max = TInt.Subtract(bmax, TInt.One);
        if (TInt.LT(max, tmin) || TInt.GT(max, tmax))
            max = tmax;
        return max;
    }
}
