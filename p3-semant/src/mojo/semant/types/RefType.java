/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.types;

import mojo.misc.TInt;
import mojo.misc.Target;
import mojo.semant.builtinTypes.Addr;
import mojo.semant.builtinTypes.Null;
import mojo.semant.builtinTypes.Refany;
import mojo.misc.Error;

public abstract class RefType extends mojo.absyn.types.RefType {
    static {
        Type.Methods(T.class,
                     t -> Check((T)t),
                     (ts,x) -> EqualChk((T)ts[0],ts[1],x),
                     (a,b) -> Subtyper((T)a,b),
                     _ -> false,
                     _ -> false,
                     _ -> false,
                     _ -> false,
                     _ -> TInt.Zero,
                     _ -> TInt.MOne,
                     null,
                     (t,info) -> FPrint((T)t,info),
                     (t,ps) -> Print((T)t,ps));
    }

    private static T Reduce(Type.T t) {
        for (;;) {
            if (NamedType.Is(t)) t = Type.Strip(t);
            if (t instanceof T p) return p;
            // if (!(t instanceof OpaqueType.T))
            return null;
            // t = Revelation.LookUp(t);
        }
    }
    public static boolean Is(Type.T t) {
        return Reduce(t) != null;
    }

    public static Type.T Target(Type.T t) {
        var p = Reduce(t);
        if (p == null) return null;
        return p.target;
    }

    private static void Check(T t) {
        // TODO:
        // - set bits, bytes, alignment to target address values
        // - incrememnt type checking recursion depth
        // - set checked
        // - check and set target
        // - decrememt type checking recursion depth
        t.bits = Target.Addr.size();
        t.bytes = Target.Addr.bytes();
        t.align = Target.Addr.bytes();
        
        Type.recursionDepth++;
        t.checked = true;   
        t.target = Type.Check(t.target);
        if (Type.IsEmpty(t.target)) {
            Error.Msg(t.token, "reference type cannot refer to empty type");
        }

        Type.recursionDepth--;


    }

    private static boolean EqualChk(T a, Type.T tb, Type.Assumption x) {
        return tb instanceof T b
            && (a.target == null && b.target == null && a == b
                || Type.IsEqual(a.target, b.target, x));
    }

    private static boolean Subtyper(T a, Type.T b) {
        // TODO: Null <: ref T <: Refany That is, Refany contains
        // all references, and null is a member of every reference
        // type.
        if (Type.IsEqual(a, Null.T, null)) return true;

        if (Type.IsEqual(b, Refany.T, null)) return true;

        if (b instanceof T bRef) {
            // if a.target <: b.target，then a <: b
            return Type.IsSubtype(a.target, bRef.target);
        }

        return false;
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        if (Type.IsEqual(p, Refany.T, null)) {
            x.tag = "$refany";
            x.nodes = new Type.T[0];
        } else if (Type.IsEqual(p, Addr.T, null)) {
            x.tag = "$address";
            x.nodes = new Type.T[0];
        } else if (Type.IsEqual(p, Null.T, null)) {
            x.tag = "$null";
            x.nodes = new Type.T[0];
        } else {
            x.buf.append("REF");
            x.nodes = new Type.T[]{p.target};
        }
    }

    private static void Print(T p, java.io.PrintStream ps) {
        ps.print("ref ");
        Type.Print(p.target, ps, true);
    }
}
