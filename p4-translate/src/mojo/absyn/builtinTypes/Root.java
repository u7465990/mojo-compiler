/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.builtinTypes;

import mojo.absyn.Node;
import mojo.absyn.types.ObjectType;

public abstract class Root extends ObjectType {
    public static final ObjectType.T T = New(Node.ID("Root"), null, null, null, null);
    { assert T.parent == null; }
}
