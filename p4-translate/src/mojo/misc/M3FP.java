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
        var aBytes = a.bytes.clone();
        var bBytes = b.bytes.clone();

        var tmp = aBytes[0];
        aBytes [0] = bBytes [3];
        bBytes [3] = bBytes [2];
        bBytes [2] = aBytes [7];
        aBytes [7] = aBytes [4];
        aBytes [4] = bBytes [6];
        bBytes [6] = bBytes [4];
        bBytes [4] = aBytes [1];
        aBytes [1] = aBytes [5];
        aBytes [5] = bBytes [0];
        bBytes [0] = bBytes [7];
        bBytes [7] = aBytes [3];
        aBytes [3] = aBytes [6];
        aBytes [6] = tmp;
        return Fingerprint.FromChars(bBytes, Poly.FromBytes(aBytes));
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
