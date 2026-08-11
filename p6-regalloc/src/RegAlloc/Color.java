/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package RegAlloc;

import Translate.Temp;
import java.util.*;

public final class Color {
    final InterferenceGraph ig;
    final int K;
    /**
     * The colors available to the allocator.
     */
    final LinkedList<Temp> colors = new LinkedList<>();
    /**
     * Precolored nodes corresponding to the machine registers.
     */
    final LinkedHashSet<Node> precolored = new LinkedHashSet<>();

    /**
     * Return the spilled registers from this round of allocation.
     */
    public Temp[] spills() {
        Temp[] spills = null;
        int spillCount = spilledNodes.size();
        if (spillCount > 0) {
            spills = new Temp[spilledNodes.size()];
            int i = 0;
            for (Node n : spilledNodes)
                spills[i++] = n.temp;
        }
        return spills;
    }

    // Node worklists, sets and stacks
    final LinkedHashSet<Node> simplifyWorklist; // low-degree non-move-related nodes
    final LinkedHashSet<Node> freezeWorklist; // low-degree move-related nodes
    final LinkedHashSet<Node> coalescedNodes; // registers that have been coalesced
    final LinkedList<Node> initial; // temporary registers, not precolored and not yet processed
    final LinkedList<Node> spillWorklist; // high-degree nodes
    final LinkedList<Node> spilledNodes; // nodes marked for spilling during this round
    final LinkedList<Node> coloredNodes; // nodes successfully colored
    final LinkedList<Node> selectStack; // stack containing temporaries removed from the graph
    {
        initial = new LinkedList<>();
        simplifyWorklist = new LinkedHashSet<>();
        freezeWorklist = new LinkedHashSet<>();
        spillWorklist = new LinkedList<>();
        spilledNodes = new LinkedList<>();
        coalescedNodes = new LinkedHashSet<>();
        coloredNodes = new LinkedList<>();
        selectStack = new LinkedList<>();
    }

    /*
     * Move sets. There are five sets of move instructions, and every move is in
     * exactly one of these sets (after Build through end of Color).
     */

    /**
     * Moves enabled for possible coalescing.
     */
    final LinkedList<Move> worklistMoves = new LinkedList<>();
    /**
     * Moves that have been coalesced.
     */
    final LinkedHashSet<Move> coalescedMoves = new LinkedHashSet<>();
    /**
     * Moves whose source and target interfere.
     */
    final LinkedHashSet<Move> constrainedMoves = new LinkedHashSet<>();
    /**
     * Moves no longer considered for coalescing.
     */
    final LinkedHashSet<Move> frozenMoves = new LinkedHashSet<>();
    /**
     * Moves not yet ready for coalescing.
     */
    final LinkedHashSet<Move> activeMoves = new LinkedHashSet<>();

    /*
     * Other data structures.
     */

    /**
     * Current degree of each node.
     */
    final LinkedHashMap<Node, Integer> degree = new LinkedHashMap<>();
    /**
     * Moves associated with each node.
     */
    final LinkedHashMap<Node, LinkedList<Move>> moveList = new LinkedHashMap<>();
    /**
     * When a move (u,v) has been coalesced, and v put in coalescedNodes, then
     * alias(v) = u
     */
    final LinkedHashMap<Node, Node> alias = new LinkedHashMap<>();

    LinkedList<Move> MoveList(Node n) {
        LinkedList<Move> moves = moveList.get(n);
        if (moves == null) {
            moves = new LinkedList<>();
            moveList.put(n, moves);
        }
        return moves;
    }

    public static boolean coalescing = true;

    public Color(InterferenceGraph ig, Translate.Frame frame) {
        this.ig = ig;
        this.K = frame.registers().length;
        for (Temp r : frame.registers()) {
            Node n = ig.get(r);
            precolored.add(n);
            colors.add(r);
        }
        for (Node n : ig.nodes())
            if (n.color == null) {
                initial.add(n);
                degree.put(n, ig.outDegree(n));
            }

        Build();
        MakeWorkList();

        do {
            if (!simplifyWorklist.isEmpty()) {
                // System.err.println("Simplify");
                Simplify();
            } else if (!worklistMoves.isEmpty()) {
                // System.err.println("Coalesce");
                Coalesce();
            } else if (!freezeWorklist.isEmpty()) {
                // System.err.println("Freeze");
                Freeze();
            } else if (!spillWorklist.isEmpty()) {
                // System.err.println("SelectSpill");
                SelectSpill();
            }
        } while (!(simplifyWorklist.isEmpty() && worklistMoves.isEmpty()
            && freezeWorklist.isEmpty() && spillWorklist.isEmpty()));
        AssignColors();
    }

    void Build() {
        // TODO (coalescing only — skip if !coalescing)
        // Appel §11.4, procedure Build:
        // Liveness analysis is already done. Just initialize worklistMoves:
        // for each move in ig.moves(), add it to worklistMoves and to
        // MoveList for both its src and dst nodes.
        if (!coalescing) return;
        for (Move m : ig.moves()) {
            worklistMoves.add(m);
            MoveList(m.src).add(m);
            MoveList(m.dst).add(m);
        }
    }

    boolean OK(Node t, Node r) {
        return Degree(t) < K || precolored.contains(t) || ig.adj(t, r);
    }

    boolean Conservative(Collection<Node> nodes) {
        int k = 0;
        for (Node n : nodes) {
            if (Degree(n) >= K)
                k++;
        }
        return k < K;
    }

    void AddEdge(Node u, Node v) {
        if (u != v && !ig.adj(u, v)) {
            if (!precolored.contains(u)) {
                ig.addEdge(u, v);
                degree.put(u, Degree(u) + 1);
            }
            if (!precolored.contains(v)) {
                ig.addEdge(v, u);
                degree.put(v, Degree(v) + 1);
            }
        }
    }

    void MakeWorkList() {
        // TODO
        // Appel §11.4, procedure MakeWorklist:
        // Drain initial: for each node, remove it from initial and add it to
        // spillWorklist (Degree >= K), freezeWorklist (MoveRelated), or
        // simplifyWorklist.
        while (!initial.isEmpty()) {
            Node n = initial.removeFirst();
            if (Degree(n) >= K)
                spillWorklist.add(n);
            else if (MoveRelated(n))
                freezeWorklist.add(n);
            else
                simplifyWorklist.add(n);
        }
    }

    /*
     * Adjacency changes as nodes are selected and coalesced, corresponding to
     * removing them from the interference graph.
     */
    LinkedHashSet<Node> Adjacent(Node n) {
        LinkedHashSet<Node> adj = new LinkedHashSet<>(ig.succs(n));
        adj.removeAll(selectStack);
        adj.removeAll(coalescedNodes);
        return adj;
    }

    /*
     * A nodes moves change as adjacency changes, and include only those moves
     * still active (not frozen) but not ready for coalescing, or  moves
     * available for coalescing.
     */
    LinkedHashSet<Move> NodeMoves(Node n) {
        LinkedHashSet<Move> moves = new LinkedHashSet<>();
        moves.addAll(activeMoves);
        moves.addAll(worklistMoves);
        moves.retainAll(MoveList(n));
        return moves;
    }

    /*
     * A node is move-related if any of its moves are still active
     */
    boolean MoveRelated(Node n) {
        return !NodeMoves(n).isEmpty();
    }

    void Simplify() {
        // TODO
        // Appel §11.4, procedure Simplify:
        // Remove one node from simplifyWorklist, push it onto selectStack,
        // then call DecrementDegree on each node in Adjacent(n).
        //
        // Also add helper methods called from here and from Coalesce/Freeze:
        //
        //   void DecrementDegree(Node m)               Appel §11.4
        //     let d = Degree(m); degree[m] = d-1.
        //     If d == K (degree just crossed below significant): call
        //     EnableMoves({m} ∪ Adjacent(m)) as a single set, then move m
        //     from spillWorklist to freezeWorklist (if MoveRelated) or
        //     simplifyWorklist.
        //
        //   void EnableMoves(Collection<Node> nodes)   Appel §11.4
        //     For each node n in nodes, for each move m in NodeMoves(n)
        //     that is in activeMoves: move m from activeMoves to worklistMoves.
        Node n = simplifyWorklist.iterator().next();
        simplifyWorklist.remove(n);
        selectStack.push(n);
        for (Node m : Adjacent(n))
            DecrementDegree(m);
    }

    void DecrementDegree(Node m) {
        int d = Degree(m);
        degree.put(m, d - 1);
        if (d == K) {
            LinkedHashSet<Node> set = new LinkedHashSet<>();
            set.add(m);
            set.addAll(Adjacent(m));
            EnableMoves(set);
            spillWorklist.remove(m);
            if (MoveRelated(m))
                freezeWorklist.add(m);
            else
                simplifyWorklist.add(m);
        }
    }

    void EnableMoves(Collection<Node> nodes) {
        for (Node n : nodes) {
            for (Move m : NodeMoves(n)) {
                if (activeMoves.contains(m)) {
                    activeMoves.remove(m);
                    worklistMoves.add(m);
                }
            }
        }
    }

    int Degree(Node n) {
        Integer d = degree.get(n);
        if (d == null)
            return 0;
        return d;
    }

    void Coalesce() {
        // TODO
        // Appel §11.4, procedure Coalesce:
        // Pop a move from worklistMoves; resolve both ends through GetAlias;
        // orient so u is precolored (if either is). Then:
        //   - if u == v: coalescedMoves, AddWorkList(u)
        //   - else if v is precolored or (u,v) already interfere:
        //     constrainedMoves, AddWorkList(u), AddWorkList(v)
        //   - else if (u is precolored ∧ ∀t ∈ Adjacent(v): OK(t,u))
        //          ∨ (u not precolored ∧ Conservative(Adjacent(u) ∪ Adjacent(v))):
        //     coalescedMoves, Combine(u,v), AddWorkList(u)
        //   - else: activeMoves (not ready yet)
        //
        // Note: the George test (OK) and Briggs test (Conservative) are a
        // single combined else-if in Appel; the TOPLAS paper splits them.
        //
        // Also add these helper methods:
        //
        //   void AddWorkList(Node u)               Appel §11.4
        //     If u is not precolored, not MoveRelated, and Degree < K:
        //     move u from freezeWorklist to simplifyWorklist.
        //
        //   boolean OK(Node t, Node r)             Appel §11.4 (George's test)
        //     Returns true if: Degree(t) < K || precolored(t) || adj(t,r).
        //     In Coalesce, apply as: ∀t ∈ Adjacent(v), OK(t, u).
        //
        //   boolean Conservative(Collection<Node> nodes)   Appel §11.4 (Briggs's test)
        //     Count nodes in the set with degree >= K (also count precolored
        //     nodes, since their adjacency lists are not fully represented).
        //     Return true if count < K.
        //     In Coalesce, call with Adjacent(u) ∪ Adjacent(v).
        //
        //   void Combine(Node u, Node v)            Appel §11.4
        //     Move v from freezeWorklist or spillWorklist to coalescedNodes;
        //     set alias[v] = u; merge MoveList(v) into MoveList(u);
        //     call EnableMoves({v}); for each t in Adjacent(v): AddEdge(t,u)
        //     and DecrementDegree(t); if degree[u] >= K and u is in
        //     freezeWorklist, move u to spillWorklist.
        //
        //   Node GetAlias(Node n)                   Appel §11.4
        //     If n is in coalescedNodes, return GetAlias(alias[n]), else n.
        Move m = worklistMoves.removeFirst();
        Node x = GetAlias(m.src);
        Node y = GetAlias(m.dst);
        Node u, v;
        if (precolored.contains(y)) {
            u = y; v = x;
        } else {
            u = x; v = y;
        }
        if (u == v) {
            coalescedMoves.add(m);
            AddWorkList(u);
        } else if (precolored.contains(v) || ig.adj(u, v)) {
            constrainedMoves.add(m);
            AddWorkList(u);
            AddWorkList(v);
        } else if (precolored.contains(u) && allAdjacentOK(v, u) ||
                !precolored.contains(u) && Conservative(union(Adjacent(u), Adjacent(v)))) {
            coalescedMoves.add(m);
            Combine(u, v);
            AddWorkList(u);
        } else {
            activeMoves.add(m);
        }

    }

    private boolean allAdjacentOK(Node v, Node u) {
        for (Node t : Adjacent(v))
            if (!OK(t, u))
                return false;
        return true;
    }

    // Helper to compute set union
    private LinkedHashSet<Node> union(LinkedHashSet<Node> a, LinkedHashSet<Node> b) {
        LinkedHashSet<Node> res = new LinkedHashSet<>(a);
        res.addAll(b);
        return res;
    }

    void AddWorkList(Node u) {
        if (!precolored.contains(u) && !MoveRelated(u) && Degree(u) < K) {
            freezeWorklist.remove(u);
            simplifyWorklist.add(u);
        }
    }

    void Combine(Node u, Node v) {
        if (freezeWorklist.contains(v))
            freezeWorklist.remove(v);
        else
            spillWorklist.remove(v);
        coalescedNodes.add(v);
        alias.put(v, u);
        MoveList(u).addAll(MoveList(v));
        EnableMoves(Collections.singleton(v));
        for (Node t : Adjacent(v)) {
            AddEdge(t, u);
            DecrementDegree(t);
        }
        if (ig.adj(u, v)) {
            degree.put(u, degree.get(u) - 1);
        }
        if (Degree(u) >= K && freezeWorklist.contains(u)) {
            freezeWorklist.remove(u);
            spillWorklist.add(u);
        }
    }


    void Freeze() {
        // TODO
        // Appel §11.4, procedure Freeze:
        // Remove one node u from freezeWorklist, move it to simplifyWorklist,
        // then call FreezeMoves(u).
        //
        // Also add:
        //
        //   void FreezeMoves(Node u)               Appel §11.4
        //     For each move m (= copy(x,y)) in NodeMoves(u):
        //       resolve the other end: v = GetAlias(y); if v == GetAlias(u),
        //       then v = GetAlias(x).
        //       Move m from activeMoves to frozenMoves.
        //       If v is not precolored, NodeMoves(v) is now empty, and
        //       Degree(v) < K: move v from freezeWorklist to simplifyWorklist.
        //     (Appel's guard is `v ∈ freezeWorklist ∧ NodeMoves(v) = {}`;
        //     the !precolored and Degree < K checks make it more defensive.)
        Node u = freezeWorklist.iterator().next();
        freezeWorklist.remove(u);
        simplifyWorklist.add(u);
        FreezeMoves(u);
    }

    void FreezeMoves(Node u) {
        for (Move m : NodeMoves(u)) {
            Node x = m.src, y = m.dst;
            Node v;
            if (GetAlias(y) == GetAlias(u))
                v = GetAlias(x);
            else
                v = GetAlias(y);
            activeMoves.remove(m);
            frozenMoves.add(m);
            if (freezeWorklist.contains(v) && NodeMoves(v).isEmpty()) {
                freezeWorklist.remove(v);
                simplifyWorklist.add(v);
            }
        }
    }

    void SelectSpill() {
        // TODO
        // Appel §11.4, procedure SelectSpill:
        // Choose a candidate m from spillWorklist using a cost heuristic —
        // minimise spillCost / Degree(n); prefer real temps over spill-inserted
        // ones (skip nodes where temp.spillTemp is true if a real temp exists).
        // Move m from spillWorklist to simplifyWorklist, then call FreezeMoves(m).
        Node best = null;
        double bestCost = Double.MAX_VALUE;
        for (Node n : spillWorklist) {
            // A simple heuristic: spillTemp nodes get a high base cost
            double cost = (n.temp.spillTemp ? 1000.0 : 1.0) / Degree(n);
            if (cost < bestCost) {
                bestCost = cost;
                best = n;
            }
        }
        if (best != null) {
            spillWorklist.remove(best);
            simplifyWorklist.add(best);
            FreezeMoves(best);
        }
    }

    Node GetAlias(Node n) {
        if (coalescedNodes.contains(n))
            return GetAlias(alias.get(n));
        else
            return n;
    }


    void AssignColors() {
        // TODO
        // Appel §11.4, procedure AssignColors:
        // Pop each node n from selectStack; start with okColors = all colors.
        // For each w in ig.succs(n) (use the full adjacency list, not Adjacent,
        // since nodes have been removed from the graph): resolve w = GetAlias(w);
        // if w is already colored (w.color != null, i.e., w ∈ coloredNodes ∪
        // precolored), remove w.color from okColors.
        // If okColors is empty: add n to spilledNodes.
        // Otherwise: add n to coloredNodes and assign n.color = okColors.getFirst().
        // Finally, propagate colors through coalescedNodes: for each n in
        // coalescedNodes, set n.color = GetAlias(n).color.
        while (!selectStack.isEmpty()) {
            Node n = selectStack.pop();
            LinkedHashSet<Temp> okColors = new LinkedHashSet<>(colors);
            for (Node w : ig.succs(n)) {
                Node alias = GetAlias(w);
                if (alias.color != null) {
                    okColors.remove(alias.color);
                }
            }
            if (okColors.isEmpty()) {
                spilledNodes.add(n);
            } else {
                coloredNodes.add(n);
                n.color = okColors.iterator().next();
            }
        }
        for (Node n : coalescedNodes) {
            n.color = GetAlias(n).color;
        }
    }
    
    private <R> void SetRem(java.util.Collection<R> set, R e) {
        if (!set.remove(e))
            Error(e);
    }

    private <R> void SetAdd(java.util.Collection<R> set, R e) {
        if (!set.add(e))
            Error(e);
    }

    private <R> void Error(R e) {
        String error = "";
        switch (e) {
        case Node n -> {
            error += n.temp + "(" + Degree(n) + "):";
            if (precolored.contains(n))
                error += " precolored";
            if (initial.contains(n))
                error += " initial";
            if (simplifyWorklist.contains(n))
                error += " simplifyWorklist";
            if (freezeWorklist.contains(n))
                error += " freezeWorklist";
            if (spillWorklist.contains(n))
                error += " spillWorklist";
            if (spilledNodes.contains(n))
                error += " spilledNodes";
            if (coalescedNodes.contains(n))
                error += " coalescedNodes";
            if (coloredNodes.contains(n))
                error += " coloredNodes";
            if (selectStack.contains(n))
                error += " selectStack";
            throw new Error(error);
        }
        case Move m -> {
            error += m.dst + "<=" + m.src + ":";
            if (coalescedMoves.contains(m))
                error += " coalescedMoves";
            if (constrainedMoves.contains(m))
                error += " constrainedMoves";
            if (frozenMoves.contains(m))
                error += " frozenMoves";
            if (worklistMoves.contains(m))
                error += " worklistMoves";
            if (activeMoves.contains(m))
                error += " activeMoves";
            throw new Error(error);
        }
        default -> throw new Error(error);
        }
    }

}
