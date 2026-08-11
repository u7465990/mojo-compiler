/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.misc;

public abstract class Target {
    public record Type(int size,   // bit size
                       int align,  // minimum bit alignment
                       int pack,   // minimum width bit packing
                       int bytes,  // byte size
                       TInt.T min, // minimum value of this type
                       TInt.T max) // maximum value of this type
    {};
    public static final Type Addr32 = new Type(32, 32, 32, 4, TInt.Zero,  TWord.Max32);
    public static final Type Addr64 = new Type(64, 64, 64, 8, TInt.Zero,  TWord.Max64);
    public static final Type Word8  = new Type( 8,  8,  8, 1, TInt.Zero,  TWord.Max8);
    public static final Type Word32 = new Type(32, 32, 32, 4, TInt.Zero,  TWord.Max32);
    public static final Type Word64 = new Type(64, 64, 64, 8, TInt.Zero,  TWord.Max64);
    public static final Type Int8   = new Type( 8,  8,  8, 1, TInt.Min8,  TInt.Max8);
    public static final Type Int32  = new Type(32, 32, 32, 4, TInt.Min32, TInt.Max32);
    public static final Type Int64  = new Type(64, 64, 64, 8, TInt.Min64, TInt.Max64);

    // default to 64 bits
    public static Type Int  = Int32;
    public static Type Addr = Addr32;
    public static Type Word = Word32;

    public enum CGType {
        Word8,  Int8,    // 8-bit, unsigned & signed integer
        Word16, Int16,   // 16-bit, unsigned & signed integer
        Word32, Int32,   // 32-bit, unsigned & signed integer
        Word64, Int64,   // 64-bit, unsigned & signed integer
        Real,            // single precision reals
        LReal,           // double precision reals
        XReal,           // extended precision reals
        Addr,            // addresses
        Struct,          // a block of memory
        Void             // not-a-type
    };

    public static int Byte = 8; // minimum addressable unit (in bits)
}
