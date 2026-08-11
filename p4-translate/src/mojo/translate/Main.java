/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate;

import java.io.PrintWriter;
import java.util.LinkedList;

import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import java.nio.file.Paths;
import mojo.misc.Error;
import mojo.MojoLexer;
import mojo.MojoParser;
import mojo.AbsynVisitor;
import mojo.absyn.*;
import Translate.Frag;
import Translate.Frame;
import mojo.misc.Target;
import mojo.translate.builtinOps.BuiltinOps;
import mojo.translate.builtinTypes.BuiltinTypes;
import mojo.translate.values.Module;
import mojo.translate.values.Value;

public abstract class Main extends mojo.semant.Main {
    private static void usage() {
        throw new java.lang.Error("Usage: java mojo.Translate "
            + "[ -target= Mips|PPCDarwin|PPCLinux|x64|interp ] <source>.mj");
    }

    public static void main(String[] args) {
        BuiltinTypes.Initialize();
        BuiltinOps.Initialize();
        if (args.length < 1) usage();
        boolean main = false, trace = false;
        Frame target = new x64.Frame("");
        if (args.length > 1)
            for (String arg : args) {
                if (arg.equals("-main"))
                    main = true;
                else if (arg.equals("-trace"))
                    trace = true;
                else if (arg.equals("-target=interp"))
                    target = new interp.Frame();
                else if (arg.startsWith("-"))
                    usage();
            }
        switch (target.wordSize) {
        case Integer.BYTES -> {
            Target.Int = Target.Int32;
            Target.Word = Target.Word32;
            Target.Addr = Target.Addr32;
        }
        case Long.BYTES -> {
            Target.Int = Target.Int64;
            Target.Word = Target.Word64;
            Target.Addr = Target.Addr64;
        }
        default -> {
            System.err.println("unimplemented word size");
            return;
        }
        }

        try {
            var path = Paths.get(args[args.length - 1]);
            var input = CharStreams.fromPath(path);
            var lexer = new MojoLexer(input);
            var tokens = new CommonTokenStream(lexer);
            var parser = new MojoParser(tokens);
            var tree = parser.unit();
            if (parser.getNumberOfSyntaxErrors() > 0) return;
            if (Error.nErrors() > 0) return;
            var visitor = new AbsynVisitor();
            var unitName = path.getFileName().toString();
            if (unitName.contains("."))
                unitName = unitName.substring(0, unitName.lastIndexOf("."));
            var unit = visitor.visitUnit(tree, unitName);
            if (Error.nErrors() > 0) return;
            Value.TypeCheck(unit);
            if (Error.nErrors() > 0) return;
            Module.frags = new LinkedList<>();
            Module.Compile(unit, target, main);
            if (Error.nErrors() > 0) return;
            if (main && target instanceof interp.Frame t) {
                interp.Interpreter i = new interp.Interpreter(t.dataLayout(), Module.frags, trace);
                Frag.Proc proc = null;
                for (Frag f: Module.frags)
                    if (f instanceof Frag.Proc p
                        && p.frame.name.toString().equals("main"))
                        proc = p;
                assert proc != null;
                System.exit(i.run(proc));
            } else {
                PrintWriter out = new PrintWriter(System.out);
                for (Frag f : Module.frags) {
                    out.println(f);
                    out.flush();
                }
            }
        } catch (java.io.IOException e) {
            System.err.println(e.getMessage());
            e.printStackTrace();
            System.exit(-1);
        } finally {
            System.out.flush();
            System.err.flush();
        }
    }
}
