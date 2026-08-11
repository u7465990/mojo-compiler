/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.types;

import java.util.HashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import mojo.translate.Tree;
import mojo.translate.builtinTypes.Addr;
import mojo.translate.builtinTypes.Bool;
import mojo.translate.builtinTypes.Byte;
import mojo.translate.builtinTypes.Char;
import mojo.translate.builtinTypes.ErrType;
import mojo.translate.builtinTypes.Int;
import mojo.translate.builtinTypes.Null;
import mojo.translate.builtinTypes.Refany;
import mojo.translate.builtinTypes.Root;
import mojo.translate.builtinTypes.Text;

public abstract class Type extends mojo.semant.types.Type {
    @FunctionalInterface
    public interface InitFunction<T, U, R> {
        R apply(T t, U u, boolean zeroed);
    }

    private record
        Methods(Consumer<T> compile,
                InitFunction<T,Tree.Exp,Tree.Stm> initValue,
                Function<T,Integer> hash,
                BiConsumer<T,TypeFP.FPInfo> fprint){}

    public static void Methods(Class<? extends T> c,
                               Consumer<T> compile,
                               InitFunction<T,Tree.Exp,Tree.Stm> initValue,
                               Function<T,Integer> hash,
                               BiConsumer<T,TypeFP.FPInfo> fprint)
    {
        assert methods.get(c) == null;
        var m = new Methods(compile, initValue, hash, fprint);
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
            className = "mojo.translate" + className.substring(prefix.length());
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
    
    public static void Compile(T t) {
        if (t == null) return;
        var u = Type.Check(t);
        var compiler = methods(t).compile;
        if (compiled.put(u, u) != null) return;
        compiler.accept(t);
    }

    private static final HashMap<T,T> compiled = new HashMap<>();
    static {
        compiled.put(Check(Addr.T),    Addr.T);
        compiled.put(Check(Bool.T),    Bool.T);
        compiled.put(Check(Byte.T),    Byte.T);
        compiled.put(Check(Char.T),    Char.T);
        compiled.put(Check(Int.T),     Int.T);
        compiled.put(Check(Null.T),    Null.T);
        compiled.put(Check(Root.T),    Root.T);
        compiled.put(Check(Refany.T),  Refany.T);
        compiled.put(Check(Text.T),    Text.T);
        compiled.put(Check(ErrType.T), ErrType.T);
    }

    /**
     * Initialize the variable addressed by 'e' to an arbitrary value
     * of type 't'.  If 'zeroed' the variable is assumed to already
     * have all bits set to zero.
     */
    public static Tree.Stm InitValue(T t, Tree.Exp e, boolean zeroed) {
        if (t == null) return null;
        t = Type.Check(t);
        return methods(t).initValue.apply(t, e, zeroed);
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

    public static int Hash(T p) {
        if (p == null) return 0;
        var t = Type.Check(p);
        return methods(t).hash.apply(t);
    }

    public static void FPrint(T t, TypeFP.FPInfo x) {
        methods(t).fprint.accept(t, x);
    }
}
