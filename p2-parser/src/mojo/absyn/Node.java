/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn;

import mojo.MojoLexer;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.CommonToken;

public abstract class Node {
    public static Token ID(String s) {
        return new CommonToken(MojoLexer.ID, s);
    }

    public static abstract class T {
        public final Token token;
        protected T(Token token) {
            this.token = token;
        }
    }
}
