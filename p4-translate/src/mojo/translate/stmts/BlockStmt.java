/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.stmts;

import Translate.Tree;
import mojo.misc.Scope;
import static mojo.translate.Tree.SEQ;
import mojo.translate.values.Value;

public abstract class BlockStmt extends mojo.semant.stmts.BlockStmt {
    static {
        Stmt.Methods(T.class, (t,c) -> Compile((T)t,c));
    }

    private static Tree.Stm Compile(T p, Stmt.CompileContext c) {
        Tree.Stm stm = null;
        if (p.scope != null) {
            Scope.T zz = Scope.Push(p.scope);
            Scope.Enter(p.scope, Value::Declare);
            for (var v: p.scope) stm = SEQ(stm, Value.LangInit(v));
            for (var v: p.scope) stm = SEQ(stm, Value.UserInit(v));
            for (var x : p.body) stm = SEQ(stm, Stmt.Compile(x, c));
            Scope.Exit(p.scope);
            Scope.Pop(zz);
        } else {
            for (var x : p.body) stm = SEQ(stm, Stmt.Compile(x, c));
        }
        return stm;
    }
}
