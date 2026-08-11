/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import mojo.misc.Error;
import mojo.misc.TInt;
import mojo.semant.builtinTypes.Addr;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.builtinTypes.Int;
import mojo.semant.types.Type;

public abstract class AddExpr extends mojo.absyn.exprs.AddExpr {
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
        if (Type.IsSubtype(ta, Addr.T)) return Addr.T;
        return ta;
    }

    private static void Check(T p) {
        // TODO: check expression and set type
        // Recursively type-check the left and right subexpressions
        Expr.TypeCheck(p.lhs);
        Expr.TypeCheck(p.rhs);

        Type.T tl = Expr.TypeOf(p.lhs);
        Type.T tr = Expr.TypeOf(p.rhs);

        // If either operand is already an error type, return directly
        if (tl == ErrType.T || tr == ErrType.T) {
            p.type = ErrType.T;
            return;
        }

        // Case 1: both are ordinal types and have the same base type
        if (Type.IsOrdinal(tl) && Type.IsOrdinal(tr) &&
            Type.IsEqual(Type.Base(tl), Type.Base(tr), null)) {
            p.type = Type.Strip(Type.Base(tl));
            return;
        }

        // Case 2: address + integer (commutative)
        if (Type.IsSubtype(tl, Addr.T) && Type.IsOrdinal(tr)) {
            p.type = Addr.T;
            return;
        }
        if (Type.IsOrdinal(tl) && Type.IsSubtype(tr, Addr.T)) {
            p.type = Addr.T;
            return;
        }

        // Illegal operands
        Expr.BadOperands(p, tl, tr);
        p.type = ErrType.T;

    }

    private static Expr.T Fold(T p) {
        var e1 = Expr.ConstValue(p.lhs);
        var e2 = Expr.ConstValue(p.rhs);
        if (e1 == null || e2 == null) return null;
        Expr.T e3;
        return ((e3 = IntExpr.Add(e1, e2)) != null ||
                (e3 = AddressExpr.Add(e1, e2)) != null) ? e3 : null;
    }

    private static TInt.T Min(T p) {
        var min = Type.Min(p.type);
        var amin = Expr.Min(p.lhs);
        var bmin = Expr.Min(p.rhs);
        return TInt.Max(min, TInt.Add(amin, bmin));
    }

    private static TInt.T Max(T p) {
        var max = Type.Max(p.type);
        var amax = Expr.Max(p.lhs);
        var bmax = Expr.Max(p.rhs);
        return TInt.Min(max, TInt.Add(amax, bmax));
    }
}
