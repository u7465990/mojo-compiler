/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import mojo.misc.Target;
import static mojo.translate.Tree.BEQ;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.types.ArrayType;
import mojo.translate.values.Procedure;

public abstract class DerefExpr extends mojo.semant.exprs.DerefExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NoBranch,
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        Tree.Exp exp = Expr.Compile(p.expr);
        Label badPtr = Procedure.badPtr();
        if (badPtr != null) {
            Temp t = new Temp();
            Label okPtr = new Label();
            exp = ESEQ(SEQ(MOVE(TEMP(t), exp),
                           BEQ(TEMP(t), CONST(0), badPtr, okPtr),
                           LABEL(okPtr)),
                       TEMP(t));
        }
        if (ArrayType.IsOpen(p.type))
            return MEM(exp, CONST(0), (ArrayType.OpenDepth(p.type) + 1) * Target.Word.bytes());
        return MEM(exp, CONST(0), p.type);
    }
}
