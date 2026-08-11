/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.builtinOps;

import Translate.Temp.Label;
import mojo.misc.Error;
import mojo.misc.TInt;
import mojo.misc.Target;
import mojo.translate.Tree;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.JUMP;
import static mojo.translate.Tree.MEM;
import mojo.translate.exprs.CallExpr;
import mojo.translate.exprs.Expr;
import mojo.translate.exprs.TypeExpr;
import mojo.translate.types.ArrayType;
import mojo.translate.types.Type;
import mojo.translate.values.Procedure;

public abstract class Number extends mojo.semant.builtinOps.Number {
    private static Tree.Exp Compile(CallExpr.T ce) {
        var e = ce.args[0];
        var t = TypeExpr.Split(e);
        if (t == null) t = Expr.TypeOf(e);
        Type.Compile(t);
        var a = ArrayType.Split(t);
        if (a != null) {
            var index = a.index();
            if (index == null) {
                // open array
                Tree.Exp.MEM mem = (Tree.Exp.MEM)Expr.Compile(e);
                return MEM(mem.exp(),
                           ADD(mem.offset(),
                               CONST(Target.Word.bytes())));
            }
            t = Type.Strip(index);
        }
        assert Type.IsOrdinal(t);
        var min = Type.Min(t); var max = Type.Max(t);
        if (TInt.LT(max, min)) return CONST(0);
        var n = TInt.Add(TInt.Subtract(max, min), TInt.One);
        if (TInt.LE(n, Target.Int.max())) return CONST(n);
        Error.Warn(ce.token, "result of Number too large");
        Label badSub = Procedure.badSub();
        return ESEQ(JUMP(badSub), CONST(0));
    }

    static {
        CallExpr.Methods(T, Number::Compile, CallExpr::NotBoolean);
    }
}
