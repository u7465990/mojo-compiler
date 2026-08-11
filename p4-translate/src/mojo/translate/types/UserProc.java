/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.types;

import Translate.Temp;
import Translate.Temp.Label;
import java.util.LinkedList;
import mojo.translate.Tree;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.BEQ;
import static mojo.translate.Tree.CALL;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.exprs.CallExpr;
import mojo.translate.exprs.Expr;
import mojo.translate.exprs.QualifyExpr;
import mojo.translate.values.Formal;
import mojo.translate.values.Procedure;

public abstract class UserProc extends mojo.semant.types.UserProc {
    private static Tree.Exp Compile(CallExpr.T ce) {
        var proc = ce.proc;
        assert proc.checked;
        var type = Expr.TypeOf(proc);
        if (type == null) type = Type.Base(QualifyExpr.MethodType(proc));
        else type = Type.Base(type);
        assert type != null;

        // grab the formals list
        var formals = ProcType.Formals(type);

        Tree.Exp exp = Expr.Compile(proc);
        var v = IsProcedureLiteral(proc);
        Tree.Exp fp;
        if (v != null)
            fp = Procedure.LoadStaticLink(v, ce);
        else if (CouldBeClosure(proc)) {
            Label next = new Label(), skip = new Label();
            Temp t = new Temp(), l = new Temp();
            exp = ESEQ(SEQ(MOVE(TEMP(t), exp),
                           MOVE(TEMP(l), CONST(0)),
                           BEQ(MEM(TEMP(t), CONST(Procedure.MARKER_OFFSET)), CONST(-1), next, skip),
                           LABEL(next),
                           MOVE(TEMP(l), MEM(TEMP(t), CONST(Procedure.LINK_OFFSET))),
                           MOVE(TEMP(t), MEM(TEMP(t), CONST(Procedure.PROC_OFFSET))),
                           LABEL(skip)),
                       TEMP(t));
            fp = TEMP(l);
        } else {
            fp = CONST(0);
        }
        // pass the arguments
        LinkedList<Tree.Exp> args = new LinkedList<>();
        var passObject = QualifyExpr.PassObject(proc);
        if (passObject != null) args.add(passObject);
        int n = 0;
        for (var f : formals)
            args.add(Formal.EmitArg(f, ce.args[n++], ce.proc));
        var tResult = Type.Check(ProcType.Result(type));
        if (ProcType.LargeResult(tResult)) {
            var result = Procedure.allocTemp(ProcType.Result(type).bytes);
            args.add(ADD(result.exp(), result.offset()));
            return MEM(CALL(exp, fp, args), CONST(0), tResult);
        }
        return CALL(exp, fp, args);
    }

    public static final CallExpr.Methods Translate =
        new CallExpr.Methods(UserProc::Compile,
                             CallExpr::NoBranch);
}
