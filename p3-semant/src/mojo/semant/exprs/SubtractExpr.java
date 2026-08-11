/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import mojo.misc.Error;
import mojo.misc.TInt;
import mojo.semant.builtinTypes.Addr;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.builtinTypes.Int;
import mojo.semant.types.Type;

public abstract class SubtractExpr extends mojo.absyn.exprs.SubtractExpr {
    static {
        Expr.Methods(T.class,
                     t -> TypeOf((T)t),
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

    private static Type.Stripped.T TypeOf(T t) {
        var ta = Type.Base(Expr.TypeOf(t.lhs));
        var tb = Type.Base(Expr.TypeOf(t.rhs));
        if (Type.IsSubtype(ta, Addr.T) && Type.IsSubtype(tb, Addr.T))
            return Int.T;
        return ta;
    }

    private static void Check(T p) {
        // TODO: check expression and set type
        // Recursively type-check left and right subexpressions
        Expr.TypeCheck(p.lhs);
        Expr.TypeCheck(p.rhs);

        Type.T tl = Expr.TypeOf(p.lhs);
        Type.T tr = Expr.TypeOf(p.rhs);

        // Propagate error if either operand is already erroneous
        if (tl == ErrType.T || tr == ErrType.T) {
            p.type = ErrType.T;
            return;
        }

        // Case 1: both operands are integers (ordinal with base type int) and same base type
        boolean leftIsInt = Type.IsOrdinal(tl) && Type.IsEqual(Type.Base(tl), Int.T, null);
        boolean rightIsInt = Type.IsOrdinal(tr) && Type.IsEqual(Type.Base(tr), Int.T, null);
        boolean sameBase = Type.IsEqual(Type.Base(tl), Type.Base(tr), null);

        if (leftIsInt && rightIsInt && sameBase) {
            p.type = Type.Strip(Type.Base(tl));
            return;
        }

        // Case 2: both operands are addresses (Addr or subtypes) -> result is int
        if (Type.IsSubtype(tl, Addr.T) && Type.IsSubtype(tr, Addr.T)) {
            p.type = Int.T;
            return;
        }

        // Illegal operands
        Error.Msg(p.token, "illegal operand(s) for -");
        p.type = ErrType.T;

    }

    private static Expr.T Fold(T p) {
        // TODO
        // Constant folding for integer subtraction
        var e1 = Expr.ConstValue(p.lhs);
        var e2 = Expr.ConstValue(p.rhs);
        if (e1 == null || e2 == null) return null;
        // Check if both are integers
        if (Type.IsEqual(Expr.TypeOf(e1), Int.T, null) && Type.IsEqual(Expr.TypeOf(e2), Int.T, null)) {
            return IntExpr.Subtract(e1, e2);
        }
        // Address subtraction not folded in constant expressions
        return null;
    }

    private static TInt.T Min(T p) {
        var min = Type.Min(p.type);
        var amin = Expr.Min(p.lhs);
        var bmax = Expr.Max(p.rhs);
        min = TInt.Max(min, TInt.Subtract(amin, bmax));
        return min;
    }

    private static TInt.T Max(T p) {
        var max = Type.Max(p.type);
        var amax = Expr.Max(p.lhs);
        var bmin = Expr.Min(p.rhs);
        max = TInt.Min(max, TInt.Subtract(amax, bmin));
        return max;
    }
}
