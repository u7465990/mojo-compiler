package mojo;

import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.List;
import java.util.LinkedList;

import mojo.absyn.*;
import mojo.absyn.builtinTypes.Char;
import mojo.absyn.exprs.*;
import mojo.absyn.stmts.*;
import mojo.absyn.types.*;
import mojo.absyn.values.*;
import mojo.absyn.values.Module;
import mojo.misc.*;
import mojo.MojoParser.*;

public class AbsynVisitor extends MojoParserBaseVisitor<Node.T> {

    // ---------- Unit ----------
    public Module.T visitUnit(UnitContext c, String name) {
        var decls = new LinkedList<Value.T>();
        for (var d : c.decl()) visitDecl(d, decls);
        BlockStmt.T block = c.block() != null ? visitBlock(c.block()) : null;
        return Module.New(name, decls, block);
    }

    private void visitDecl(DeclContext c, List<Value.T> decls) {
        for (var d : c.constDecl()) visitConstDecl(d, decls);
        for (var d : c.typeDecl()) visitTypeDecl(d, decls);
        for (var d : c.varDecl()) visitVarDecl(d, decls);
        if (c.procDecl() != null) visitProcDecl(c.procDecl(), decls);
    }

    private void visitConstDecl(ConstDeclContext c, List<Value.T> decls) {
        if (c == null) return;
        var id = c.ID().getSymbol();
        var type = c.type() != null ? visitType(c.type()) : null;
        var expr = visitConstExpr(c.constExpr());
        var decl = Const.New(id, type, expr);
        decls.add(decl);
    }

    private void visitTypeDecl(TypeDeclContext c, List<Value.T> decls) {
        if (c == null) return;
        var id = c.ID().getSymbol();
        var type = visitType(c.type());
        var decl = Tipe.New(id, type);
        decls.add(decl);
    }

    private void visitVarDecl(VarDeclContext c, List<Value.T> decls) {
        if (c == null) return;
        var ids = c.idList().ID();
        var type = c.type() != null ? visitType(c.type()) : null;
        var expr = c.expr() != null ? visitExpr(c.expr()) : null;
        for (var idNode : ids) {
            var idToken = idNode.getSymbol();
            var decl = Variable.New(idToken, type, expr);
            decls.add(decl);
        }
    }

    private void visitProcDecl(ProcDeclContext c, List<Value.T> decls) {
        if (c == null) return;
        var id = c.ID().getSymbol();
        var sig = visitSignature(c.signature());
        var block = c.block() != null ? visitBlock(c.block()) : null;
        var decl = Procedure.New(id, sig, block);
        decls.add(decl);
    }

    // ---------- Signature (returns Type.T, specifically ProcType.T) ----------
    public Type.T visitSignature(SignatureContext c) {
        if (c == null) return null;
        var params = new LinkedList<Value.T>();
        var formals = c.formals();
        if (formals != null && formals.formal() != null) {
            for (var f : formals.formal()) {
                var formalList = convertFormal(f);
                params.addAll(formalList);
            }
        }
        var returnType = c.type() != null ? visitType(c.type()) : null;
        return ProcType.New(c.getStart(), params, returnType);
    }

    private List<Value.T> convertFormal(FormalContext c) {
        var result = new LinkedList<Value.T>();
        if (c == null) return result;
        var type = visitType(c.type());
        var ids = c.idList().ID();
        for (var idNode : ids) {
            var formal = Formal.New(idNode.getSymbol(), Formal.Mode.VALUE, type);
            result.add(formal);
        }
        return result;
    }

    // ---------- Block ----------
    public BlockStmt.T visitBlockStmt(BlockStmtContext c) {
        if (c == null) return null;
        return visitBlock(c.block());
    }

    public BlockStmt.T visitBlock(BlockContext c) {
        if (c == null) return null;
        var decls = new LinkedList<Value.T>();
        var stmts = new LinkedList<Stmt.T>();
        for (var d : c.decl()) {
            visitDecl(d, decls);
        }
        for (var s : c.stmt()) {
            var stmt = visitStmt(s);
            if (stmt != null) stmts.add(stmt);
        }
        return BlockStmt.New(c.getStart(), decls, stmts);
    }

    // ---------- Stmt ----------
    public Stmt.T visitAssignStmt(AssignStmtContext c) {
        if (c == null) return null;
        var assignSt = c.assignSt();
        var exprs = assignSt.expr();
        var lhs = visitExpr(exprs.get(0));
        var rhs = visitExpr(exprs.get(1));
        // Get the '=' token from assignSt's children
        Token eqToken = ((TerminalNode) assignSt.getChild(1)).getSymbol();
        return AssignStmt.New(eqToken, lhs, rhs);
    }

    public Stmt.T visitCallStmt(CallStmtContext c) {
        if (c == null) return null;
        var callSt = c.callSt();
        var expr = visitExpr(callSt.expr());
        var actuals = new LinkedList<Expr.T>();
        if (callSt.actual() != null) {
            for (var a : callSt.actual()) {
                if (a.type() != null) {
                    actuals.add(TypeExpr.New(visitType(a.type())));
                } else {
                    actuals.add(visitExpr(a.expr()));
                }
            }
        }
        var lparen = callSt.LPAREN().getSymbol();
        var callExpr = CallExpr.New(lparen, expr, actuals);

        boolean isCallable = false;
        Class<?> enclosing = expr.getClass().getEnclosingClass();
        if (enclosing == NamedExpr.class || enclosing == QualifyExpr.class) {
            isCallable = true;
        }
        if (!isCallable) {
            mojo.misc.Error.Msg(lparen, "expression is not a statement");
        }

        return CallStmt.New(c.getStart(), callExpr);
    }



    public Stmt.T visitBreakStmt(BreakStmtContext c) {
        if (c == null) return null;
        return BreakStmt.New(c.getStart());
    }

    public Stmt.T visitForStmt(ForStmtContext c) {
        if (c == null) return null;
        var forSt = c.forSt();
        var id = forSt.ID().getSymbol();
        var exprs = forSt.expr();
        var start = visitExpr(exprs.get(0));
        var end = visitExpr(exprs.get(1));
        var by = exprs.size() > 2 ? visitExpr(exprs.get(2)) : null;
        var stmt = visitStmt(forSt.stmt());
        return ForStmt.New(c.getStart(), id, start, end, by, stmt);
    }

    public Stmt.T visitIfStmt(IfStmtContext c) {
        if (c == null) return null;
        var ifSt = c.ifSt();
        var cond = visitExpr(ifSt.expr());
        var stmts = ifSt.stmt();
        var thenStmt = visitStmt(stmts.get(0));
        var elseStmt = stmts.size() > 1 ? visitStmt(stmts.get(1)) : null;
        return IfStmt.New(c.getStart(), cond, thenStmt, elseStmt);
    }

    public Stmt.T visitLoopStmt(LoopStmtContext c) {
        if (c == null) return null;
        var loopSt = c.loopSt();
        var exprs = loopSt.expr(); // List<ExprContext>
        Expr.T whileExpr = null;
        Expr.T untilExpr = null;
        int exprIndex = 0;
        if (loopSt.WHILE() != null) {
            whileExpr = visitExpr(exprs.get(exprIndex++));
        }
        if (loopSt.UNTIL() != null) {
            untilExpr = visitExpr(exprs.get(exprIndex));
        }
        var stmt = visitStmt(loopSt.stmt());
        Token loopToken = loopSt.LOOP().getSymbol();
        return LoopStmt.New(loopToken, whileExpr, stmt, untilExpr);
    }

    public Stmt.T visitReturnStmt(ReturnStmtContext c) {
        if (c == null) return null;
        var returnSt = c.returnSt();
        var expr = returnSt.expr() != null ? visitExpr(returnSt.expr()) : null;
        return ReturnStmt.New(c.getStart(), expr);
    }

    public Stmt.T visitStmt(StmtContext ctx) {
        if (ctx == null) return null;
        return switch(ctx) {
            case BlockStmtContext c -> visitBlockStmt(c);
            case AssignStmtContext c -> visitAssignStmt(c);
            case CallStmtContext c -> visitCallStmt(c);
            case BreakStmtContext c -> visitBreakStmt(c);
            case ForStmtContext c -> visitForStmt(c);
            case IfStmtContext c -> visitIfStmt(c);
            case LoopStmtContext c -> visitLoopStmt(c);
            case ReturnStmtContext c -> visitReturnStmt(c);
            default -> null;
        };
    }

    // ---------- Type ----------
    public Type.T visitType(TypeContext ctx) {
        if (ctx == null) return null;
        if (ctx instanceof NamedTypeContext) {
            return visitNamedType((NamedTypeContext) ctx);
        }
        if (ctx instanceof ArrayTypeAltContext) {
            return visitArrayTypeAlt((ArrayTypeAltContext) ctx);
        }
        if (ctx instanceof ObjectTypeAltContext) {
            return visitObjectTypeAlt((ObjectTypeAltContext) ctx);
        }
        if (ctx instanceof ProcTypeAltContext) {
            return visitProcTypeAlt((ProcTypeAltContext) ctx);
        }
        if (ctx instanceof RefTypeAltContext) {
            return visitRefTypeAlt((RefTypeAltContext) ctx);
        }
        if (ctx instanceof ParenTypeContext) {
            return visitType(((ParenTypeContext) ctx).type());
        }
        return null;
    }

    public Type.T visitNamedType(NamedTypeContext c) {
        if (c == null) return null;
        return visitTypeName(c.typeName());
    }

    public Type.T visitArrayTypeAlt(ArrayTypeAltContext c) {
        if (c == null) return null;
        var elemType = visitType(c.arrayType().type());
        return ArrayType.New(c.getStart(), null, elemType);
    }

    public Type.T visitObjectTypeAlt(ObjectTypeAltContext c) {
        if (c == null) return null;
        ObjectTypeContext objCtx = c.objectType();
        Type.T baseType = null;
        TypeNameContext baseTypeCtx = objCtx.typeName();
        if (baseTypeCtx != null) {
            baseType = visitTypeName(baseTypeCtx);
        }
        List<MembersContext> membersList = objCtx.members();
        var fields = new LinkedList<Value.T>();
        var methods = new LinkedList<Value.T>();
        var overrides = new LinkedList<Value.T>();

        for (var membersCtx : membersList) {
            if (membersCtx != null) {
                for (var m : membersCtx.member()) {
                    if (m.field() != null) {
                        var fieldCtx = m.field();
                        var type = visitType(fieldCtx.type());
                        for (var idNode : fieldCtx.idList().ID()) {
                            var field = Field.New(idNode.getSymbol(), null, type);
                            fields.add(field);
                        }
                    } else if (m.method() != null) {
                        var method = visitMethod(m.method());
                        if (method != null) methods.add(method);
                    } else if (m.override() != null) {
                        var override = visitOverride(m.override());
                        if (override != null) methods.add(override);
                    }
                }
            }
        }
        Token objectToken = objCtx.OBJECT(0).getSymbol();
        return ObjectType.New(objectToken, baseType, fields, methods, overrides);
    }

    public Type.T visitProcTypeAlt(ProcTypeAltContext c) {
        if (c == null) return null;
        return visitSignature(c.procType().signature());
    }

    public Type.T visitRefTypeAlt(RefTypeAltContext c) {
        if (c == null) return null;
        var refType = visitType(c.refType().type());
        return RefType.New(c.getStart(), refType);
    }

    // ---------- TypeName ----------
    public Type.T visitTypeName(TypeNameContext c) {
        if (c == null) return null;
        var id = c.ID().getSymbol();
        return NamedType.New(id);
    }

    // ---------- Member ----------
    public Value.T visitMember(MemberContext c) {
        if (c == null) return null;
        if (c.field() != null) {
            return visitField(c.field());
        } else if (c.method() != null) {
            return visitMethod(c.method());
        } else if (c.override() != null) {
            return visitOverride(c.override());
        }
        return null;
    }

    public Value.T visitField(FieldContext c) {
        if (c == null) return null;
        var ids = c.idList().ID();
        if (ids.isEmpty()) return null;
        var id = ids.get(0).getSymbol();
        var type = visitType(c.type());
        return Field.New(id, null, type);
    }

    public Value.T visitMethod(MethodContext c) {
        if (c == null) return null;
        var id = c.ID().getSymbol();
        var sig = visitSignature(c.signature());
        var expr = c.constExpr() != null ? visitConstExpr(c.constExpr()) : null;
        return Method.New(id, null, sig, expr);
    }

    public Value.T visitOverride(OverrideContext c) {
        if (c == null) return null;
        var id = c.ID().getSymbol();
        var expr = visitConstExpr(c.constExpr());
        return Method.New(id, null, null, expr);
    }

    // ---------- Expr ----------
    public Expr.T visitExpr(ExprContext ctx) {
        if (ctx == null) return null;
        return visitE0(ctx.e0());
    }

    public Expr.T visitE0(E0Context c) {
        if (c == null) return null;
        var e1s = c.e1();
        var left = visitE1(e1s.get(0));
        for (int i = 1; i < e1s.size(); i++) {
            var right = visitE1(e1s.get(i));
            var token = (org.antlr.v4.runtime.tree.TerminalNode) c.getChild(i*2-1);
            left = OrExpr.New(token.getSymbol(), left, right);
        }
        return left;
    }

    public Expr.T visitE1(E1Context c) {
        if (c == null) return null;
        var e2s = c.e2();
        var left = visitE2(e2s.get(0));
        for (int i = 1; i < e2s.size(); i++) {
            var right = visitE2(e2s.get(i));
            var token = (org.antlr.v4.runtime.tree.TerminalNode) c.getChild(i*2-1);
            left = AndExpr.New(token.getSymbol(), left, right);
        }
        return left;
    }

    public Expr.T visitE2(E2Context c) {
        if (c == null) return null;
        var e3s = c.e3();
        var left = visitE3(e3s.get(0));
        for (int i = 1; i < e3s.size(); i++) {
            var op = c.eqop(i-1).getStart();
            var right = visitE3(e3s.get(i));
            left = EqualExpr.New(op, getOp(op), left, right);
        }
        return left;
    }

    public Expr.T visitE3(E3Context c) {
        if (c == null) return null;
        var e4s = c.e4();
        var left = visitE4(e4s.get(0));
        for (int i = 1; i < e4s.size(); i++) {
            var op = c.relop(i-1).getStart();
            var right = visitE4(e4s.get(i));
            left = CompareExpr.New(op, getOp(op), left, right);
        }
        return left;
    }

    public Expr.T visitE4(E4Context c) {
        if (c == null) return null;
        var e5s = c.e5();
        var left = visitE5(e5s.get(0));
        for (int i = 1; i < e5s.size(); i++) {
            var op = c.addop(i-1).getStart();
            var right = visitE5(e5s.get(i));
            left = (op.getText().equals("+")) ?
                AddExpr.New(op, left, right) :
                SubtractExpr.New(op, left, right);
        }
        return left;
    }

    public Expr.T visitE5(E5Context c) {
        if (c == null) return null;
        var e6s = c.e6();
        var left = visitE6(e6s.get(0));
        for (int i = 1; i < e6s.size(); i++) {
            var op = c.mulop(i-1).getStart();
            var right = visitE6(e6s.get(i));
            var opText = op.getText();
            left = opText.equals("*") ? MultiplyExpr.New(op, left, right) :
                   opText.equals("/") ? DivExpr.New(op, left, right) :
                   ModExpr.New(op, left, right);
        }
        return left;
    }

    public Expr.T visitE6(E6Context c) {
        if (c == null) return null;
        var expr = visitE7(c.e7());
        var unops = c.unop();
        for (int i = unops.size() - 1; i >= 0; i--) {
            var op = unops.get(i).getStart();
            var opText = op.getText();
            expr = opText.equals("+") ? PlusExpr.New(op, expr) :
                   opText.equals("-") ? NegateExpr.New(op, expr) :
                   opText.equals("!") ? NotExpr.New(op, expr) :
                   AdrExpr.New(op, expr);
        }
        return expr;
    }

    public Expr.T visitE7(E7Context c) {
        if (c == null) return null;
        var expr = visitE8(c.e8());
        for (var sel : c.selector()) {
            expr = visitSelector(sel, expr);
        }
        return expr;
    }

    public Expr.T visitE8(E8Context c) {
        if (c == null) return null;
        if (c instanceof NamedExprContext) {
            var nc = (NamedExprContext) c;
            return NamedExpr.New(nc.ID().getSymbol());
        } else if (c instanceof NumExprContext) {
            var nc = (NumExprContext) c;
            var text = nc.NUMBER().getText();
            long value = parseNumber(text);
            int intValue = (int) value; 
            return IntExpr.New(nc.NUMBER().getSymbol(), TInt.FromInt(intValue));

        } else if (c instanceof CharExprContext) {
            var cc = (CharExprContext) c;
            var text = cc.CHAR().getText();
            int code = parseCharLiteral(text);
            return EnumExpr.New(cc.CHAR().getSymbol(), Char.T, TInt.FromInt(code));

        } else if (c instanceof TextExprContext) {
            var tc = (TextExprContext) c;
            var raw = tc.TEXT().getSymbol().getText();
            String decoded = parseStringLiteral(raw);
            return TextExpr.New(tc.TEXT().getSymbol(), decoded);

        } else if (c instanceof ParenExprContext) {
            var pc = (ParenExprContext) c;
            return visitExpr(pc.expr());
        }
        return null;
    }
    private String parseStringLiteral(String text) {
        if (text.length() < 2) return "";
        String content = text.substring(1, text.length() - 1);
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < content.length()) {
            char c = content.charAt(i);
            if (c == '\\') {
                i++;
                if (i >= content.length()) break;
                char esc = content.charAt(i);
                switch (esc) {
                    case 'a': sb.append((char)7); i++; break;
                    case 'b': sb.append((char)8); i++; break;
                    case 'f': sb.append((char)12); i++; break;
                    case 'n': sb.append((char)10); i++; break;
                    case 'r': sb.append((char)13); i++; break;
                    case 't': sb.append((char)9); i++; break;
                    case 'v': sb.append((char)11); i++; break;
                    case '\\': sb.append('\\'); i++; break;
                    case '\'': sb.append('\''); i++; break;
                    case '\"': sb.append('\"'); i++; break;
                    case '0': case '1': case '2': case '3':
                    case '4': case '5': case '6': case '7':
                        int val = 0;
                        int j = i;
                        while (j < content.length() && j - i < 3 && content.charAt(j) >= '0' && content.charAt(j) <= '7') {
                            val = val * 8 + (content.charAt(j) - '0');
                            j++;
                        }
                        sb.append((char)val);
                        i = j;
                        break;
                    case 'x':
                        i++; 
                        if (i + 2 <= content.length()) {
                            String hex = content.substring(i, i+2);
                            int code = Integer.parseInt(hex, 16);
                            sb.append((char)code);
                            i += 2;
                        } else {
                            i += 2;
                        }
                        break;
                    case 'u':
                        i++; 
                        if (i + 4 <= content.length()) {
                            String hex = content.substring(i, i+4);
                            int code = Integer.parseInt(hex, 16);
                            sb.append(Character.toChars(code));
                            i += 4;
                        } else {
                            i += 4;
                        }
                        break;
                    case 'U':
                        i++; 
                        if (i + 6 <= content.length()) {
                            String hex = content.substring(i, i+6);
                            int code = Integer.parseInt(hex, 16);
                            sb.append(Character.toChars(code));
                            i += 6;
                        } else {
                            i += 6;
                        }
                        break;
                    default:
                        sb.append('\\').append(esc);
                        i++;
                        break;
                }
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }
    private long parseNumber(String text) {
        int underscoreIndex = text.indexOf('_');
        if (underscoreIndex == -1) {
            return Long.parseLong(text);
        } else {
            String baseStr = text.substring(0, underscoreIndex);
            String digits = text.substring(underscoreIndex + 1);
            int base = Integer.parseInt(baseStr);
            return Long.parseLong(digits, base);
        }
    }

    private int parseCharLiteral(String text) {
        if (text.length() < 2) return 0;
        String content = text.substring(1, text.length() - 1); 
        if (content.isEmpty()) return 0;
        if (content.charAt(0) == '\\') {
            if (content.length() < 2) return 0;
            char esc = content.charAt(1);
            switch (esc) {
                case 'a': return 7;
                case 'b': return 8;
                case 'f': return 12;
                case 'n': return 10;
                case 'r': return 13;
                case 't': return 9;
                case 'v': return 11;
                case '\\': return 92;
                case '\'': return 39;
                case '\"': return 34;
                case '0': case '1': case '2': case '3': 
                    int val = 0;
                    int i = 1;
                    while (i < content.length() && content.charAt(i) >= '0' && content.charAt(i) <= '7') {
                        val = val * 8 + (content.charAt(i) - '0');
                        i++;
                    }
                    return val;
                case 'x': // \xhh
                    if (content.length() < 4) return 0;
                    String hex = content.substring(2, 4);
                    return Integer.parseInt(hex, 16);
                case 'u': 
                    if (content.length() < 6) return 0;
                    hex = content.substring(2, 6);
                    return Integer.parseInt(hex, 16);
                case 'U': // \Uhhhhhh
                    if (content.length() < 8) return 0;
                    hex = content.substring(2, 8);
                    return Integer.parseInt(hex, 16);
                default: return 0;
            }
        } else {
            
            return content.codePointAt(0);
        }
    }

    // ---------- Selector ----------
    public Expr.T visitSelector(SelectorContext c, Expr.T base) {
        if (c == null) return base;
        if (c instanceof DerefSelectorContext) {
            return DerefExpr.New(c.getStart(), base);
        } else if (c instanceof MemberSelectorContext) {
            var msc = (MemberSelectorContext) c;
            return QualifyExpr.New(c.getStart(), base, msc.ID().getSymbol());
        } else if (c instanceof IndexSelectorContext) {
            var isc = (IndexSelectorContext) c;
            return SubscriptExpr.New(c.getStart(), base, visitExpr(isc.expr()));
        } else if (c instanceof CallSelectorContext) {
            var csc = (CallSelectorContext) c;
            var args = new LinkedList<Expr.T>();
            if (csc.actual() != null) {
                for (var a : csc.actual()) {
                    if (a.type() != null) {
                        args.add(TypeExpr.New(visitType(a.type())));
                    } else {
                        args.add(visitExpr(a.expr()));
                    }
                }
            }
            return CallExpr.New(c.getStart(), base, args);
        }
        return base;
    }

    // ---------- ConstExpr ----------
    public Expr.T visitConstExpr(ConstExprContext c) {
        if (c == null) return null;
        return visitExpr(c.expr());
    }

    // ---------- Helper for operator token to Op enum ----------
    private Expr.Op getOp(Token t) {
        var text = t.getText();
        return switch(text) {
            case "==" -> Expr.Op.EQ;
            case "!=" -> Expr.Op.NE;
            case "<" -> Expr.Op.LT;
            case "<=" -> Expr.Op.LE;
            case ">" -> Expr.Op.GT;
            case ">=" -> Expr.Op.GE;
            default -> Expr.Op.EQ;
        };
    }
}