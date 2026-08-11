/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.values;

import mojo.translate.types.Type;
import mojo.translate.types.TypeFP;

public abstract class Tipe extends mojo.semant.values.Tipe {
    static {
        Value.Methods(T.class,
                      (t,e) -> Value.NoLoader((T)t,e),
                      (t) -> Compile((T)t),
                      (t) -> Value.NoInit((T)t),
                      (t) -> Value.NoInit((T)t),
                      null,
                      null,
                      Value::Self,
                      (t,x) -> AddFPTag((T)t,x),
                      t -> ToType((T)t));
    }

    private static boolean Compile(T t) {
        Type.Compile(t.value);
        return true;
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        Value.FPStart(t, x, "TYPE ", 0, true);
        return 1;
    }
}
