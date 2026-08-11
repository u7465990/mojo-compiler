/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import Translate.Tree.Stm;
import mojo.misc.Target;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.AND;
import static mojo.translate.Tree.BGE;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.Force;
import static mojo.translate.Tree.JUMP;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.NOR;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.SUB;
import static mojo.translate.Tree.TEMP;
import mojo.translate.types.Type;
import mojo.translate.values.Procedure;

public abstract class SubtractExpr extends mojo.semant.exprs.SubtractExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NotBoolean,
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        var tlhs = Expr.TypeOf(p.lhs);
        var t = Type.Base(tlhs);
        var lhs = Expr.Compile(p.lhs);
        var rhs = Expr.Compile(p.rhs);

        // ordinal
        return SUB(lhs, rhs);
    }
}
