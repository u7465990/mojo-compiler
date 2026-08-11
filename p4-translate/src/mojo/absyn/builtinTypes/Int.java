/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.builtinTypes;

import mojo.absyn.Node;
import mojo.absyn.types.Type;

public abstract class Int extends Type {
    public static final class T extends Base.T {
        private T() { super(Node.ID("int")); }
    }
    public static final T T = new T();
    static { Type.NewMethods(T.class, (t,ps,i) -> Print((T)t,ps,i)); }
    public static void Print(T t, java.io.PrintStream ps, int i) {
        ps.print(t.token.getText());
    }
}
