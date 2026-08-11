/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.types;

import mojo.misc.Error;
import mojo.translate.Tree;

public abstract class NamedType extends mojo.semant.types.NamedType {
    private static void Compile(T t) {
        Resolve(t);
        if (t.type != null) Type.Compile(t.type);
    }

    private static Tree.Stm GenInit(T t, Tree.Exp lvalue, boolean zeroed) {
        Resolve(t);
        return Type.InitValue(t.type, lvalue, zeroed);
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        Error.ID(p.token, "INTERNAL ERROR: fingerprint of named type");
        Resolve(p);
        if (p.type != null) TypeFP.FPrint(p.type, x);
    }

    static {
        Type.Methods(T.class,
                     t -> Compile((T)t),
                     (t,e,z) -> GenInit((T)t,e,z),
                     null,
                     (t,info) -> FPrint((T)t, info));
    }
}
