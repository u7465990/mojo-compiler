/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.types;

import mojo.absyn.Node;
import org.antlr.v4.runtime.Token;

public abstract class RefType extends Type {
    protected static final class T extends Base.T {
        public Type.T target;
        private T(Token t, Type.T target) {
            super(t);
            this.target = target;
        }
    }

    public static T New(Token token, Type.T target) {
        return new T(token, target);
    }
    protected static T New(String name, Type.T target) {
        return new T(Node.ID(name), target);
    }

    static {
        Type.NewMethods(T.class, (t,ps,i) -> Print((T)t, ps, i));
    }

    private static void Print(T t, java.io.PrintStream ps, int i) {
        ps.print(t.token.getText() + " ");
        Type.Print(ps, t.target, i+2);
    }
}
