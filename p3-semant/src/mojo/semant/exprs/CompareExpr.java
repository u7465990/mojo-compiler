/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import mojo.misc.Error;
import mojo.semant.builtinTypes.Addr;
import mojo.semant.builtinTypes.Bool;
import mojo.semant.builtinTypes.Int;
import mojo.semant.types.EnumType;
import mojo.semant.types.Type;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.exprs.IntExpr;
import mojo.semant.exprs.EnumExpr;
import mojo.semant.exprs.AddressExpr;


public abstract class CompareExpr extends mojo.absyn.exprs.CompareExpr {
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
            && a.op == b.op
            && Expr.IsEqual(a.lhs, b.lhs, x)
            && Expr.IsEqual(a.rhs, b.rhs, x);
    }

    private static void Check(T p) {
        // TODO: check expression and set type
        // 1. Type-check the left and right subexpressions
        Expr.TypeCheck(p.lhs);
        Expr.TypeCheck(p.rhs);

        Type.T tl = Expr.TypeOf(p.lhs);
        Type.T tr = Expr.TypeOf(p.rhs);

        // If either operand is already an error type, set to error type and return
        if (tl == ErrType.T || tr == ErrType.T) {
            p.type = ErrType.T;
            return;
        }

        boolean valid = false;

        // Case 1: both are ordinal types with the same base type
        if (Type.IsOrdinal(tl) && Type.IsOrdinal(tr) &&
            Type.IsEqual(Type.Base(tl), Type.Base(tr), null)) {
            valid = true;
        }
        // Case 2: both are address types
        else if (Type.IsSubtype(tl, Addr.T) && Type.IsSubtype(tr, Addr.T)) {
            valid = true;
        }

        if (valid) {
            p.type = Bool.T;
        } else {
            Error.Msg(p.token, "illegal operand(s) for <");
            p.type = ErrType.T;
        }

    }

    private static Expr.T Fold(T p) {
        // TODO
        // Constant folding: if both operands are constants, try to evaluate the comparison result
        var e1 = Expr.ConstValue(p.lhs);
        var e2 = Expr.ConstValue(p.rhs);
        if (e1 == null || e2 == null) return null;

        Integer cmp = null;
        // Try integer comparison
        if ((cmp = IntExpr.Compare(e1, e2)) != null) {
            return boolResult(p.op, cmp);
        }
        // Try enumeration comparison
        if ((cmp = EnumExpr.Compare(e1, e2)) != null) {
            return boolResult(p.op, cmp);
        }
        // Try address comparison
        if ((cmp = AddressExpr.Compare(e1, e2)) != null) {
            return boolResult(p.op, cmp);
        }
        return null;
    }


    private static Expr.T boolResult(Expr.Op op, int cmp) {
        boolean result = switch (op) {
            case LT -> cmp < 0;
            case LE -> cmp <= 0;
            case GT -> cmp > 0;
            case GE -> cmp >= 0;
            default -> false;
        };
        return result ? Bool.True : Bool.False;
    }
}