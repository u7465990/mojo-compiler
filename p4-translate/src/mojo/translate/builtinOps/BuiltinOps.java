/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.builtinOps;

public abstract class BuiltinOps extends mojo.semant.builtinOps.BuiltinOps {
    public static void Initialize() {
        tryForName("First");
        tryForName("Last");
        tryForName("Ord");
        tryForName("Val");
        tryForName("New");
        tryForName("Number");
        tryForName("Loophole");
        tryForName("BitSize");
        tryForName("ByteSize");
    }
    private static final String P = BuiltinOps.class.getPackage().getName();
    private static void tryForName(String name) {
        try {
            Class.forName(P + "." + name);
        } catch (ClassNotFoundException e) {
            System.err.println(e.getMessage());
        }
    }
}
