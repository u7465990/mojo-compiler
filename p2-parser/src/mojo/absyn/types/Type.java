/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.types;

import java.util.HashMap;
import mojo.absyn.Node;
import mojo.absyn.values.Value;
import mojo.misc.Fingerprint;
import org.antlr.v4.runtime.Token;

public abstract class Type extends Node {
    public static final int NO_UID = -1;
    public static final int NO_SCC = 0;

    public static abstract sealed class T extends Node.T permits Stripped.T, NamedType.T {
        protected T(Token t) {
            super(t);
        }
        public int checkDepth = -1;
        public int bits = 0;
        public int bytes = 0;    // bytes
        public int align = 1;   // bytes
        public Value.T tipe;
        public boolean checked = false;
        public boolean errored = false;
        /*
         * The "scc_id" field of a "Node" "n" is used as follows:
         * = NO_SCC (=0) => "n" has never been visited
         * > NO_SCC (>0) => "n" is done, its fingerprint is in "n.fp"
         * < NO_SCC (<0) => "n" is on the active stack, stack[-n.scc_id] is its entry.
         */
        public int scc_id = NO_SCC;
        public Fingerprint fp;
        public int uid = NO_UID;
        public int rep_id = NO_UID;   
    }

    public static abstract class Stripped extends Type {
        public static abstract sealed class T
            extends Type.T permits Base.T, SubrangeType.T {
            protected T(Token t) {
                super(t);
            }
            public boolean isSolid = true;
        }
    }

    public static abstract class Base extends Stripped {
        public static abstract non-sealed class T extends Stripped.T {
            protected T(Token t) {
                super(t);
            }
        }
    }

    @FunctionalInterface
    public interface Printer { public abstract void accept(T t, java.io.PrintStream ps, int i); }

    private static record Methods(Printer printer){}

    public static void NewMethods(Class<? extends T> c, Printer printer) {
        assert methods.get(c) == null;
        var m = new Methods(printer);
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
            className = "mojo.absyn" + className.substring(prefix.length());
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

    public static void Print(java.io.PrintStream ps, T t, int i) {
        methods(t).printer.accept(t, ps, i);
    }
}
