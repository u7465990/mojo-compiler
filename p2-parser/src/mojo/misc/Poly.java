/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.misc;

/* This module provides polynomials of degree 64 with
   coefficients in the field Z(2).

   The coefficients of a polynominal are in reverse (VAX) order:
      P(x) = x^64 + c[0]*x^63 + c[1]*x^62 + c[2]*x^61 + ... + c[62]*x + c[63]

      The leading coefficient is not stored in the 64 bit
      representation of the basis polynomial.  All other
      polynomials are residues MOD the basis, hence they
      don't have an x^64 term.

      Here's the scoop:
        Most Significant -- Least Significant
           c[0]         ....   c[63]
            b0          ....    b7
            i0          ....    i1
*/

@SuppressWarnings("PointlessBitwiseExpression")
public class Poly extends PolyBasis {
    static int lo(long t) { return (int)t; }
    static int hi(long t) { return (int)(t >>> Integer.SIZE); }

    public static final long
        ZERO = 000000000000000000L,
        ONE  = 0x8000000000000000L,
        X    = 0x4000000000000000L;

    public static long Sum(long p, long q) { return p ^ q; }

    public static long Product(long p, long q) {
        /* returns (p * q MOD PolyBasis.P) */

        /* initialize the temporaries */
        long[] temp = {0, p};
        long[] accum = {0, 0};

        /* form the 128 bit product in accum */
        for (int i = Long.SIZE-1; i >= 0; i--) {
            if ((q & (1 << i)) != 0)
                DoubleINC(accum, temp);
            DoubleTimesX(temp);
        }

        /* collapse and return the accumulated result MOD P */
        return ComputeMod(ZERO, ToBytes(accum));
    }

    static long ComputeMod(long init, byte[] buf) {
        /* This procedure assumes that 'buf' defines a polynomial,
           A(x), of degree '(8*len)'.
           The procedure returns '(init*x^(8*len) + A(x)) MOD PolyBasis.P' */
        long result = init;
        var len = buf.length;

        /* compute the bulk of the result a word at a time */
        var rem = len % Integer.BYTES;
        if (len >= Integer.BYTES) result = ExtendWords(result, buf, 0, len - rem);

        /* finish up the last few bytes */
        if (rem > 0) result = ExtendBytes(result, buf, len - rem, rem);
        return result;
    }

    static long ExtendBytes(long t, byte[] buf, int pos, int len) {
        assert 1 <= len && len <= 3;
        var n_bits = Byte.SIZE * len;       assert 8 <= n_bits && n_bits <= 24;
        var x_bits = Integer.SIZE - n_bits; assert 8 <= x_bits && x_bits <= 24;
        var t0 = lo(t);
        var t0_x = t0 << x_bits;
        var t0_n = t0 >>> n_bits;
        var t1 = hi(t);
        var t1_x = t1 << x_bits;
        var t1_n = t1 >>> n_bits;
        byte[] tmp = {0,0,0,0};
        long result = X(t0_x, t0_n | t1_x);
        switch (len) {
        case 1 -> {
            tmp[0] = (byte)(t1_n >>>  0);
            tmp[1] = (byte)(t1_n >>>  8);
            tmp[2] = (byte)(t1_n >>> 16);
            tmp[3] = buf[pos];
        }
        case 2 -> {
            tmp[0] = (byte)(t1_n >>> 0);
            tmp[1] = (byte)(t1_n >>> 8);
            tmp[2] = buf[pos + 0];
            tmp[3] = buf[pos + 1];
        }
        case 3 -> {
            tmp[0] = (byte)(t1_n >>> 0);
            tmp[1] = buf[pos + 0];
            tmp[2] = buf[pos + 1];
            tmp[3] = buf[pos + 2];
        }
        default -> { assert false; }
        }
        return ExtendWords(result, tmp, 0, tmp.length);
    }

    static long ExtendWords(long p, byte[] buf, int pos, int len) {
        while (len > 0) {
            /* split the low-order bytes */
            var b0 = (byte)(p >>>  0) & 0xFF;
            var b1 = (byte)(p >>>  8) & 0xFF;
            var b2 = (byte)(p >>> 16) & 0xFF;
            var b3 = (byte)(p >>> 24) & 0xFF;

            var ip =
                ((buf[pos + 0] & 0xFF) <<  0) |
                ((buf[pos + 1] & 0xFF) <<  8) |
                ((buf[pos + 2] & 0xFF) << 16) |
                ((buf[pos + 3] & 0xFF) << 24);

            /* compute the new result */
            p = X(hi(p) ^ lo(poly88[b0]) ^ lo(poly80[b1]) ^ lo(poly72[b2]) ^ lo(poly64[b3]),
                  ip    ^ hi(poly88[b0]) ^ hi(poly80[b1]) ^ hi(poly72[b2]) ^ hi(poly64[b3]));
            len -= Integer.BYTES;
            pos += Integer.BYTES;
        }
        return p;
    }

    public static long Power(int d) {
        /* returns (x^d MOD PolyBasis.P) */
        assert d >= 0;
        var b0 = (d >>>  0) & 0xFF;
        var b1 = (d >>>  8) & 0xFF;
        var b2 = (d >>> 16) & 0xFF;
        var b3 = (d >>> 24) & 0xFF;

        /* find the non-zero bytes of 'd' */
        var i = 0;
        if (b0 != 0) i += 1;
        if (b1 != 0) i += 2;
        if (b2 != 0) i += 4;
        if (b3 != 0) i += 9;

        return switch (i) {
        case 0  -> ONE;
        case 1  -> power [b0];
        case 2  -> power8 [b1];
        case 3  -> Product (power8 [b1], power [b0]);
        case 4  -> power16 [b2];
        case 5  -> Product (power16 [b2], power [b0]);
        case 6  -> Product (power16 [b2], power8 [b1]);
        case 7  -> Product (power16 [b2], Product (power8 [b1], power [b0]));
        case 8  -> power24 [b3];
        case 9  -> Product (power24 [b3], power [b0]);
        case 10 -> Product (power24 [b3], power8 [b1]);
        case 11 -> Product (power24 [b3], Product (power8 [b1], power [b0]));
        case 12 -> Product (power24 [b3], power16 [b2]);
        case 13 -> Product (power24 [b3], Product (power16 [b2], power [b0]));
        case 14 -> Product (power24 [b3], Product(power16 [b2], power8 [b1]));
        case 15 -> Product (Product (power24 [b3], power16 [b2]),
                            Product (power8 [b1], power [b0]));
        default -> 0;
        };
    }

    public static long TimesX(long p) {
        /* return (p * X^1) */
        return p >>> 1;
    }

    public static void DoubleINC(long[] a, long[] b) {
        /* a := a + b */
        a[0] ^= b[0];
        a[1] ^= b[1];
    }

    public static void DoubleTimesX(long[] a) {
        /* a := a * x */
        a[0] >>>= 1;
        if ((a[1] & 1) != 0) a[0] |= Long.MIN_VALUE;
        a[1] >>>= 1;
    }

    public static byte[] ToBytes(long t) {
        /* generate the bytes in little-endian order */
        byte[] b = new byte[Long.BYTES];
        b[0] = (byte)(t >>>  0);
        b[1] = (byte)(t >>>  8);
        b[2] = (byte)(t >>> 16);
        b[3] = (byte)(t >>> 24);
        b[4] = (byte)(t >>> 32);
        b[5] = (byte)(t >>> 40);
        b[6] = (byte)(t >>> 48);
        b[7] = (byte)(t >>> 56);
        return b;
    }
    static byte[] ToBytes(long[] t) {
        /* generate the bytes in little-endian order */
        byte[] b = new byte[t.length * Long.BYTES];
        for (int i = 0, j = 0; i < t.length; i++, j += Long.BYTES) {
            b[j + 0] = (byte)(t[i] >>>  0);
            b[j + 1] = (byte)(t[i] >>>  8);
            b[j + 2] = (byte)(t[i] >>> 16);
            b[j + 3] = (byte)(t[i] >>> 24);
            b[j + 4] = (byte)(t[i] >>> 32);
            b[j + 5] = (byte)(t[i] >>> 40);
            b[j + 6] = (byte)(t[i] >>> 48);
            b[j + 7] = (byte)(t[i] >>> 56);
        }
        return b;
    }
    static long FromBytes(byte[] b) {
        /* assume the bytes are in little-endian order */
        return
            ((b[0] & 0xFFL) <<  0) |
            ((b[1] & 0xFFL) <<  8) |
            ((b[2] & 0xFFL) << 16) |
            ((b[3] & 0xFFL) << 24) |
            ((b[4] & 0xFFL) << 32) |
            ((b[5] & 0xFFL) << 40) |
            ((b[6] & 0xFFL) << 48) |
            ((b[7] & 0xFFL) << 56);
    }
}
