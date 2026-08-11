/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.builtinTypes;

import mojo.absyn.Node;
import mojo.absyn.types.Type;

public abstract class ErrType extends Type {
    public static final class T extends Base.T {
        private T() { super(Node.ID("_error_")); }
    }
    public static final T T = new T();
    static { Type.NewMethods(T.class, (t,ps,_) -> Print((T)t,ps)); }
    private static void Print(T t, java.io.PrintStream ps) {
        ps.print(t.token.getText());
    }
}
