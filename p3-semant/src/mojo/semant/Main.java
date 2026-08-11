/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import java.nio.file.Paths;
import mojo.misc.Error;
import mojo.MojoLexer;
import mojo.MojoParser;
import mojo.AbsynVisitor;
import mojo.misc.Scope;
import mojo.semant.builtinOps.BuiltinOps;
import mojo.semant.builtinTypes.BuiltinTypes;
import mojo.semant.types.Type;
import mojo.semant.values.Value;

public class Main {
    private static void usage() {
        System.err.println("Usage: java mojo.Semant [-nominal] <source>.mj");
        System.exit(1);
    }

    public static void main(String[] args) {
        BuiltinTypes.Initialize();
        BuiltinOps.Initialize();
        if (args.length < 1) usage();
        if (args.length > 1)
            for (String arg : args) {
                if (arg.equals("-nominal")) {
                    Type.structural = false;
                } else usage();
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
            Scope.Print(System.out, unit.localScope, (Value.T v) -> Value.Print(v, System.out));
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
