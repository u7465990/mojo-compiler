/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.misc;

/*
  This interface provides simulations of unsigned integer operations.
*/

import java.math.BigInteger;

public abstract class TWord {
    public static TInt.T Max8  = new TInt.T((byte)0xFF);
    public static TInt.T Max16 = new TInt.T((byte)0xFF, (byte)0xFF);
    public static TInt.T Max32 = new TInt.T((byte)0xFF, (byte)0xFF, (byte)0xFF, (byte)0xFF);
    public static TInt.T Max64 = new TInt.T((byte)0xFF, (byte)0xFF, (byte)0xFF, (byte)0xFF,
                                            (byte)0xFF, (byte)0xFF, (byte)0xFF, (byte)0xFF);

    public static TInt.T New(String s, int base) { return new TInt.T(s, base); }

    public static TInt.T And(TInt.T a, TInt.T b) { return  new TInt.T(a.value.and(b.value)); }
    public static TInt.T Or (TInt.T a, TInt.T b) { return  new TInt.T(a.value.or(b.value)); }
    public static TInt.T Xor(TInt.T a, TInt.T b) { return  new TInt.T(a.value.or(b.value)); }
    public static TInt.T Not(TInt.T a) { return new TInt.T(a.value.not()); }

    public static TInt.T LeftShift(TInt.T a, int n) { return new TInt.T(a.value.shiftLeft(n)); }
    public static TInt.T RightShift(TInt.T a, int n) { return new TInt.T(a.value.shiftRight(n)); }

    // truncates to the low-order 'n' bytes of 'a'.
    public static TInt.T Truncate(TInt.T a, int n) {
        var val = a.value;
        var bits = n * Byte.SIZE;
        var max = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE);
        return new TInt.T(val.and(max));
    }
}
