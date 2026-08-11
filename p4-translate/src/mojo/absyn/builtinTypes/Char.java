/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.builtinTypes;

import mojo.absyn.Node;
import mojo.absyn.types.EnumType;

public abstract class Char extends EnumType {
    public static final EnumType.T T
        = New(Node.ID("char"), Character.MAX_CODE_POINT + 1, null);
}
