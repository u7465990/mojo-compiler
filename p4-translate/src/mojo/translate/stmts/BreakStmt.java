/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.stmts;

import Translate.Tree;
import Translate.Temp.Label;

import static mojo.translate.Tree.JUMP;

public abstract class BreakStmt extends mojo.semant.stmts.BreakStmt {
    static {
        Stmt.Methods(T.class, (t,c) -> Compile((T)t, c));
    }

    private static Tree.Stm Compile(T p, Stmt.CompileContext c) {
        // TODO
        Label breakLabel = c.loopExit();
        if (breakLabel == null) {
            return null;
        }
        return JUMP(breakLabel);
    }
}
