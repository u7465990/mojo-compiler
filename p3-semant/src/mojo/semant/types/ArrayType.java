/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.types;

import mojo.misc.Error;
import mojo.misc.TInt;
import mojo.misc.Target;
import mojo.semant.builtinTypes.ErrType;

public abstract class ArrayType extends mojo.absyn.types.ArrayType {
    static {
        Type.Methods(T.class,
                        p -> Check((T)p),
                        (ts,x) -> EqualChk((T)ts[0],ts[1],x),
                        ArrayType::Subtyper,
                        _ -> true,
                        _ -> false,
                        _ -> false,
                        t -> IsEmpty((T)t),
                        _ -> TInt.Zero,
                        _ -> TInt.MOne,
                        null,
                        (t,info) -> FPrint((T)t,info),
                        (t,ps) -> Print((T)t,ps));
    }

    /**
     * If 'array' is an array type, returns index and element
     * to the appropriate types.  Otherwise, returns null. *)
     */
    public static Split Split(Type.T t) {
        var p = Reduce(t);
        if (p == null) return null;
        return new Split(p.index, p.element);
    }
    public record Split(Type.T index, Type.T element) {}

    protected static T Reduce(Type.T t) {
        if (NamedType.Is(t)) t = Type.Strip(t);
        if (t instanceof T p) return p;
        return null;
    }

    public static boolean Is(Type.T t) {
        return Reduce(t) != null;
    }

    /**
     * If 't' is a fixed array type '[I]X', returns '[]X', otherwise
     * returns 't'.
     */
    protected static Type.T OpenCousin(Type.T t) {
        var p = Reduce(t);
        if (p == null || p.index != null) return t;
        return New(t.token, null, p.element);
    }

    /**
     * Return true iff 't' is an open array type
     */
    public static boolean IsOpen(Type.T t) {
        var p = Reduce(t);
        if (p == null) return false;
        return p.index == null;
    }

    /**
     * If 't' is an n-dimensional open array, returns n else returns 0
     */
    public static int OpenDepth(Type.T t) {
        var p = Reduce(t);
        if (p == null || p.index != null) return 0;
        return 1 + OpenDepth(p.element);
    }

    /**
     * If 't' is an n-dimensional open array, returns the type of the base
     * elements; otherwise, returns t. That is, strip all the [] in 
     * front of t.
     */
    public static Type.T OpenType(Type.T t) {
        var p = Reduce(t);
        if (p == null || p.index != null) return t;
        return OpenType(p.element);
    }

    /**
     * If 't' is an array type, returns the packed size in bits of
     * its elements.  Otherwise, returns 0.
     */
    public static int EltPack(Type.T t) {
        var p = Reduce(t);
        if (p == null) return 0;
        if (p.index != null) return p.element.bytes * Target.Byte;
        return OpenType(t).bytes * Target.Byte;
    }

    /**
     * If 't' is an array type, returns the bit alignment of
     * its elements.  Otherwise, returns Target.Byte.
     */
    public static int EltAlign(Type.T t) {
        var p = Reduce(t);
        if (p == null) return Target.Byte;
        return OpenType(t).align;
    }    

    private static void Check(T p) {
        var te = Type.Check(p.element);
        p.element = te;
        p.isSolid = te.isSolid;

        assert p.index == null;
    }

    private static boolean EqualChk(T a, Type.T tb, Type.Assumption x) {
        return tb instanceof T b
            && Type.IsEqual(a.element, b.element, x)
            && OpenDepth(a) == OpenDepth(b)
            && (a.index == null && b.index == null
                || Type.IsEqual(a.index, b.index, x));
    }

    private static boolean Subtyper(Type.T ta, Type.T tb) {
        // TODO: return true if ta <: tb
        
        return Type.IsEqual(ta, tb, null);
    }

    private static boolean IsEmpty(T p) {
        return Type.IsEmpty(p.element);
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        if (p.index != null) {
            x.tag = "ARRAY";
            x.nodes = new Type.T[]{p.index, p.element};
        } else {
            x.tag = "OPENARRAY";
            x.nodes = new Type.T[]{p.element};
        }
    }

    private static void Print(T p, java.io.PrintStream ps) {
        ps.print("[");
        var index = p.index;
        if (index != null) Type.Print(index, ps, true);
        ps.print("]");
        Type.Print(p.element, ps, true);
    }
}
