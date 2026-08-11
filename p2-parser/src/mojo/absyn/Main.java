/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn;

import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import java.nio.file.Paths;
import mojo.misc.Error;
import mojo.MojoLexer;
import mojo.MojoParser;
import mojo.AbsynVisitor;
import mojo.absyn.*;
import mojo.absyn.values.Value;

public abstract class Main {
    private static void usage() {
        String usage = "Usage: java mojo.Main filename";
        System.err.println(usage);
        System.exit(1);
    }
    public static void main (String[] args) {
        if (args.length != 1) usage();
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
            Value.Print(unit, 0, System.out);
        } catch (java.io.IOException e) {
            System.err.println(e.getMessage());
            e.printStackTrace();
            System.exit(-1);
        } finally {
            System.err.flush();
        }
    }

}
