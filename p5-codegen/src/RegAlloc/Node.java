/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package RegAlloc;

import Translate.Temp;

public class Node {
    final Temp temp;
    Temp color;
    double spillCost = 0.0;
    Node(Temp t) {
        temp = t;
    }
    @Override
    public String toString() { return temp.toString(); }
    public boolean equals(Node n) { return temp == n.temp; }
}
