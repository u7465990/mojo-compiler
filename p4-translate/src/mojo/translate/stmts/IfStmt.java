/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.stmts;

import Translate.Temp.Label;
import Translate.Tree;
import static mojo.translate.Tree.JUMP;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.SEQ;
import mojo.translate.exprs.Expr;

public abstract class IfStmt extends mojo.semant.stmts.IfStmt {
    static {
        Stmt.Methods(T.class, (t,c) -> Compile((T)t, c));
    }

    private static Tree.Stm Compile(T p, Stmt.CompileContext c) {
        // TODO

        if (p.elseStmt != null) {
            Label thenLabel = new Label();
            Label elseLabel = new Label();
            Label doneLabel = new Label();


            Tree.Stm thenStm = Stmt.Compile(p.thenStmt, c);
            Tree.Stm condJump = Expr.CompileBranch(p.expr, thenLabel, elseLabel);
            Tree.Stm elseStm  = Stmt.Compile(p.elseStmt, c);
            return SEQ(
                condJump,
                LABEL(thenLabel),
                thenStm,
                JUMP(doneLabel),
                LABEL(elseLabel),
                elseStm,
                LABEL(doneLabel)
            );
        } else {
            Label thenLabel = new Label();
            Label doneLabel = new Label();

            Tree.Stm thenStm = Stmt.Compile(p.thenStmt, c);

            Tree.Stm condJump = Expr.CompileBranch(p.expr, thenLabel, doneLabel);
            return SEQ(
                condJump,
                LABEL(thenLabel),
                thenStm,
                LABEL(doneLabel)
            );
        }
    }
}