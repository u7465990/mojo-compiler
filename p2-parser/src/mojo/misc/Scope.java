/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.misc;

import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import mojo.absyn.values.Procedure;
import mojo.absyn.values.Value;

/**
 * The block-structured symbol table mapping symbols to values.
 */
public class Scope {
    public static class T implements Iterable<Value.T> {
        private final T parent;
        private final String name;
        private final List<T> children = new LinkedList<>();
        private final Map<String, Value.T> map = new LinkedHashMap<>();
        public final boolean open;   // => lookups can see parent
        public final boolean module; // => is an outer module scope
        public final boolean nested; // => is a nested block
        public final boolean proc;
        private T(boolean open, String name, boolean module, boolean nested) {
            this.parent = top;
            if (top != null && name == null)
                name = Integer.toString(top.children.size());
            this.name = name;
            this.open = open;
            this.module = module;
            this.nested = nested;
            this.proc = open && !module && !nested;
        }
        @Override
        public Iterator<Value.T> iterator() {
            return map.values().iterator();
        }
        public Collection<Value.T> values() {
            return map.values();
        }
        public int size() {
            return map.size();
        }
        @Override
        public String toString() {
            if (module || parent == null) return name;
            if (parent.name == null) return name;
            return parent.toString() + "." + name;
        }
    }

    // explicit reset
    public static final T Initial = PushNew(false, "__BUILTIN__", false, false);
    private static T top = Initial;

    public static void PopNew() {
        top = top.parent;
    }

    public static T PushNew(boolean open, String name, boolean module, boolean nested) {
        var t = new T(open, name, module, nested);
        if (top != null) top.children.add(t);
        return top = t;
    }

    public static T PushNewModule(String name) {
        return PushNew(true, name, true, false);
    }

    public static T PushNewProc(String name) {
        return PushNew(true, name, false, false);
    }

    public static T PushNewOpen() {
        return PushNew(true, null, false, true);
    }

    public static T PushNewClosed() {
        return PushNew(false, null, false, true);
    }

    /**
     * Reset the top of the scope stack.
     * @param t the new top
     * @return the scope to reset to (for later Pop)
     */
    public static T Push(T t) {
        T old = top;
        assert t != null;
        top = t;
        return old;
    }

    /**
     * Reset the top of the scope stack.
     * @param old the scope to reset to (from previous Push)
     */
    public static void Pop(T old) {
        assert old != null;
        top = old;
    }

    /**
     * @return the top "open" scope
     */
    public static T Top() {
        T t = top;
        while (t != null && !t.open)
            t = t.parent;
        return t;
    }

    /**
     * Insert a value into the current (top) scope,
     * but only if it has not been inserted into any other scope.
     * @param o the value to insert
     */
    public static void Insert(Value.T o) {
        T t = top;
        // check for a reserved word
        if (t != Initial && LookUp(Initial, o.name, true) != null)
            Error.ID(o.token, "Reserved identifier redefined");
        else if (t.map.get(o.name) != null) {
            Error.ID(o.token, "symbol redefined");
        } else
            t.map.put(o.name, o);
        if (o.scope == null) o.scope = top;
    }

    public static <V extends Value.T> void Insert(List<V> values) {
        if (values == null) return;
        for (var v : values) Insert(v);
    }

    /**
     * Look up the value denoted by a symbol in a given scope.
     * Notes when a value is referenced from an inner scope.
     * @param t the scope in which to look for the symbol
     * @param name the symbol to look up
     * @param strict look up in outer scopes if false?
     * @return the value denoted by the symbol
     */
    public static Value.T LookUp(T t, String name, boolean strict) {
        Value.T o;
        boolean up_level = false;
        for (;;) {
            if (t == null) return null;
            o = t.map.get(name);
            if (o != null) break;
            if (strict || !t.open) return null;
            up_level = up_level || t.proc;
            t = t.parent;
        }
        assert o != null;
        o.up_level = o.up_level || up_level;
        return o;
    }

    /**
     * Test if a scope is the outermost (module/interface level) scope
     * @param t the scope to test
     * @return true if outermost, false if not
     */
    public static boolean OuterMost(T t) {
        return t != null && t.module;
    }

    @FunctionalInterface
    public interface Visitor<V extends Value.T> { public abstract void visit(V v); }

    public static void TypeCheck(T t, Visitor<Value.T> typeCheck, Visitor<Procedure.T> checkBody) {
        // note: we separate the type checking of procedure heads and
        // bodies in an attempt to keep the error messages sorted in a
        // rational order
        if (t == null) return;
        for (var v: t) typeCheck.visit(v);
        for (var v: t) if (v instanceof Procedure.T p) checkBody.visit(p);
    }

    public static void Enter(T t, Visitor<Value.T> declarer) {
        if (t == null) return;
        for (var v: t) if (v instanceof Procedure.T) /* skip */; else declarer.visit(v);
        for (var v: t) if (v instanceof Procedure.T) declarer.visit(v); else /* skip */;
    }

    public static void Exit(T t) {}

    public static String NameToPrefix(Value.T v, boolean considerExternal,
                                      boolean dots, boolean withModule) {
        v = Value.Base(v);
        String dot = dots ? "." : "__";
        if (considerExternal && Value.IsExternal(v))
            // simple external name: foo
            return v.extName;
        else if (Value.IsExported(v) || Value.IsImported(v) || v.scope.module) {
            // global names: foo, module.foo
            if (v.scope == null || v.scope.name == null || !withModule)
                return v.name;
            else
                return v.scope.name + dot + v.name;
        } else if (withModule) {
            // procedure => fully qualified name: module.p1.p2.p
            StringBuilder result = new StringBuilder(v.name);
            for (T t = v.scope; t != null; t = t.parent) {
                if (t.name != null) result.insert(0, t.name + dot);
                if (!t.open) break;
                if (t.module) break;
            }
            return result.toString();
        } else {
            // variable => simple name: foo
            StringBuilder result = new StringBuilder(v.name);
            for (T t = v.scope; t != null; t = t.parent) {
                if (t.name != null) result.insert(0, t.name + dot);
                if (!t.open || !t.proc) break;
            }
            return result.toString();
        }
    }

    public static void Reset() {
        top = Initial;
    }

    public static <V extends Value.T> void Print(java.io.PrintStream ps, T t,
                                                 Visitor<Value.T> printer) {
        if (!t.open) return;
        ps.println("BEGIN " + t);
        for (var v: t) printer.visit(v);
        for (var child: t.children) Print(ps, child, printer);
        ps.println("END " + t);
    }
}
