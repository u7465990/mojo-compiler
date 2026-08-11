/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.values;

import java.util.List;
import mojo.absyn.Node;
import mojo.absyn.stmts.BlockStmt;
import mojo.absyn.stmts.Stmt;
import mojo.misc.ProcBody;
import mojo.misc.Scope;
import org.antlr.v4.runtime.Token;

public abstract class Module extends Value {
    public static final class T extends Value.T {
        public final List<Value.T> decls;
        public final BlockStmt.T block;
        public final boolean isInterface;
        private T(Token t, String name, List<Value.T> decls, BlockStmt.T block) {
            super(t, name);
            this.decls = decls;
            this.block = block;
            this.isInterface = block == null;
            this.readonly = true;
        }
        public Scope.T localScope;
        public ProcBody.T body;
    }

    public static T New(String name, List<Value.T> decls, BlockStmt.T block) {
        var t = new T(Node.ID(name), name, decls, block);
        return t;
    }

    public static boolean Is(Value.T v) {
        return v instanceof T;
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        for (var v: t.decls) Value.Print(v, i, ps);
        if (t.block != null) Stmt.Print(t.block, i, ps);
    }

    static {
        Value.Methods(T.class, (t,i,ps) -> Print((T)t, i, ps));
    }
}
