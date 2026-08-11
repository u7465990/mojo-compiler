/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.misc;

/*
  This interface provides simulations of signed integer operations,
  at the maximum precision supported by any target.

  Unless otherwise specified, the arithmetic operations defined
  below return non-null if they succeed in producing a new value,
  otherwise they return FALSE.
*/

import java.math.BigInteger;

public abstract class TInt {
    public static class T {
        protected BigInteger value;
        protected T(BigInteger val) {
            value = val;
        }
        protected T(byte... val) {
            value = new BigInteger(val);
        }
        protected T(String val) {
            value = new BigInteger(val);
        }
        protected T(String val, int base) {
            value = new BigInteger(val, base);
        }
        protected T(long n) {
            value = BigInteger.valueOf(n);
        }
        @Override
        public String toString() { return value.toString(); }
        public String toString(int base) { return value.toString(base); }
    }

    public static final T Zero = new T(0);
    public static final T One  = new T(1);
    public static final T Two  = new T(2);
    public static final T MOne = new T(-1);

    public static final T Min8  = new T((byte)0x80);
    public static final T Max8  = new T((byte)0x7F);
    public static final T Min16 = new T((byte)0x80, (byte)0x00);
    public static final T Max16 = new T((byte)0x7F, (byte)0xFF);
    public static final T Min32 = new T((byte)0x80, (byte)0x00, (byte)0x00, (byte)0x00);
    public static final T Max32 = new T((byte)0x7F, (byte)0xFF, (byte)0xFF, (byte)0xFF);
    public static final T Min64 = new T((byte)0x80, (byte)0x00, (byte)0x00, (byte)0x00,
                                        (byte)0x00, (byte)0x00, (byte)0x00, (byte)0x00);
    public static final T Max64 = new T((byte)0x7F, (byte)0xFF, (byte)0xFF, (byte)0xFF,
                                        (byte)0xFF, (byte)0xFF, (byte)0xFF, (byte)0xFF);

    // converts a host integer 'x' to a target integer 'i'
    public static T FromInt(long x) { return new T(x); }
    
    public static Integer ToInt(T x)  {
        if (x.value.bitLength() >= Integer.SIZE) return null;
        return x.value.intValue();
    }
    public static Long    ToLong(T x) { return x.value.longValue(); }
    
    public static T New(String s) { return new T(s); }

    public static T Inc     (T a)      { return new T(a.value.add(BigInteger.ONE)); }
    public static T Dec     (T a)      { return new T(a.value.subtract(BigInteger.ONE)); }
    public static T Add     (T a, T b) { return new T(a.value.add(b.value)); }
    public static T Subtract(T a, T b) { return new T(a.value.subtract(b.value)); }
    public static T Multiply(T a, T b) { return new T(a.value.multiply(b.value)); }
    public static T Div(T a, T b) {
        if (b.value.signum() == 0) return null;
        return new T(a.value.divide(b.value));
    }
    public static T Mod(T a, T b) {
        if (b.value.signum() == 0) return null;
        return new T(a.value.remainder(b.value));
    }
    public static boolean EQ(T a, T b) { return a.value.compareTo(b.value) == 0; }
    public static boolean LT(T a, T b) { return a.value.compareTo(b.value) <  0; }
    public static boolean LE(T a, T b) { return a.value.compareTo(b.value) <= 0; }
    public static boolean NE(T a, T b) { return a.value.compareTo(b.value) != 0; }
    public static boolean GT(T a, T b) { return a.value.compareTo(b.value) >  0; }
    public static boolean GE(T a, T b) { return a.value.compareTo(b.value) >= 0; }
    public static int Compare(T a, T b) { return a.value.compareTo(b.value); }

    public static T Min(T a, T b) { return LT(a, b) ? a : b; }
    public static T Max(T a, T b) { return GT(a, b) ? a : b; }

    public static T Abs   (T a) { return new T(a.value.abs()); }
    public static T Negate(T a) { return new T(a.value.negate()); }

    public static String ToText (T a) { return a.value.toString(); }
    public static byte[] ToBytes(T a) { return a.value.toByteArray(); }

    // sign-extends from the low-order 'n' bytes of 'a'.
    public static T Extend(T a, int bytes) {
        var val = a.value;
        var bits = bytes * Byte.SIZE;
        var max = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE);
        return new T(val.testBit(bits - 1) ? val.or(max.not()) : val.and(max));
    }

    public static int BitLength(T a) { return a.value.bitLength(); }
}
