/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.values;

import Translate.Frag;
import Translate.Frame;
import Translate.Temp.Label;
import java.util.LinkedList;
import java.util.List;
import mojo.misc.ProcBody;
import mojo.misc.Scope;
import mojo.translate.Tree;
import static mojo.translate.Tree.CALL;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.EXP;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.NAME;
import static mojo.translate.Tree.SEQ;
import mojo.translate.stmts.Stmt;
import mojo.translate.types.Type;
import mojo.translate.types.TypeFP;

public abstract class Module extends mojo.semant.values.Module {
    static {
        Value.Methods(T.class,
                      (t,e) -> Value.NoLoader((T)t,e),
                      (t) -> Value.Never((T)t),
                      (t) -> Value.NoInit((T)t),
                      (t) -> Value.NoInit((T)t),
                      (t) -> EmitDecl((T)t),
                      (t) -> EmitBody((T)t),
                      Value::Self,
                      (t,x) -> AddFPTag((T)t,x),
                      t -> FPType((T)t));
    }

    public static List<Frag> frags;
    public static Frame badPtrProc, badSubProc;

    private static Frame myFrame;
    public static void Compile(T t, Frame target, boolean main) {
        frags = new LinkedList<>();
        Procedure.currentFrame = target;
        badPtrProc = target.newFrame("badPtr");
        badSubProc = target.newFrame("badSub");

        var save = Switch(t);
        Scope.T zz = Scope.Push(t.localScope);
        Scope.Enter(t.localScope, (Value.T v) -> Value.Declare(v));
        // generate any internal procedures
        ProcBody.EmitAll((Value.T v) -> Value.EmitDecl(v),
                         (Value.T v) -> Value.EmitBody(v));
        // GenGlobalMap
        // GenLinkerInfo
        Scope.Exit(t.localScope);
        Scope.Pop(zz);

        if (main) {
            // generate code for main
            {
                Frame f = target.newFrame("main");
                f.isGlobal = true;
                Tree.Stm stm = EXP(CALL(NAME(myFrame.name)));
                stm = SEQ(stm, MOVE(myFrame.RV(), CONST(0)));
                frags.add(new Frag.Proc(stm, f));
            }
            {
                badPtrProc = target.newFrame("badPtr");
                Label msg = Procedure.stringLabel("Attempt to use a null pointer");
                Tree.Stm stm = SEQ(EXP(CALL(badPtrProc.external("puts"), NAME(msg))),
                                   EXP(CALL(badPtrProc.external("exit"), CONST(1))));
                frags.add(new Frag.Proc(stm, badPtrProc));
            }
            {
                badSubProc = target.newFrame("badSub");
                Label msg = Procedure.stringLabel("Subscript out of bounds");
                Tree.Stm stm = SEQ(EXP(CALL(badSubProc.external("puts"), NAME(msg))),
                                   EXP(CALL(badSubProc.external("exit"), CONST(1))));
                frags.add(new Frag.Proc(stm, badSubProc));
            }
        }
        Switch(save);
    }

    private static void EmitDecl(T t) {
        myFrame = Procedure.currentFrame.newFrame(t.name,
                                                  t.body.parent() != null,
                                                  t.body.children() != null);
        Procedure.currentFrame = myFrame;
    }

    private static void EmitBody(T t) {
        assert Procedure.currentFrame == myFrame;
        Tree.Stm stm = null;

        // generate my initialisation procedure
        for (var v: t.localScope) stm = SEQ(stm, Value.LangInit(v));
        for (var v: t.localScope) stm = SEQ(stm, Value.UserInit(v));

        // perform the main body
        stm = SEQ(stm, Stmt.Compile(t.block, new Stmt.CompileContext()));

        frags.add(new Frag.Proc(stm, myFrame));
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        var tag = t.isInterface ? "INTERFACE " : "MODULE ";
        Value.FPStart(t, x, tag, 0, true);
        return 0;
    }

    private static Type.Stripped.T FPType(T t) {
        assert t != null;
        return null;
    }
}
