/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.values;

import Translate.Frag;
import Translate.Frame;
import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import java.util.Collection;
import java.util.HashMap;
import mojo.misc.Error;
import mojo.misc.Scope;
import mojo.misc.Target;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.NAME;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.exprs.Expr;
import mojo.translate.stmts.AssignStmt;
import mojo.translate.stmts.Stmt;
import mojo.translate.types.ProcType;
import mojo.translate.types.Type;
import mojo.translate.types.TypeFP;

public abstract class Procedure extends mojo.semant.values.Procedure {
    static {
        Value.Methods(T.class,
                      (t,e) -> Load((T)t,e),
                      (t) -> Declarer((T)t),
                      (t) -> Value.NoInit((T)t),
                      (t) -> Value.NoInit((T)t),
                      (t) -> EmitDecl((T)t),
                      (t) -> EmitBody((T)t),
                      Value::Self,
                      (t,x) -> AddFPTag((T)t,x),
                      t -> FPType((T)t));
    }

    public static final int MARKER_OFFSET = 0;
    public static final int PROC_OFFSET = MARKER_OFFSET + Target.Word.bytes();
    public static final int LINK_OFFSET = PROC_OFFSET + Target.Word.bytes();
    public static final int CLOSURE_SIZE = LINK_OFFSET + Target.Word.bytes();

    private static Tree.Exp Load(T t, Expr.T e) {
        if (t.builtin)
            Error.ID(e.token, "builtin operation is not a procedure");
        t.used = true;
        Value.Declare(t);
        if (t.external) return currentFrame.external(t.extName);
        return NAME(Temp.getLabel(Value.GlobalName(t, true, true)));
    }

    protected static Frame currentFrame = null;
    private static final HashMap<T,Frame> frames = new HashMap<>();

    private static boolean Declarer(T t) {
        Type.Compile(t.sig);
        // try to compile the imported type first

        if (t.body == null) {
            // it's not a local procedure
            // it's an imported procedure
            ImportProc(t);
            return true;
        }

        var old = currentFrame;
        currentFrame = old.newFrame(Value.GlobalName(t, true, true),
                                    t.body.parent() != null,
                                    t.body.children() != null);
        assert frames.containsKey(t) == false;
        frames.put(t, currentFrame);
        Scope.T zz = Scope.Push(t.localScope);
        Scope.Enter(t.localScope, (Value.T v) -> Value.Declare(v));
        Scope.Pop(zz);
        currentFrame = old;
        return true;
    }

    public static Tree.Stm EmitReturn(T t, Expr.T rhs) {
        if (rhs == null) return null;
        var tlhs = ProcType.Result(t.sig);
        if (t.result == null)
            return AssignStmt.DoEmit(currentFrame.RV(), tlhs, rhs);
        var a = (Tree.Exp.MEM)Variable.LoadLValue(t.result);
        var r = new Temp();
        return SEQ(MOVE(TEMP(r), ADD(a.exp(), a.offset())),
                   AssignStmt.DoEmit(MEM(TEMP(r)), tlhs, rhs),
                   MOVE(currentFrame.RV(), TEMP(r)));
    }

    private static void EmitDecl(T t) {
        Value.Declare(t);
    }

    private static void EmitBody(T t) {
        var old = currentFrame;
        currentFrame = frames.get(t);
        var c = new Stmt.CompileContext(t, null, new Label());
        Tree.Stm stm = null;
        Scope.T zz = Scope.Push(t.localScope);
        Scope.Enter(t.localScope, (Value.T v) -> Value.Declare(v));
        for (var v: t.localScope) stm = SEQ(stm, Value.LangInit(v));
        for (var v: t.localScope) stm = SEQ(stm, Value.UserInit(v));
        stm = SEQ(stm, Stmt.Compile(t.block, c));
        stm = SEQ(stm, LABEL(c.returnLabel()));
        Scope.Exit(t.localScope);
        Scope.Pop(zz);
        Module.frags.add(new Frag.Proc(stm, currentFrame));
        currentFrame = old;
    }

    static void ImportProc(T t) {
        if (t.localScope != null) {
            Scope.T zz = Scope.Push(t.localScope);
            Scope.Enter(t.localScope, (Value.T v) -> Value.Declare(v));
            Scope.Pop(zz);
        } else {
            DeclareFormals(t);
        }
    }
    static void DeclareFormals(T p) {
        // declare types for each of the formals
        var formals = ProcType.Formals(p.sig);
        for (var v: formals)
            Formal.EmitDeclaration(v, true, true);
    }

    public static Tree.Exp LoadStaticLink(T t, Expr.T e) {
        if (t.builtin)
            Error.ID(e.token, "builtin operation is not a procedure");
        t.used = true;
        Value.Declare(t);
        if (IsNested(t)) return LoadStaticLink(frames.get(t));
        return CONST(0);
    }

    private static Tree.Exp LoadStaticLink(Frame callee) {
        // TODO
        Frame targetParent = callee.parent;
        if (targetParent == null) {
            return CONST(0);
        }
        Frame fp = currentFrame;
        Tree.Exp linkExpr = currentFrame.FP();   

        while (fp != targetParent) {
            if (fp.link() == null) {
                return linkExpr; 
            }
            linkExpr = fp.link().exp(linkExpr);
            fp = fp.parent;
        }
        return linkExpr;

    }

    protected static Tree.Exp exp(Frame.Access a) {
        var fp = currentFrame.FP();
        for (var frame = currentFrame; frame != a.frame(); frame = frame.parent)
            fp = frame.link().exp(fp);
        return a.exp(fp);
    }

    public static Tree.Exp.MEM allocTemp(int size) {
        return (Tree.Exp.MEM)currentFrame.allocLocal(size).exp(currentFrame.FP());
    }
    public static Tree.Exp external(String name) {
        return currentFrame.external(name);
    }
    public static Label badSub() {
        return currentFrame.badSub();
    }
    public static Label badPtr() {
        return currentFrame.badPtr();
    }
    public static String vtable(Label label, Collection<Label> methods) {
        return currentFrame.vtable(label, methods);
    }
    public static String record(Label label, int size) {
        return currentFrame.record(label, size);
    }
    public static Frame.Access allocLocal(int size) {
        return currentFrame.allocLocal(size);
    }
    public static Frame.Access allocLocal(Temp t) {
        return currentFrame.allocLocal(t);
    }
    public static Frame.Access allocFormal(int size) {
        return currentFrame.allocFormal(size);
    }
    public static Frame.Access allocFormal(Temp t) {
        return currentFrame.allocFormal(t);
    }


    static final HashMap<String,Label> strings = new HashMap<>();
    public static Label stringLabel(String s) {
        Label l = strings.get(s);
        if (l != null) return l;
        l = new Label();
        strings.put(s, l);
        Module.frags.add(new Frag.Data(currentFrame.string(l, s)));
        return l;
    }

    static final HashMap<String,Label> texts = new HashMap<>();
    public static Label textLabel(String s) {
        Label l = texts.get(s);
        if (l != null) return l;
        Label payload = stringLabel(s);
        int length = s.getBytes().length;
        length += 1;               // nul ('\0') terminated
        l = new Label();
        texts.put(s, l);
        Module.frags.add(new Frag.Data(currentFrame.dope(l, payload, length)));
        return l;
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        Value.FPStart(t, x, "PROCEDURE ", 0, true);
        return 1;
    }

    private static Type.Stripped.T FPType(T t) {
        // if (t.intf_peer != null) return t.intf_peer.sig;
        return Type.Strip(t.sig);
    }
}
