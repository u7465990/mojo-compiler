/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.builtinOps;

import mojo.misc.Target;
import mojo.translate.Tree;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.SUB;
import mojo.translate.exprs.CallExpr;
import mojo.translate.exprs.Expr;
import mojo.translate.exprs.TypeExpr;
import mojo.translate.types.ArrayType;
import mojo.translate.types.Type;

public abstract class Last extends mojo.semant.builtinOps.Last {
    private static Tree.Exp Compile(CallExpr.T ce) {
        var e = ce.args[0];
        Type.T t = TypeExpr.Split(e);
        if (t == null) t = Expr.TypeOf(e);
        Type.Compile(t);
        var a = ArrayType.Split(t);
        if (a != null) {
            var index = a.index();
            if (index == null) {
                // open array
                Tree.Exp.MEM mem = (Tree.Exp.MEM)Expr.Compile(e);
                return SUB(MEM(mem.exp(),
                               ADD(mem.offset(),
                                   CONST(Target.Word.bytes()))),
                           CONST(1));
            }
            t = index;
        }
        assert Type.IsOrdinal(t);
        return CONST(Type.Max(t));
    }

    static {
        CallExpr.Methods(T, Last::Compile, CallExpr::NoBranch);
    }
}
