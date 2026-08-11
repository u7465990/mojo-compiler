/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.stmts;

import Translate.Temp.Label;
import Translate.Tree;
import static mojo.translate.Tree.JUMP;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.SEQ;
import mojo.translate.exprs.Expr;

public abstract class LoopStmt extends mojo.semant.stmts.LoopStmt {
    static {
        Stmt.Methods(T.class, (t,c) -> Compile((T)t, c));
    }

    private static Tree.Stm Compile(T p, Stmt.CompileContext c) {
        // TODO

        
        Label condLabel = new Label();   
        Label bodyLabel = new Label();   
        Label doneLabel = new Label();
        
        Tree.Stm condJump = Expr.CompileBranch(p.whileExpr, bodyLabel, doneLabel);
        Tree.Stm bodyStm = Stmt.Compile(p.stmt, c.withExit(doneLabel));
        if (p.untilExpr == null) {
            return SEQ(
                LABEL(condLabel),
                condJump,
                LABEL(bodyLabel),
                bodyStm,
                JUMP(condLabel),
                LABEL(doneLabel)
            );
        } else {
            Tree.Stm untilJump = Expr.CompileBranch(p.untilExpr, doneLabel, condLabel);
            return SEQ(
                LABEL(condLabel),
                condJump,
                LABEL(bodyLabel),
                bodyStm,
                untilJump,
                LABEL(doneLabel)
            );
        }
    }
}