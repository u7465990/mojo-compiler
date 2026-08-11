/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.types;

import org.antlr.v4.runtime.Token;

public abstract class ArrayType extends Type {
    protected static final class T extends Base.T {
        public Type.T index; // null => open array
        public Type.T element;
        private T(Token t, Type.T index, Type.T element) {
            super(t);
            this.index = index;
            this.element = element;
        }
    }

    public static T New(Token token, Type.T index, Type.T element) {
        return new T(token, index, element);
    }

    static {
        Type.NewMethods(T.class, (t,ps,i) -> Print((T)t, ps, i));
    }

    private static void Print(T p, java.io.PrintStream ps, int i) {
        ps.print(p.token.getText());
        if (p.index != null)
            Type.Print(ps, p.index, i+2);
        ps.print("]");
        Type.Print(ps, p.element, i+2);
    }
}
