/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.types;

import java.util.HashMap;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import mojo.misc.Error;
import mojo.misc.TInt;
import mojo.misc.Target;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.values.Value;

public abstract class Type extends mojo.absyn.types.Type {
    private record
        Methods(Consumer<T> check,
                BiPredicate<T[],Type.Assumption> isEqual, // IsEqual isEqual,
                BiPredicate<T,T> isSubtype,
                Predicate<T> isStructured,
                Predicate<T> isOrdinal,
                Predicate<T> isSigned,
                Predicate<T> isEmpty,
                Function<T,TInt.T> min,
                Function<T,TInt.T> max,
                Function<T,TInt.T> number,
                BiConsumer<T,TypeFP.FPInfo> fprint,
                BiConsumer<T,java.io.PrintStream> print){}

    public static void Methods(
        Class<? extends T> c,
        Consumer<T> check,
        BiPredicate<T[],Type.Assumption> isEqual,
        BiPredicate<T,T> isSubtype,
        Predicate<T> isStructured,
        Predicate<T> isOrdinal,
        Predicate<T> isSigned,
        Predicate<T> isEmpty,
        Function<T,TInt.T> min,
        Function<T,TInt.T> max,
        Function<T,TInt.T> number,
        BiConsumer<T,TypeFP.FPInfo> fprint,
        BiConsumer<T,java.io.PrintStream> print)
    {
        assert methods.get(c) == null;
        var m = new Methods(check, isEqual, isSubtype, isStructured, isOrdinal, isSigned, isEmpty,
                            min, max, number, fprint, print);
        methods.put(c, m);
    }

    private static final HashMap<Class<? extends T>, Methods> methods = new HashMap<>();
    private static Methods methods(T t) {
        var c = t.getClass();
        var m = methods.get(c);
        if (m == null) {
            String prefix = "mojo.absyn";
            String className = c.getDeclaringClass().getCanonicalName();
            assert className.startsWith(prefix);
            className = "mojo.semant" + className.substring(prefix.length());
            try {
                Class.forName(className);
            } catch (ClassNotFoundException e) {
                assert false : e.getMessage();
            }
            m = methods.get(c);
            assert m != null : className;
        }
        return m;
    }

    // default methods
    public static boolean NeverEqual(T[] ts, Type.Assumption x) {
        assert ts[0] != ts[1];
        return false;
    }

    /**
     * Incremented/decremented every time the type checker enter (leaves)
     * one of the types that's allowed to introduce recursions.
     * (i.e., ref, object, proc)
     */
    public static int recursionDepth = 0;

    /**
     * (Re)initializes the module and all other type modules.
     */
    public static void Reset() {
        recursionDepth = 0;
        // compile_started = false;
        // TypeTbl.Reset (compiled);
        // TypeTbl.Reset (visible_cells);
        // TypeTbl.Reset (visible_types);
    }

    /**
     * Type check type 't'. Return the underlying constructed
     * (i.e., not Named) type node.
     */
    public static Stripped.T Check(T t) {
        // ensure that 't' is checked and return the underlying constructed type
        if (t == null) return ErrType.T;
        if (!t.checked) {
            if (t.checkDepth == recursionDepth) {
                IllegalRecursion(t);
            } else {
                int saveDepth = t.checkDepth;
                t.checkDepth = recursionDepth;
                methods(t).check.accept(t);
                t.checkDepth = saveDepth;
                t.checked = true;
            }
        }
        return Strip(t);
    }

    /**
     * Return the constructed type of 't' (i.e., strip renaming)
     */
    public static Stripped.T Strip(T t) {
        if (t == null) return null;
        T u = t, v = t;
        for (;;) {
            if (NamedType.Is(u)) u = NamedType.Strip(u);
            else return (Stripped.T)u;
            if (NamedType.Is(v)) v = NamedType.Strip(v);
            else return (Stripped.T)v;
            if (NamedType.Is(v)) v = NamedType.Strip(v);
            else return (Stripped.T)v;
            if (u == v) {
                IllegalRecursion(t);
                return ErrType.T;
            }
        }
    }

    /**
     * Return the base type of 't' (strip renaming, packing & subranges)
     */
    public static Base.T Base(T t) {
        if (t == null) return null;
        T u = t, v = t;
        for (;;) {
            if (NamedType.Is(u)) u = NamedType.Strip(u);
            else if (SubrangeType.Is(u)) u = SubrangeType.Base(u);
            else return (Base.T)u;
            if (NamedType.Is(v)) v = NamedType.Strip(v);
            else if (SubrangeType.Is(v)) v = SubrangeType.Base(v);
            else return (Base.T)v;
            if (NamedType.Is(v)) v = NamedType.Strip(v);
            else if (SubrangeType.Is(v)) v = SubrangeType.Base(v);
            else return (Base.T)v;
            if (u == v) {
                IllegalRecursion(t);
                return ErrType.T;
            }
        }
    }
    
    /**
    * Returns the code generator's representation for 't', either
    * as a variable in memory or as an operand on the evaluation stack
    * depending on 'in_memory'
    */
    public static Target.Type CGType(T t, boolean in_memory) { assert false; return null; }

    /**
     * Always represented as an address on the CG stack (record, array, or large set)
     * PRE: 't' need not be checked.
     */
    public static boolean IsStructured(Type.T t) {
        if (t == null) return false;
        return methods(t).isStructured.test(t);
    }

    /**
     * Return true if the type is an ordinal (integer, enumeration, subrange)
     */
    public static boolean IsOrdinal(T t) {
        if (t == null) return false;
        t = Check(t);
        return methods(t).isOrdinal.test(t);
    }    

    /**
     * Return true if the type 't' is a signed ordinal (integer, subrange)
     */
    public static boolean IsSigned(T t) {
        if (t == null) return false;
        t = Check(t);
        return methods(t).isSigned.test(t);
    }    

    /**
     * Return the number of values of the type.
     */
    public static TInt.T Number(T t) {
        if (t == null) return null;
        t = Check(t);
        var number = methods(t).number.apply(t);
        if (TInt.GE(number, Target.Int.min()) && TInt.LE(number, Target.Int.max()))
            return number;
        Error.Msg(t.token, "type has too many elements");
        return Target.Int.max();
    }

    /**
     * Return bounds for ordinal types,
     * [0,-1] for non-ordinal types. 
     * @param t
     * @return
     */
    public static TInt.T Min(T t) {
        t = Check(t);
        return methods(t).min.apply(t);
    }
    public static TInt.T Max(T t) {
        t = Check(t);
        return methods(t).max.apply(t);
    }

    protected static void IllegalRecursion(T t) {
        if (t.errored) return; // don't reissue the error message
        var n = NamedType.Split(t);
        if (n != null) {
            if (n.value() != null)
                Value.IllegalRecursion(n.value());
            else
                Error.Txt(t.token, n.name(), "illegal recursive type declaration");
        } else
            Error.Msg(t.token, "illegal recursive type declaration");
        t.errored = true;
    }

    public static boolean structural = true;
    // Used to terminate recursion in type equivalence.
    public static class Assumption {
        final Assumption prev;
        final T a, b;

        Assumption(Assumption prev, T a, T b) {
            this.prev = prev;
            this.a = a;
            this.b = b;
        }
    }


    /**
     * Returns true iff (a == b) given the assumptions x, false if not.
     */
    public static boolean IsEqual(T a, T b, Assumption x) {
        if (a == null || b == null) return false;
        if (a == b) return true;
        if (NamedType.Is(a)) a = Strip(a);
        if (NamedType.Is(b)) b = Strip(b);
        if (a == b) return true;
        // Considers Type.Err.T to be equal to any type
        if (a == ErrType.T || b == ErrType.T) return true;
        if (!structural) return false;

        // try their id's first
        if (a.uid != NO_UID && b.uid != NO_UID) return a.uid == b.uid;

        // at this point, both types have the same class, but one or both
        // of them is unchecked 

        // search the existing list of assumptions
        for (Assumption y = x; y != null; y = y.prev) {
            if (y.a == a) {
                if (y.b == b) return true;
            } else if (y.a == b) {
                if (y.b == a) return true;
            }
        }
        // add a new assumption
        Assumption y = new Assumption(x, a, b);
        var isEqual = methods(a).isEqual.test(new T[]{a, b}, y);
        if (!isEqual) return false;
        if (x == null) {
            // with no assumptions we now know that the types are equal...
            if (a.uid == NO_UID) { a.fp = b.fp; a.uid = b.uid; }
            if (b.uid == NO_UID) { b.fp = a.fp; b.uid = a.uid; }
        }
        return true;
    }

    /**
     * Returns true iff (a <: b)
     */
    public static boolean IsSubtype(T a, T b) {
        if (a == null || b == null) return false;
        if (a == b) return true;
        if (NamedType.Is(a)) a = Strip(a);
        if (NamedType.Is(b)) b = Strip(b);
        if (a == b) return true;
        if (a == ErrType.T || b == ErrType.T) return true;

        // try their id's first
        if (a.uid == NO_UID || b.uid == NO_UID) {
            if (Type.IsEqual(a, b, null)) return true;
        } else if (a.uid == b.uid) return true;

        // I give up, call the methods.
        return methods(a).isSubtype.test(a, b);
    }

    /**
     * Returns true iff (a := b) typechecks
     */
    public static boolean IsAssignable(T a, T b) {
        if (a == null || b == null) return false;
        if (IsEqual(a, b, null) || IsSubtype(b, a)) return true;
        if (IsOrdinal(a)) {
            // ordinal types: OK if there is a common supertype
            // and they have at least one member in common
            if (!IsEqual(Base(a), Base(b), null)) return false;
            // check for a non-empty intersection
            var min = TInt.Max(Type.Min(a), Type.Min(b));
            var max = TInt.Min(Type.Max(a), Type.Max(b));
            return TInt.LE(min, max);
        }
        if (IsSubtype(a, b)) {
            // may be ok, but must narrow rhs before doing the assignment
            // return IsSubtype(b, RefTypeany.T)
            //     || b instanceof Type.FixedArray
            //     || b instanceof Type.OpenArray
            //     || (IsSubtype(b, Type.Addr.T)
            //         && !IsEqual(b, Type.Addr.T, null));
        }
        return false;
    }    

    public static String Name(T t) {
        return "_t" + Integer.toHexString(GlobalUID(t));
    }

    public static int GlobalUID(T t) {
        var u = Check(t);
        if (u.uid == NO_UID) TypeFP.FromType(u);
        if (t != null && t.uid == NO_UID) {
            t.uid = u.uid;
            t.fp = u.fp;
        }
        return u.uid;
    }

    public static boolean IsEmpty(T t) {
        t = Check(t);
        return methods(t).isEmpty.test(t);
    }

    public static void FPrint(T t, TypeFP.FPInfo x) {
        methods(t).fprint.accept(t, x);
    }

    public static void Print(T t, java.io.PrintStream ps, boolean useName) {
        if (t == null) ps.print("null");
        else if (useName && t.tipe != null)
            ps.print(t.tipe.name);
        else methods(t).print.accept(t, ps);
    }
}
