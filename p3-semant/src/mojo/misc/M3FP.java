/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.misc;

@SuppressWarnings("PointlessBitwiseExpression")
public abstract class M3FP {
    public static final Fingerprint Zero = Fingerprint.Zero;
    public static final Fingerprint OfEmpty = Fingerprint.FromText("");

    public static Fingerprint FromText(String t) {
        return Fingerprint.FromText(t);
    }

    public static Fingerprint FromChars(byte[] buf, Fingerprint t) {
        return Fingerprint.FromChars(buf, t);
    }

    public static Fingerprint Combine(Fingerprint a, Fingerprint b) {
        var tmp = a.bytes[0];
        a.bytes [0] = b.bytes [3];
        b.bytes [3] = b.bytes [2];
        b.bytes [2] = a.bytes [7];
        a.bytes [7] = a.bytes [4];
        a.bytes [4] = b.bytes [6];
        b.bytes [6] = b.bytes [4];
        b.bytes [4] = a.bytes [1];
        a.bytes [1] = a.bytes [5];
        a.bytes [5] = b.bytes [0];
        b.bytes [0] = b.bytes [7];
        b.bytes [7] = a.bytes [3];
        a.bytes [3] = a.bytes [6];
        a.bytes [6] = tmp;
        return Fingerprint.FromChars(b.bytes, a);
    }

    public static Fingerprint ExtendByInt(Fingerprint a, int i) {
        var buf = new byte[Integer.BYTES];
        for (int x = 0; x < buf.length; x++) {
            buf[x] = (byte)i;
            i = i >>> 8;
        }
        return Fingerprint.FromChars(buf, a);
    }

    public static int ToInt(Fingerprint t) {
        var a =
            ((t.bytes[0] & 0xFF) <<  0) |
            ((t.bytes[1] & 0xFF) <<  8) |
            ((t.bytes[2] & 0xFF) << 16) |
            ((t.bytes[3] & 0xFF) << 24);
        var b =
            ((t.bytes[4] & 0xFF) <<  0) |
            ((t.bytes[5] & 0xFF) <<  8) |
            ((t.bytes[6] & 0xFF) << 16) |
            ((t.bytes[7] & 0xFF) << 24);
        var c = a ^ b;
        return c;
    }

    public static void FromInt(int a, Fingerprint t) {
        t.bytes[0] = 0;
        t.bytes[1] = 0;
        t.bytes[2] = 0;
        t.bytes[3] = 0;
        t.bytes[4] = (byte)(a >>> 0);
        t.bytes[5] = (byte)(a >>> 8);
        t.bytes[6] = (byte)(a >>> 16);
        t.bytes[7] = (byte)(a >>> 24);
    }

    static final byte[] Map = { 3, 2, 1, 0, 7, 6, 5, 4 };
    static final char[] Digit = {
        '0','1','2','3','4','5','6','7',
        '8','9','a','b','c','d','e','f' };
    public static char[] ToChars(Fingerprint t) {
        var buf = new char[2 * t.bytes.length];
        var j = 0;
        for (int i = 0; i < t.bytes.length; i++) {
            var k = t.bytes[Map[i]] & 0xFF;
            buf[j++] = Digit[Integer.divideUnsigned(k, 16)];
            buf[j++] = Digit[Integer.remainderUnsigned(k, 16)];
        }
        return buf;
    }
}
