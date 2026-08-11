/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.values;

import mojo.absyn.stmts.BlockStmt;
import mojo.absyn.stmts.Stmt;
import mojo.absyn.types.ProcType;
import mojo.absyn.types.Type;
import mojo.misc.ProcBody;
import mojo.misc.Scope;
import org.antlr.v4.runtime.Token;

public abstract class Procedure extends Value {
    public static final class T extends Value.T {
        public final Type.T sig;
        public final BlockStmt.T block;
        private T(Token id, Type.T sig, BlockStmt.T block) {
            super(id, id.getText());
            this.sig = sig;
            this.block = block;
            this.readonly = true;
            this.builtin = false;
            this.predefined = false;
            this.assignable = true;
            if (block == null) {
                this.external = true;
                this.extName = name;
            }
        }
        private T(Token id, Type.T sig) {
            super(id, id.getText());
            this.sig = sig;
            this.block = null;
            this.readonly = true;
            this.builtin = true;
            this.predefined = true;
            this.assignable = false;
        }

        public Scope.T localScope;
        public ProcBody.T body;
        public Variable.T result;

        public T intf_peer, impl_peer;
        public final boolean builtin; // a global, predefined, pseudo-procedure, e.g., New
        public final boolean predefined; // either 'builtin' or a procedure in an interface known to the compiler
        public final boolean assignable; // can be assigned to a variable and passed as a parameter
    }

    public static T New(Token id, Type.T sig, BlockStmt.T block) {
        return new T(id, sig, block);
    }

    protected static T New(String name, Type.T sig) {
        return new T(ID(name), sig);
    }

    private static void Print(T t, int i, java.io.PrintStream ps) {
        ps.print(" ".repeat(i) + "proc " + t.token.getText() + " ");
        ProcType.PrintSig(t.sig, ps, i+2);
        if (t.block != null) {
            ps.println();
            Stmt.Print(t.block, i, ps);
        } else ps.println(";");
    }

    static {
        Value.Methods(T.class, (t,i,ps) -> Print((T)t, i, ps));
    }
}
