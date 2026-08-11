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
import static mojo.translate.Tree.SUB;

public abstract class NotExpr extends mojo.semant.exprs.NotExpr {
    static {
        Expr.Methods(T.class,
                     (t) -> Compile((T)t),
                     (t,p) -> CompileBranch((T)t,p.tt(),p.ff()),
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        // TODO
        Tree.Exp exp = Expr.Compile(p.expr);
        return SUB(CONST(1), exp);
    }

    private static Tree.Stm CompileBranch(T p, Label tt, Label ff) {
        // TODO
        return Expr.CompileBranch(p.expr, ff, tt);
    }
}
