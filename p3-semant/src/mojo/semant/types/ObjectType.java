/* Copyright (C) 1997-2026, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.types;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.antlr.v4.runtime.misc.Pair;

import mojo.misc.Error;
import mojo.misc.Scope;
import mojo.misc.TInt;
import mojo.misc.Target;
import mojo.semant.builtinTypes.Root;
import mojo.semant.values.Field;
import mojo.semant.values.Method;
import mojo.semant.values.Value;

public abstract class ObjectType extends mojo.absyn.types.ObjectType {
    static {
        Type.Methods(T.class,
                     p -> Check((T)p),
                     (ts,x) -> EqualChk((T)ts[0],ts[1],x),
                     (a,b) -> Subtyper((T)a, b),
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

    public static boolean Is(Type.T t) {
        if (NamedType.Is(t)) t = Type.Strip(t);

        // try for TYPE t = OBJECT ... END
        return t instanceof T;
    }

    /**
     * Returns the super type of 't' if 't' is an object and it
     * has been typechecked, otherwise null
     */
    public static T Super(Type.T t) {
        t = Type.Check(t);
        if (t instanceof T p) return (T)(p.parent);
        return null;
    }

    public static Value.T LookUp(Type.T type, String name) {
        for (Type.T t = type; Type.Check(t) instanceof T p; t = p.parent) {
            // found an object type => try it!
            var v = Scope.LookUp(p.methodScope, name, true);
            if (v != null)
                // find the first non-override declaration for this method
                return PrimaryMethodDeclaration(p, v);
            // try for a field
            v = Scope.LookUp(p.fieldScope, name, true);
            if (v != null) return v;
        }
        return null;
    }

    protected static Value.T PrimaryMethodDeclaration(T p, Value.T v) {
        var m = Method.Split(v);
        if (!m.override()) {
            assert m.parent() == p;
            return v;
        }
        if (inPrimLookUp.contains(p)) {
            Error.Msg(p.token, "illegal recursive supertype");
            return null;
        }
        try {
            inPrimLookUp.add(p);
            v = LookUp(p.parent, m.name());
            if (v != null) return v;
            return null;
        } finally {
            inPrimLookUp.remove(p);
        }
    }
    static final HashSet<T> inPrimLookUp = new HashSet<>();

    private static void Check(T t) {
        t.bytes = Target.Addr.bytes();
        t.align = Target.Addr.bytes();
        t.bits = Target.Addr.size();
        t.methodSize = t.methods.size() * Target.Addr.bytes();
        t.overrideSize = t.overrides.size() * Target.Addr.bytes();

        // build my scopes
        t.fieldScope = Scope.PushNewClosed();
        Scope.Insert(t.fields);
        Scope.PopNew();
        t.methodScope = Scope.PushNewClosed();
        Scope.Insert(t.methods);
        Scope.Insert(t.overrides);
        Scope.PopNew();

        // check out my super type
        // TODO:
        // - if parent (supertype) not null
        //   - check and set parent
        //   - if parent is itself an object type
        //     - if parent == this type
        //       error "illegal recursive supertype"
        //       set parent to null
        //     - else
        //       error "super type must be an object type"
        //       set parent to null
        // - check field and method scopes have non-overlapping symbols
        //   error "field and method with the same name"
        // 1. Check supertype
        if (t.parent != null) {
            Type.T parentType = Type.Check(t.parent);
            if (ObjectType.Is(parentType)) {
                if (Type.IsEqual(parentType, t, null)) {
                    Error.Msg(t.token, "illegal recursive supertype");
                    t.parent = null;
                } else {
                    t.parent = parentType;
                }
            } else {
                Error.Msg(t.token, "super type must be an object type");
                t.parent = null;
            }
        } else {
            t.parent = Root.T;
        }

        // 2. Check field and method names do not overlap
        Set<String> fieldNames = new HashSet<>();
        for (var f : t.fields) {
            fieldNames.add(Field.Split(f).name());
        }
        for (var m : t.methods) {
            String mName = Method.Split(m).name();
            if (fieldNames.contains(mName)) {
                Error.Msg(m.token, "field and method with the same name");
            }
        }
        for (var ov : t.overrides) {
            String ovName = Method.Split(ov).name();
            if (fieldNames.contains(ovName)) {
                Error.Msg(ov.token, "field and method with the same name");
            }
        }



        Type.recursionDepth++;
        {
            t.checked = true;
            // bind method overrides to their original declaration
            int offset = 0;

            // TODO: For each method in this type's method scope
            // - if method is an override o
            //   - lookup method m in parent
            //     - if found then Method.NoteOverride(o, m)
            //     - else error "no method to override in supertype"
            // - else set and increment method offset (by Target.Addr.bytes())
            
            // New methods get consecutive offsets
            for (var v : t.methods) {
                Method.SetOffset(v, offset);
                offset += Target.Addr.bytes();
            }
            // Override methods inherit parent's offset and signature
            for (var v : t.overrides) {
                var m = Method.Split(v);
                Value.T original = ObjectType.LookUp(t.parent, m.name());
                if (original == null || Method.Split(original) == null) {
                    Error.Msg(v.token, "no method to override in supertype");
                } else {
                    Method.NoteOverride(v, original);
                }
            }

            // checkout my fields & methods
            Scope.TypeCheck(t.fieldScope, Value::TypeCheck, null);
            Scope.TypeCheck(t.methodScope, Value::TypeCheck, null);
        }
        Type.recursionDepth--;
        GetOffsets(t);
    }

    private static boolean EqualChk(T a, Type.T tb, Type.Assumption x) {
        // Note: it is important to do the surface syntax checks before
        // checking the types of the fields and methods.  Otherwise, we will
        // add "a = t" to the current set of assumptions and may decide that
        // other types are equal when they are not!

        return tb instanceof T b
            // check the field names and offsets
            && Field.IsEqual(a.fieldScope, b.fieldScope, x, false)
            // check the method names and offsets
            && Method.IsEqual(a.methodScope, b.methodScope, x, false)
            // check the super types
            && Type.IsEqual(a.parent, b.parent, x)
            // check the field types and default values
            && Field.IsEqual(a.fieldScope, b.fieldScope, x, true)
            // check the method types and defaults
            && Method.IsEqual(a.methodScope, b.methodScope, x, true);
    }

    private static boolean Subtyper(T a, Type.T t) {
        // TODO: return true if a <: b
        if (!(t instanceof T b)) return false;
        if (a == b) return true;
        Type.T cur = a.parent;
        while (cur != null) {
            if (Type.IsEqual(cur, b, null)) return true;
            cur = ObjectType.Super(cur);
        }
        return false;
    }

    protected static void GetSizes(T t) {
        if (t.fieldSize >= 0) return;
        if (t.parent == null) {
            t.fieldSize = 0;
            t.fieldAlign = Target.Word.bytes();
        } else {
            // compute the field sizes and alignments
            SizeAndAlign sa = SizeAndAlign(t.fieldScope);
            if (sa.overflow()) Error.Msg(t.token, "object type is too large");
            t.fieldSize = sa.recSize();
            t.fieldAlign = sa.recAlign();

            // round the object's size up to at least the size of a heap header
            t.fieldSize = RoundUp(t.fieldSize, Target.Word.bytes());
        }
    }

    static record
        SizeAndAlign(int minsize, int recSize, int recAlign, boolean isSolid, boolean overflow){}
    static SizeAndAlign SizeAndAlign(Scope.T fields) {
        // compute the size of the record
        int newSize = 0; // total size of the record
        int newAlign = Target.Word.bytes(); // minimum allowed alignment
        boolean isSolid = true;
        boolean overflow = false;

        // assign the final offsets to each field
        for (var v: fields) {
            var f = Field.Split(v);
            var t = Type.Check(f.type());
            int fieldSize, fieldAlign;
            if (ObjectType.Is(t)) {                
                fieldSize = Target.Addr.bytes();
                fieldAlign = Target.Addr.bytes();
            } else {
                fieldSize = t.bytes;
                fieldAlign = t.align;
            }
            isSolid = isSolid && t.isSolid;
            if (fieldAlign > newAlign) newAlign = fieldAlign;
            var curSize = newSize;
            newSize = RoundUp(curSize, fieldAlign);
            isSolid = isSolid && curSize == newSize;
            Field.SetOffset(v, newSize);
            newSize += fieldSize;
            if (newSize < 0) overflow = true;
        }

        var minSize = newSize;
        newSize = RoundUp(minSize, newAlign);
        isSolid = isSolid && minSize == newSize;

        if (overflow) newSize = 0;

        return new SizeAndAlign(minSize, newSize, newAlign, isSolid, overflow);
    }

    static int RoundUp(int size, int alignment) {
        if (alignment == 0) return size;
        else return ((size + alignment - 1) / alignment) * alignment;
    }

    protected static void GetOffsets(T p) {
        if (p.fieldOffset >= 0) return; // already done
        GetSizes(p);
        if (p.parent == null) {
            p.fieldOffset = 0;
            p.methodOffset = 0;
        } else if (p.parent instanceof T parent) {
            GetOffsets(parent);
            if (parent.fieldOffset >= 0) {
                p.fieldOffset = parent.fieldOffset + parent.fieldSize;
                p.fieldOffset = RoundUp(p.fieldOffset, p.fieldAlign);
                p.methodOffset = parent.methodOffset + parent.methodSize;
            }
        }
    }

    /**
     * Returns the byte offset of the methods defined in object type t if
     * all of its parents are visible, otherwise returns -1
     */
    public static int MethodOffset(Type.T t) {
        var p = Confirm(t);
        if (p == null) return -1;
        GetOffsets(p);
        return p.methodOffset;
    }

    /**
     * Returns the byte offset of the fields defined in object type 't' if
     * all of its parents are visible, otherwise returns -1
     */
    public static int FieldOffset(Type.T t) {
        var p = Confirm(t);
        if (p == null) return -1;
        GetOffsets(p);
        return p.fieldOffset;
    }

    /**
     * Returns the byte size of 't's fields, otherwise -1.
     */
    public static int FieldSize(Type.T t) {
        var p = Confirm(t);
        if (p == null) return -1;
        GetSizes(p);
        return p.fieldSize;
    }

    /**
     * Return the byte alignment of 't's fields, otherwise -1.
     */
    public static int FieldAlignment(Type.T t) {
        var p = Confirm(t);
        if (p == null) return -1;
        GetSizes(p);
        return p.fieldAlign;
    }

    private static T Confirm(Type.T t) {
        for (;;) {
            t = Type.Check(t);
            if (t instanceof T p) return p;
            else return null;
        }
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        if (Type.IsEqual(p, Root.T, null)) {
            x.tag = "$objectref";
            x.nodes = new Type.T[0];
        } else {
            x.buf.append("OBJECT");

            /* count the children */
            var n = 1; /* for supertype */
            for (var v: p.fields) n += Value.AddFPTag(v, x);
            if (!p.methods.isEmpty()) {
                x.buf.append(" METHODS");
                for (var v: p.methods) n += Value.AddFPTag(v, x);
            }

            /* add the children */
            x.nodes = new Type.T[n];
            x.nodes[0] = p.parent;
            n = 1;
            for (var v: p.fields) n = Value.AddFPEdges(v, x, n);
            for (var v: p.methods) n = Value.AddFPEdges(v, x, n);
        }
    }

    private static void Print(T p, java.io.PrintStream ps) {
        Type.Print(p.parent, ps, true);
        ps.print(" object {");
        if (p.fieldScope == null && p.methodScope == null) {
            // skip
        } else {
            boolean first = true;
            for (var v : p.fieldScope) {
                if (first) {
                    first = false;
                    ps.println();
                }
                var f = Field.Split(v);
                assert p == f.parent();
                ps.print(p.fieldOffset + f.offset() + ": ");
                Value.Print(v, ps);
                ps.println();
            }
            for (var v : p.methodScope) {
                if (first) {
                    first = false;
                    ps.println();
                }
                var m = Method.Split(v);
                var x = m.offset();
                if (m.parent() instanceof T mp) {
                    var primary = Method.Split(PrimaryMethodDeclaration(mp, v));
                    if (primary != null && primary.parent() instanceof T pp)
                        x += pp.methodOffset;
                }
                ps.print(x + ": ");
                Value.Print(v, ps);
                ps.println();
            }
        }
        ps.print("}");
    }
}
