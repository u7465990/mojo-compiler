/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package RegAlloc;

import Graph.Graph;
import Translate.Temp;
import java.util.*;

public abstract class InterferenceGraph extends Graph<Temp,Node> {
    public abstract List<Move> moves();
}
