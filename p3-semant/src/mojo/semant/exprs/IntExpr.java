/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import mojo.misc.Error;
import mojo.misc.TInt;
import mojo.misc.TWord;
import mojo.misc.Target;
import org.antlr.v4.runtime.Token;
import mojo.semant.types.Type;

public abstract class IntExpr extends mojo.absyn.exprs.IntExpr {
    static {
        Expr.Methods(T.class,
                     Expr::NoType,
                     Expr::NoCheck,
                     Expr::NotAddressable,
                     Expr::Self,
                     (ts,_) -> EqCheck((T)ts[0],ts[1]),
                     t -> ((T)t).value,
                     t -> ((T)t).value,
                     Expr::IsNever,
                     Expr::IsNever,
                     (t, buf) -> GenFPLiteral((T)t, buf),
                     (t, ps) -> Print((T)t, ps));
    }

    public static TInt.T Split(Expr.T e) {
        if (!(e instanceof T p)) return null;
        return p.value;
    }

    private static boolean EqCheck(T a, Expr.T e) {
        return e instanceof T b && TInt.EQ(a.value, b.value);
    }

    private static T InRange(Token token, TInt.T a, Type.T t) {
        if (TInt.LT(a, Type.Min(t)) || TInt.GT(a, Type.Max(t))) return null;
        return New(token, a);
    }

    protected static Expr.T Add(Expr.T e1, Expr.T e2) {
        if (e1.type != e2.type) return null;
        var a = Split(e1);
        if (a == null) return null;
        var b = Split(e2);
        if (b == null) return null;
        var c = TInt.Add(a, b);
        return InRange(e1.token, c, e1.type);
    }

    protected static Expr.T Subtract(Expr.T e1, Expr.T e2) {
        if (e1.type != e2.type) return null;
        var a = Split(e1);
        if (a == null) return null;
        var b = Split(e2);
        if (b == null) return null;
        var c = TInt.Subtract(a, b);
        return InRange(e1.token, c, e1.type);
    }

    protected static Expr.T Multiply(Expr.T e1, Expr.T e2) {
        if (e1.type != e2.type) return null;
        var a = Split(e1);
        if (a == null) return null;
        var b = Split(e2);
        if (b == null) return null;
        var c = TInt.Multiply(a, b);
        return InRange(e1.token, c, e1.type);
    }

    protected static Expr.T Mod(Expr.T e1, Expr.T e2) {
        if (e1.type != e2.type) return null;
        var a = Split(e1);
        if (a == null) return null;
        var b = Split(e2);
        if (b == null) return null;
        if (TInt.EQ(b, TInt.Zero)) {
            Error.Msg(e2.token, "attempt to modulus by 0");
            return null;
        }
        var c = TInt.Mod(a, b);
        return InRange(e1.token, c, e1.type);
    }

    protected static Expr.T Div(Expr.T e1, Expr.T e2) {
        if (e1.type != e2.type) return null;
        var a = IntExpr.Split(e1);
        if (a == null) return null;
        var b = IntExpr.Split(e2);
        if (b == null) return null;
        if (TInt.EQ(b, TInt.Zero)) {
            Error.Msg(e2.token, "attempt to divide by 0");
            return null;
        }
        var c = TInt.Div(a, b);
        return InRange(e1.token, c, e1.type);
    }

    protected static Expr.T Negate(Expr.T e) {
        var a = IntExpr.Split(e);
        if (a == null) return null;
        var b = TInt.Negate(a);
        return InRange(e.token, b, e.type);
    }

    protected static Expr.T Abs(Expr.T e) {
        var a = IntExpr.Split(e);
        if (a == null) return null;
        if (TInt.GE(a, TInt.Zero)) return e;
        var b = TInt.Abs(a);
        return InRange(e.token, b, e.type);
    }

    protected static T BitAnd(Expr.T e1, Expr.T e2) {
        if (e1.type != e2.type) return null;
        var a = IntExpr.Split(e1);
        if (a == null) return null;
        var b = IntExpr.Split(e2);
        if (b == null) return null;
        var c = TInt.Extend(TWord.And(a, b), Target.Int.bytes());
        return New(e1.token, c);
    }

    protected static T BitOr(Expr.T e1, Expr.T e2) {
        if (e1.type != e2.type) return null;
        var a = IntExpr.Split(e1);
        if (a == null) return null;
        var b = IntExpr.Split(e2);
        if (b == null) return null;
        var c = TInt.Extend(TWord.Or(a, b), Target.Int.bytes());
        return New(e1.token, c);
    }

    protected static T BitXor(Expr.T e1, Expr.T e2) {
        if (e1.type != e2.type) return null;
        var a = IntExpr.Split(e1);
        if (a == null) return null;
        var b = IntExpr.Split(e2);
        if (b == null) return null;
        var c = TInt.Extend(TWord.Xor(a, b), Target.Int.bytes());
        return New(e1.token, c);
    }

    protected static T BitNot(Expr.T e) {
        var a = IntExpr.Split(e);
        if (a == null) return null;
        var b = TInt.Extend(TWord.Not(a), Target.Int.bytes());
        return New(e.token, b);
    }

    protected static T SLL(Expr.T e1, Expr.T e2) {
        var a = IntExpr.Split(e1);
        if (a == null) return null;
        var b = IntExpr.ToInt(e2);
        if (b == null) return null;
        if (0 <= b && b < Target.Word.size()) {
            a = TWord.And(a, Target.Word.max());
            var c = TInt.Extend(TWord.LeftShift(a, b), Target.Int.bytes());
            return New(e1.token, c);
        }
        return null;
    }

    protected static T SRA(Expr.T e1, Expr.T e2) {
        var a = IntExpr.Split(e1);
        if (a == null) return null;
        var b = IntExpr.ToInt(e2);
        if (b == null) return null;
        if (0 <= b && b < Target.Word.size()) {
            a = TInt.Extend(TWord.And(a, Target.Word.max()), Target.Int.bytes());
            var c = TWord.RightShift(a, b);
            return New(e1.token, c);
        }
        return null;
    }

    protected static T SRL(Expr.T e1, Expr.T e2) {
        var a = IntExpr.Split(e1);
        if (a == null) return null;
        var b = IntExpr.ToInt(e2);
        if (b == null) return null;
        if (0 <= b && b < Target.Word.size()) {
            a = TWord.And(a, Target.Word.max());
            var c = TInt.Extend(TWord.RightShift(a, b), Target.Int.bytes());
            return New(e1.token, c);
        }
        return null;
    }

    public static Integer Compare(Expr.T e1, Expr.T e2) {
        if (e1.type != e2.type) return null;
        var a = IntExpr.Split(e1);
        if (a == null) return null;
        var b = IntExpr.Split(e2);
        if (b == null) return null;
        return TInt.Compare(a, b);
    }

    public static Integer ToInt(Expr.T e) {
        if (!(e instanceof T p)) return null;
        return TInt.ToInt(p.value);
    }

    @SuppressWarnings("unused")
    private static boolean IsZeroes(T p) {
        return TInt.EQ(p.value, TInt.Zero);
    }

    private static void GenFPLiteral(T p, StringBuilder buf) {
        buf.append("INT<");
        buf.append(p.value);
        buf.append('>');
    }

    private static void Print(T p, java.io.PrintStream ps) {
        ps.print(p.value);
    }
}
