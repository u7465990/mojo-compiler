/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import mojo.misc.Target;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.AND;
import static mojo.translate.Tree.BEQ;
import static mojo.translate.Tree.BGE;
import static mojo.translate.Tree.BGT;
import static mojo.translate.Tree.BLE;
import static mojo.translate.Tree.BLT;
import static mojo.translate.Tree.BNE;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.Force;
import static mojo.translate.Tree.JUMP;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.types.Type;

public abstract class CompareExpr extends mojo.semant.exprs.CompareExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     (t,p) -> CompileBranch((T)t,p.tt(),p.ff()),
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        // TODO
        Label tt = new Label();
        Label ff = new Label();
        Temp temp = new Temp();
        
        Tree.Stm stm = MOVE(TEMP(temp), CONST(0));
        stm = SEQ(stm, CompileBranch(p, tt, ff));
        stm = SEQ(stm, LABEL(tt));
        stm = SEQ(stm, MOVE(TEMP(temp), CONST(1)));
        stm = SEQ(stm, LABEL(ff));
        return ESEQ(stm, TEMP(temp));
    }

    private static Tree.Stm CompileBranch(T p, Label tt, Label ff) {
        var ta = Type.Base(Expr.TypeOf(p.lhs));
        var lhs = Expr.Compile(p.lhs);
        var rhs = Expr.Compile(p.rhs);
        return switch (p.op) {
        case GT -> BGT(lhs, rhs, tt, ff);
        case GE -> BGE(lhs, rhs, tt, ff);
        case LT -> BLT(lhs, rhs, tt, ff);
        case LE -> BLE(lhs, rhs, tt, ff);
        default -> { assert false; yield null; }
        };
    }
}
