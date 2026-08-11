/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.stmts;

import Translate.Tree;
import static mojo.translate.Tree.JUMP;
import static mojo.translate.Tree.SEQ;
import mojo.translate.values.Procedure;

public abstract class ReturnStmt extends mojo.semant.stmts.ReturnStmt {
    static {
        Stmt.Methods(T.class, (t,c) -> Compile((T)t, c));
    }

    private static Tree.Stm Compile(T p, Stmt.CompileContext c) {
        return SEQ(Procedure.EmitReturn(c.proc(), p.expr), JUMP(c.returnLabel()));
    }
}
