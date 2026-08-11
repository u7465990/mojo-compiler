/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.types;

import java.util.LinkedList;
import java.util.List;
import mojo.absyn.values.Value;
import mojo.misc.Scope;
import org.antlr.v4.runtime.Token;

public abstract class EnumType extends Type {
    protected static final class T extends Base.T {
        public final List<Value.T> elements;
        public final int number;
        private T(Token t, int number, List<Value.T> elements) {
            super(t);
            this.elements = elements;
            this.number = number;
        }
        public Scope.T scope;
    }

    public static T New(Token token, List<Value.T> elements) {
        if (elements == null) elements = new LinkedList<>();
        return new T(token, elements.size(), elements);
    }

    protected static T New(Token token, int number) {
        return new T(token, number, new LinkedList<>());
    }

    static {
        Type.NewMethods(T.class, (t,ps,i) -> Print((T)t, ps, i));
    }

    private static void Print(T p, java.io.PrintStream ps, int i) {
        ps.print(p.token.getText() + "{");
        boolean first = true;
        for (var e: p.elements) {
            if (first) {
                ps.println();
                first = false;
            } else {
                ps.println(",");
            }
            ps.print(" ".repeat(i+2));
            Value.Print(e, i, ps);
            ps.println();
        }
        if (!first) {
            ps.println();
            ps.print(" ".repeat(i));
        }
        ps.print("}");
    }
}
