/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.values;

import mojo.translate.Tree;
import mojo.translate.types.Type;
import mojo.translate.types.TypeFP
;
public abstract class Field extends mojo.semant.values.Field {
    static {
        Value.Methods(T.class,
                      (t,e) -> Value.NoLoader((T)t,e),
                      (t) -> Value.Never((T)t),
                      (t) -> Compile((T)t),
                      (t) -> Value.NoInit((T)t),
                      null,
                      null,
                      Value::Self,
                      (t,x) -> AddFPTag((T)t,x),
                      t -> Type.Strip(TypeOf((T)t)));
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        Value.FPStart(t, x, "FIELD ", 0, false);
        return 1;
    }

    private static Tree.Stm Compile(T t) {
        Type.Check(t.tipe);
        Type.Compile(t.tipe);
        return null;
    }
}
