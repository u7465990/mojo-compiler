/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.types;

import java.util.Arrays;
import mojo.misc.Fingerprint;
import mojo.misc.M3FP;
import mojo.translate.builtinTypes.*;

public abstract class TypeFP extends Type {
    public static class FPInfo {
        public String tag;
        public StringBuilder buf;
        public Type.T[] nodes;
    }
    /* The "fp" methods must either assign a non-null value to "tag"
       or build a string in "buf". */

    static final int DFS_NOT_VISITED = 0;
    static final int DFS_RESET = DFS_NOT_VISITED + 1;

    static class Info {
        Type.T node;
        FPInfo info = new FPInfo();
        int dfs_id;
    }

    static int n_reps = 0;
    static Type.T[] reps = new Type.T[256];
    static int[] hash_table = null;
    static Info[] stack = new Info[100];
    static int tos = NO_SCC + 1;
    static int dfs_cnt = DFS_RESET;
    static int next_scc = NO_SCC + 1;
    static boolean busy = false;

    /*-----------------------------------------------------------------------*/

    public static void Reset () {
        /* remove the reps and reinstall them as needed in the next
           compilation */
        for (int i = 0; i < reps.length; i += 1) {
            var t = reps[i];
            t.rep_id = NO_UID;
            t.scc_id = NO_SCC;
            reps[i]= null;
        }
        /* clear the hash table */
        Arrays.fill(hash_table, NO_UID);
        n_reps = 0;
    }

    /*---------------------------------------------------- FP computation ---*/

    public static Fingerprint FromType (Type.T t) {
        assert !busy;
        busy = true;
        if (t == null) return M3FP.Zero;
        Type.T n = Type.Check (t);
        n = GetRep (n);
        if (n.uid == NO_UID) {
            dfs_cnt = DFS_RESET;
            Visit_SCC (n);
        }
        if (n != t) {
            t.fp  = n.fp;
            t.uid = n.uid;
        }
        busy = false;
        return n.fp;
    }

    static int Visit_SCC (Type.T n) {
        /* Find the strongly connected component containing 'n' and
           compute the fingerprints of its elements */

        /* push 'n' on the stack */
        var here = tos++;
        if (tos >= stack.length) ExpandStack();
        var z = stack[here] = new Info();
        {
            z.node = n;
            n.scc_id = -here;

            /* mark 'n' as visited */
            z.dfs_id = ++dfs_cnt;
            var min = dfs_cnt;

            /* get 'n's tag and list of children */
            z.info.tag = null;
            z.info.buf = new StringBuilder();
            Type.FPrint(n, z.info);
            if (z.info.tag == null) z.info.tag = z.info.buf.toString();
            z.info.buf = null;

            /* visit each of 'n's children */
            for (var ch : z.info.nodes) {
                ch = Type.Check (ch);
                ch = GetRep (ch);
                var x = ch.scc_id;
                if (x == NO_SCC)
                    /* we've never visited 'ch' */
                    min = Math.min (min, Visit_SCC (ch));
                else if (x < NO_SCC)
                    /* 'ch' is active */
                    min = Math.min (min, stack[-x].dfs_id);
                /*
                else (x > 0) 
                  => we've already computed the full fp of 'ch',
                     therefore it's not part of the strongly connected
                     component containing 'n'.
                */
            }

            if (min == z.dfs_id) {
                /* stack[tos-1 .. here] is a new strongly connected
                   component */
                Finish_SCC (Arrays.copyOfRange(stack, here, tos));
                tos = here;
            }

            return min;
        }
    }

    static class VisitInfo {
        int dfs;
        StringBuilder tags;
        Fingerprint fp;
        boolean fp_used;
    }

    public static boolean debug = false;

    static void Finish_SCC (Info[] x) {
        /* Given the strongly connected component "x" where the
           fingerprints of all other reachable nodes are computed,
           compute the fingerprints of each node in "x". */

        if (x.length <= 0) return;

        /* check to see if we've already computed the fingerprints for
           this component */
        var n_missing = 0;
        for (var z : x)
            if (z.node.uid == NO_UID) n_missing += 1;

        if (n_missing > 0) {
            if (debug) DumpHeader ();

            if (x.length == 1 && x[0].info.nodes.length == 0) {
                /* a simple leaf node */
                var n = x[0].node;
                n.fp = FromText (x[0].info.tag);
                n.uid = M3FP.ToInt (n.fp);
                x[0].dfs_id = -1;
            } else {
                /* tag each node with its index in the component */
                for (int i = 0; i < x.length; i++)
                    x[i].node.scc_id = -i;

                /* find the "least" element */
                var min = 0;
                for (int i = 1; i < x.length; i++)
                    if (CompareInfo(x, i, min) < 0) min = i;

                /* reset the DFS tags */
                for (var z : x) z.dfs_id = DFS_NOT_VISITED;

                /* compute this component's fingerprint */
                var zz = new VisitInfo();
                zz.dfs = DFS_RESET;
                zz.tags = new StringBuilder();
                zz.fp = M3FP.Zero;
                zz.fp_used = false;
                Visit (zz, x, min);
                if (zz.fp_used)
                    zz.fp = FromPair (FromBuf (zz.tags), zz.fp);
                else
                    zz.fp = FromBuf (zz.tags);
                zz.tags = null;

                /* compute the fingerprint of each element of the
                   component */
                for (var z : x) {
                    z.node.fp = M3FP.ExtendByInt (zz.fp, z.dfs_id);
                    z.node.uid = M3FP.ToInt (z.node.fp);
                }
            }

            /* dump the final fingerprints */
            if (debug)
                for (var z : x) DumpFP(z.dfs_id, null, z.node.fp);
        } /* if n_missing > 0 */

        /* set the scc_id's and reset the stack nodes */
        for (Info z : x) {
            z.node.scc_id = next_scc;
            z.node = null;
            z.info.tag = null;
            z.info.buf = null;
            z.info.nodes = null;
            z.dfs_id = DFS_NOT_VISITED;
        }
        next_scc += 1;
    }

    static void Visit (VisitInfo zz, Info[] x, int n) {
        var z = x[n];
        if (z.dfs_id != DFS_NOT_VISITED) {
            zz.tags.append('|');
            zz.tags.append(z.dfs_id);
            return;
        }

        /* this is the first visit to the node 'z' */
        /* mark 'z' and add its tag */
        z.dfs_id = zz.dfs++;
        zz.tags.append('|');
        zz.tags.append(z.info.tag);

        /* visit each of its children */
        for (var ch : z.info.nodes) {
            ch = GetRep (ch);
            if (ch.scc_id > NO_SCC) {
                /* child 'i' outside the component */
                zz.tags.append('|');
                zz.tags.append('*');
                zz.fp = FromPair (zz.fp, ch.fp);
                zz.fp_used = true;
            } else {
                /* child 'i' inside the component */
                Visit (zz, x, -ch.scc_id);
            }
        }
    }

    static int CompareInfo (Info[] x, int na, int nb) {
        /* Determine if "x[na]" is less than or greater than "x[nb]".
           Note that an order on the nodes is not defined by the
           language, but an arbitrary total order that is constant for
           the duration of "Finish_SCC" will do.  In fact, the order
           defined by this procedure changes from one call of
           "Finish_SCC" to the next. */
        Info a = x[na], b = x[nb];

        /* first, use the # of children */
        if (a.info.nodes.length < b.info.nodes.length) return -1;
        if (a.info.nodes.length > b.info.nodes.length) return +1;

        /* next, use the tags */
        var z = a.info.tag.compareTo(b.info.tag);
        if (z < 0) return -1;
        if (z > 0) return +1;

        /* finally, check the children */
        for (int i = 0; i < a.info.nodes.length; i++) {
            var ch_a = GetRep (a.info.nodes[i]);
            var ch_b = GetRep (b.info.nodes[i]);
            z = CompareNode (x, ch_a, ch_b);
            if (z != 0) return z;
        }
        return 0;
    }

    static int CompareNode(Info[] x, Type.T a, Type.T b) {
        if (a == b) return 0;
        if (a == null) return -1;
        if (b == null) return +1;

        var xa = a.scc_id;
        var xb = b.scc_id;

        if (xa > NO_SCC && xb > NO_SCC) {
            /* both nodes have already have fingerprints */
            Fingerprint fp_a = a.fp, fp_b = b.fp;
            for (int i = 0; i < 8; i++) {
                if (fp_a.bytes[i] < fp_b.bytes[i]) return -1;
                if (fp_a.bytes[i] > fp_b.bytes[i]) return +1;
            }
            return 0;
        }

        if (Type.IsEqual (a, b, null)) return 0;

        if (xa > NO_SCC) return +1;
        if (xb > NO_SCC) return -1;
        return CompareInfo (x, -xa, -xb);
    }

    static void ExpandStack () {
        stack = Arrays.copyOf(stack, 2 * stack.length);
    }

    /*------------------------------------------------------ FP utilities ---*/

    public static Fingerprint FromText (String txt) {
        var fp = M3FP.FromText (txt);
        if (debug) DumpFP (-1, txt, fp);
        return fp;
    }

    public static Fingerprint FromPair (Fingerprint a, Fingerprint b) {
        var fp = M3FP.Combine (a, b);
        if (debug) DumpOne (b);
        return fp;
    }

    public static Fingerprint FromBuf (StringBuilder buf) {
        return FromText(buf.toString());
    }

    /*------------------------------------------------------- unique reps ---*/

    static Type.T GetRep (Type.T t) {
        if (t == null) t = ErrType.T;

        if (t.rep_id != NO_UID) {
            /* this type has a uid, but it might be from an old compilation */
            if (t.rep_id < n_reps) {
                var r = reps[t.rep_id];
                if (r == t || Type.IsEqual(r, t, null)) return r;
            }
            t.rep_id = NO_UID;
        }

        /* search the hash table for an existing type that's equal */
        var hash = Integer.remainderUnsigned(Type.Hash(t), hash_table.length);
        for (;;) {
            var uid = hash_table[hash];
            if (uid == NO_UID) /* empty bucket */ break;
            var r = reps[uid];
            if (Type.Hash(r) == Type.Hash(t) && Type.IsEqual (r, t, null)) {
                /* we found a match */
                t.rep_id = uid;
                return r;
            }
            hash += 1;
            if (hash >= hash_table.length) hash = 0;
        }

        /* a new type! */
        var uid = n_reps;
        t.rep_id = uid;

        /* add a new type to the rep table */
        if (uid >= reps.length) ExpandReps ();
        reps [uid] = t;
        n_reps += 1;

        /* update the hash table */
        hash_table [hash] = uid;
        if (n_reps + n_reps > hash_table.length) ExpandHash ();
        return t;
    }

    static void ExpandReps () {
        reps = Arrays.copyOf(reps, 2 * reps.length);
    }

    static {
        ExpandHash();
    }
    static void ExpandHash () {
        var n = hash_table == null ? 512 : 2 * hash_table.length;
        var newTable = new int[n];

        /* initialize the new table to all empty slots */
        Arrays.fill(newTable, NO_UID);

        /* re-insert each type in the new table */
        for (int i = 0; i < n_reps; i++) {
            var hash = Type.Hash(reps[i]) % n;
            while (newTable[hash] != NO_UID) {
                hash += 1;
                if (hash >= n) hash = 0;
            }
            newTable[hash] = i;
        }
        hash_table = newTable;
    }

    /*--------------------------------------------------------- debugging ---*/

    static void DumpHeader () {
        System.err.println("---------------------------------------");
    }

    static void DumpFP (int i, String tag, Fingerprint fp) {
        var fp_x = M3FP.ToInt(fp);
        var wr = new StringBuilder();

        if (tag != null) System.err.println(tag);

        if (i >= 0) {
            wr.append(i);
            wr.append(": ");
        }

        wr.append("  FP ==> 16_");
        var buf = M3FP.ToChars(fp);
        wr.append(buf);
        
        wr.append(" => 16_");
        wr.append(Integer.toHexString(fp_x));

        wr.append(" = ");
        wr.append(fp_x);

        System.err.println(wr);
    }

    static void DumpOne (Fingerprint fp) {
        var wr = new StringBuilder();
        wr.append("  Combine ==> 16_");
        var buf = M3FP.ToChars(fp);
        wr.append(buf);
        System.err.println(wr);
    }

    public static void main(String[] args) {
        debug = true;
        /*
         * $null
         *   FP ==> 16_248000006c6c756e => 16_48ec756e = 1223456110
         * $objectadr
         *   FP ==> 16_f80919c87187be41 => 16_898ea789 = -1987139703
         * $objectref
         *   FP ==> 16_f80919c86586ad41 => 16_9d8fb489 = -1651526519
         * $refany
         *   FP ==> 16_65722480796e6166 => 16_1c1c45e6 = 471614950
         * $address
         *   FP ==> 16_628a21916aca01f2 => 16_8402063 = 138420323
        */
        FromType(Null.T);
        FromType(Root.T);
        FromType(Refany.T);
        FromType(Addr.T);
        FromType(Int.T);
        FromType(Bool.T);
        FromType(Text.T);
    }
}
