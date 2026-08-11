/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.types;

import java.util.LinkedList;
import java.util.List;
import mojo.absyn.builtinTypes.Root;
import mojo.absyn.values.Field;
import mojo.absyn.values.Method;
import mojo.absyn.values.Value;
import mojo.misc.Scope;
import org.antlr.v4.runtime.Token;

public abstract class ObjectType extends Type {
    protected static final class T extends Base.T {
        public Type.T parent;
        public final List<Value.T> fields;
        public final List<Value.T> methods, overrides;
        private T(Token t, Type.T parent,
                  List<Value.T> fields,
                  List<Value.T> methods,
                  List<Value.T> overrides) {
            super(t);
            this.parent = parent;
            this.fields = fields;
            this.methods = methods;
            this.overrides = overrides;
        }
        public Scope.T fieldScope, methodScope;
        public int fieldOffset = -1, fieldSize = -1, fieldAlign = -1;
        public int methodOffset = -1, methodSize = 0, overrideSize = 0;
    }

    public static T New(Token token, Type.T parent,
                        List<Value.T> fields,
                        List<Value.T> methods,
                        List<Value.T> overrides) {
        if (parent == null) parent = Root.T;
        if (fields == null) fields = new LinkedList<>();
        if (methods == null) methods = new LinkedList<>();
        if (overrides == null) overrides = new LinkedList<>();
        return new T(token, parent, fields, methods, overrides);
    }

    static {
        Type.NewMethods(T.class, (t,ps,i) -> Print((T)t, ps, i));
    }

    private static void Print(T t, java.io.PrintStream ps, int i) {
        if (t == Root.T) {
            ps.print(t.token.getText());
            return;
        }
        if (t.parent != null) {
            Type.Print(ps, t.parent, i);
            ps.print(" ");
        }
        ps.print(t.token.getText() + " {");
        boolean first = true;
        for (var v: t.fields) {
            if (first) {
                ps.println();
                first = false;
            }
            Field.Print(v, i+2, ps);
        }
        for (var v: t.methods) {
            if (first) {
                ps.println();
                first = false;
            }
            Method.Print(v, i+2, ps);
        }
        for (var v: t.overrides) {
            if (first) {
                ps.println();
                first = false;
            }
            Method.Print(v, i+2, ps);
        }
        ps.print("}");
    }
}
