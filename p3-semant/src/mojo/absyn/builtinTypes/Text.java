/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.builtinTypes;

import mojo.absyn.types.RefType;

public abstract class Text extends RefType {
    // opaque ref type: implementation is ref array of byte
    public static final RefType.T T = New("Text", null);
}
