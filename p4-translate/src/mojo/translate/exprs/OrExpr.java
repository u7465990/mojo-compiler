/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;

public abstract class OrExpr extends mojo.semant.exprs.OrExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     (t,p) -> CompileBranch((T)t,p.tt(),p.ff()),
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        // use the branching code to compute a value
        Label tt = new Label();
        Label ff = new Label();
        Temp temp = new Temp();
        return ESEQ(SEQ(MOVE(TEMP(temp), CONST(0)),
                        CompileBranch(p, tt, ff),
                        LABEL(tt), MOVE(TEMP(temp), CONST(1)),
                        LABEL(ff)),
                    TEMP(temp));
    }

    private static Tree.Stm CompileBranch(T p, Label tt, Label ff) {
        // TODO
        Label testRight = new Label();
        Tree.Stm leftBranch = Expr.CompileBranch(p.lhs, tt, testRight);
        Tree.Stm rightBranch = Expr.CompileBranch(p.rhs, tt, ff);
        return SEQ(leftBranch, LABEL(testRight), rightBranch);

    }
}
