/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.types;


import Translate.Frag;
import Translate.Temp;
import Translate.Temp.Label;
import java.util.Arrays;
import mojo.misc.Target;
import mojo.translate.builtinTypes.Root;
import mojo.translate.Tree;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.values.Field;
import mojo.translate.values.Method;
import mojo.translate.values.Module;
import mojo.translate.values.Procedure;
import mojo.translate.values.Value;

public abstract class ObjectType extends mojo.semant.types.ObjectType {
    private static void Compile(T t) {
        Type.Compile(t.parent);
        GetOffsets(t);
        GenFields(t);
        GenMethods(t);
        GenOverrides(t);
        GenMethodList(t);
    }

    private static void GenFields(T t) {
        for (var v : t.fields) {
            var f = Field.Split(v);
            Type.Compile(f.type());
        }
    }

    private static void GenMethods(T t) {
        for (var v : t.methods) {
            var m = Method.Split(v);
            Type.Compile(m.signature());
        }
    }

    private static void GenOverrides(T t) {
        for (var v : t.overrides) {
            var m = Method.Split(v);
            Type.Compile(m.signature());
        }
    }

    private static void GenMethodList(T t) {
        var r = TypeFP.GetRep(t);
        if (r != t) return; // defer to rep

        var n = t.methodOffset;
        if (n < 0) return;
        Label[] defaults = new Label[(n + t.methodSize) / Target.Addr.bytes()];
        DoMethodList(t, defaults);
        String vtable = Procedure.vtable(Temp.getLabel(Type.Name(t)),
                                         Arrays.asList(defaults));
        Module.frags.add(new Frag.Data(vtable));
    }

    private static void DoMethodList(T t, Label[] defaults) {
        // TODO: Fill in method defaults (first calling recursively
        // for super type making sure to terminate recursion
        // appropriately), by iterating over t's method scope.  Use
        // PrimaryMethodDeclaration (from semant, see p3-semant) to
        // determine method offsets.  Use
        // Temp.getLabel(Value.GlobalName(m.value)) for each default
        // method m. If default is null use Module.badPtrProc.name.
        T parent = Super(t);
        if (parent != null) {
            DoMethodList(parent, defaults);
        }

        for (var v : t.methods) {
            var m = Method.Split(v);
            int idx = (ObjectType.MethodOffset(m.parent()) + m.offset()) / Target.Addr.bytes();
            if (idx >= 0 && idx < defaults.length) {
                Label label = null;
                try {
                    java.lang.reflect.Field valueField = v.getClass().getDeclaredField("value");
                    valueField.setAccessible(true);
                    Object proc = valueField.get(v);
                    if (proc != null) {
                        label = Temp.getLabel(Value.GlobalName((mojo.absyn.values.Value.T) proc, true, true));
                    }
                } catch (NoSuchFieldException | IllegalAccessException e) {
                    // fall back to badPtrProc
                }
                defaults[idx] = (label != null) ? label : Module.badPtrProc.name;
            }
        }

        for (var v : t.overrides) {
            var m = Method.Split(v);
            int idx = (ObjectType.MethodOffset(m.parent()) + m.offset()) / Target.Addr.bytes();
            if (idx >= 0 && idx < defaults.length) {
                Label label = null;
                try {
                    java.lang.reflect.Field valueField = v.getClass().getDeclaredField("value");
                    valueField.setAccessible(true);
                    Object proc = valueField.get(v);
                    if (proc != null) {
                        label = Temp.getLabel(Value.GlobalName((mojo.absyn.values.Value.T) proc, true, true));
                    }
                } catch (NoSuchFieldException | IllegalAccessException e) {
                    // fall back to badPtrProc
                }
                defaults[idx] = (label != null) ? label : Module.badPtrProc.name;
            }
        }

        for (int i = 0; i < defaults.length; i++) {
            if (defaults[i] == null) {
                defaults[i] = Module.badPtrProc.name;
            }
        }

    }        

    private static Tree.Stm GenInit(T t, Tree.Exp lvalue, boolean zeroed) {
        assert t != null;
        if (zeroed) return null;
        return MOVE(lvalue, CONST(0));
    }

    public static Tree.Stm GenInitProc(Type.T t, Temp ref) {
        if (!(t instanceof T p)) return null;
        Tree.Stm stm = null;
        while (p != null) {
            var x = FieldOffset(p);
            for (var v: p.fields) {
                var f = Field.Split(v);
                stm = SEQ(stm,
                          Type.InitValue(f.type(),
                                         MEM(TEMP(ref),
                                             CONST(x + (long)f.offset())),
                                         true));
            }
            p = Super(p);
        }
        return stm;
    }

    private static int hash(T p) {
        var hash = 0;
        if (p.parent != null)
            hash = Type.Hash(p.parent) * 37;
        var n = 0;
        for (var v: p.fieldScope) {
            hash = hash * 23 + v.name.hashCode();
            hash = hash * 23 + n++;
        }
        for (var v: p.methodScope) {
            hash = hash * 23 + v.name.hashCode();
            hash = hash * 23 + 617;
        }
        return hash;
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        if (Type.IsEqual(p, Root.T, null)) {
            x.tag = "$objectref";
            x.nodes = new Type.T[0];
        } else {
            x.buf.append("OBJECT");

            /* count the children */
            var n = 1; /* for supertype */
            for (var v: p.fieldScope) n += Value.AddFPTag(v, x);
            var first = true;
            for (var v: p.methodScope) {
                if (first) {
                    first = false;
                    x.buf.append(" METHODS");
                }
                n += Value.AddFPTag(v, x);
            }

            /* add the children */
            x.nodes = new Type.T[n];
            x.nodes[0] = p.parent;
            n = 1;
            for (var v: p.fieldScope) n = Value.AddFPEdges(v, x, n);
            for (var v: p.methodScope) n = Value.AddFPEdges(v, x, n);
        }
    }

    static {
        Type.Methods(T.class,
                     t -> Compile((T)t),
                     (t,e,z) -> GenInit((T)t,e,z),
                     t -> hash((T)t),
                     (t,info) -> FPrint((T)t,info));
    }
}
