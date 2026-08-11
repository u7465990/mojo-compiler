/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.exprs;

import java.util.HashMap;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import mojo.misc.Error;
import mojo.misc.TInt;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.types.Type;

public abstract class Expr extends mojo.absyn.exprs.Expr {
    private static record
        Methods(Function<T,Type.Stripped.T> typeOf,
                Consumer<T> check,
                Consumer<T> need_addr,
                UnaryOperator<T> evaluate,
                BiPredicate<T[],Type.Assumption> isEqual,
                Function<T,TInt.T> min,
                Function<T,TInt.T> max,
                Predicate<T> isWritable,
                Predicate<T> isDesignator,
                BiConsumer<T,StringBuilder> genFPLiteral,
                BiConsumer<T,java.io.PrintStream> print){}

    protected static void
        Methods(Class<? extends T> c,
                Function<T,Type.Stripped.T> typeOf,
                Consumer<T> check,
                Consumer<T> needsAddress,
                UnaryOperator<T> evaluate,
                BiPredicate<T[],Type.Assumption> isEqual,
                Function<T,TInt.T> min,
                Function<T,TInt.T> max,
                Predicate<T> isWritable,
                Predicate<T> isDesignator,
                BiConsumer<T,StringBuilder> genFPLiteral,
                BiConsumer<T,java.io.PrintStream> print)
    {
        assert methods.get(c) == null;
        var m = new Methods(typeOf, check, needsAddress, evaluate, isEqual, min, max, isWritable,
                            isDesignator, genFPLiteral, print);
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
    protected static Type.Stripped.T NoType        (T t) { assert t != null; assert false; return null; }
    protected static void            NoCheck       (T t) { assert t != null; }
    protected static Expr.T          NoValue       (T t) { assert t != null; return null; }
    protected static void            NoFPLiteral   (T t, StringBuilder buf) { assert t != null && buf != null; assert false; }
    protected static Expr.T          Self          (T t) { assert t != null; return t; }
    protected static TInt.T          NoMin         (T t) { assert t != null; return Type.Min(t.type); }
    protected static TInt.T          NoMax         (T t) { assert t != null; return Type.Max(t.type); }
    protected static boolean         IsNever       (T t) { assert t != null; return false; }
    protected static boolean         IsAlways      (T t) { assert t != null; return true; }
    protected static boolean         NeverEq       (T[]ts, Type.Assumption x) { assert ts != null; return false; }
    protected static void            NotAddressable(T t) { assert t != null; assert false; }
    protected static void            NotPrintable  (T t, java.io.PrintStream ps) { assert t != null && ps != null; assert false; }

    /**
     * Return true iff (value(a) == value(b)) assuming a constant global store
     * and the type equalities represented by 'x'.
     */
    public static boolean IsEqual(T a, T b, Type.Assumption x) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        return methods(a).isEqual.test(new T[]{a, b}, x);
    }

    /**
     * Returns the type of the expression.
     */
    public static Type.Stripped.T TypeOf(T t) {
        if (t == null) return ErrType.T;
        if (t.type == null) t.type = methods(t).typeOf.apply(t);
        return t.type;
    }

    /**
     * Typechecks the expression.
     */
    public static void TypeCheck(T t) {
        if (t == null) return;
        if (t.checked) return;
        methods(t).check.accept(t);
        t.checked = true;
    }

    /**
     * Generate an "illegal operands" error message if neither 'a' nor 'b'
     * is the contagious error type and return the error type.
     */
    public static ErrType.T BadOperands(T t, Type.T a, Type.T b) {
        if (a != ErrType.T && b != ErrType.T)
            Error.Msg(t.token, "illegal operand(s) for " + t.token.getText());
        return ErrType.T;
    }

    /**
     * Returns null if 't' is not a constant, otherwise returns a simplified
     * expression that denotes t. ConstValue may be called before the expression
     * is typechecked.
     */
    public static Expr.T ConstValue(T t) {
        if (t == null) return null;
        var result = methods(t).evaluate.apply(t);
        if (result != t) TypeCheck(result);
        return result;
    }

    /**
     * Return upper and lower bounds for the value of the expression.
     */
    public static TInt.T Min(T t) {
        if (t == null) return TInt.Zero;
        assert t.checked;
        return methods(t).min.apply(t);
    }
    public static TInt.T Max(T t) {
        if (t == null) return TInt.MOne;
        assert t.checked;
        return methods(t).max.apply(t);
    }

    /**
     * true iff t is a designator.
     */
    public static boolean IsDesignator(T t) {
        if (t == null) return true;
        assert t.checked;
        return methods(t).isDesignator.test(t);
    }

    /**
     * true iff t is a writable designator.
     */
    public static boolean IsWritable(T t) {
        if (t == null) return true;
        assert t.checked;
        return methods(t).isWritable.test(t);
    }

    /**
     * Marks t as needing a memory address.
     */
    public static void NeedsAddress(T t) {
        if (t == null) return;
        assert t.checked;
        methods(t).need_addr.accept(t);
    }

    /**
     * Add the string denoting the literal value of 't' to 'buf'.
     */
    public static void GenFPLiteral(T t, StringBuilder buf) {
        var u = ConstValue(t);
        assert u != null;
        assert u.checked;
        methods(u).genFPLiteral.accept(u, buf);
    }

    /**
     * If 't' is a constant expression print its value.
     */
    public static void Print(T t, java.io.PrintStream ps) {
        var u = ConstValue(t);
        if (u == null) ps.print("null");
        else methods(u).print.accept(u, ps);
    }
}
