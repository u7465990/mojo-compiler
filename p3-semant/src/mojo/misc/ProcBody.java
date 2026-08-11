/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.misc;

import mojo.absyn.values.Value;

/**
 * This class records the relative level of nested procedures.
 */
public abstract class ProcBody {
    private static T current, head, done;
    private static int depth = 0;

    public abstract static class T {
        private int level;
        private T parent;
        private T sibling;
        private T children;
        protected T() {
            this.level = depth;
            this.parent = current;
            if (current == null) {
                assert depth == 0;
                this.sibling = head;
                head = this;
            } else {
                this.sibling = current.children;
                current.children = this;
            }
        }
        public abstract void accept(Visitor v);
        public int level() { return level; }
        public T parent() { return parent; }
        public T children() { return children; }
    }
    @FunctionalInterface
    public interface Visitor { public abstract void visit(Value.T t); }

    /**
     * Push a procedure as a child of the current procedure.
     */
    public static void Push(T t) {
        assert t.parent == current;
        depth += 1;
        current = t;
    }

    /**
     * Pops the current procedure.
     */
    public static void Pop() {
        current = current.parent;
        depth -= 1;
    }
    /**
     * Return the current (top) procedure.
     */
    public static T Top() {
        return current;
    }
    /**
     * Schedules 't' to be written as a top-level procedure.
     */
    public static void Schedule(T t) {
        t.sibling = head;
        head = t;
    }
    /**
     * Generate all the procedure bodies.
     */
    public static void EmitAll(Visitor decl, Visitor body) {
        // generate the declarations and bodies
        while (head != null) {
            T t = head; head = null; // grab the guys that are waiting
            t = SourceOrder(t); // put 'em in source order
            EmitDecl(t, decl); // generate their declarations
            EmitBody(t, body); // generate their bodies & build "done" list
        }
    }
    private static T SourceOrder(T t) {
        // reverse the list
        T a = t, b = null;
        while (a != null) {
            T c = a.sibling;
            a.sibling = b;
            b = a;
            a = c;
        }
        t = b;
        // recursively reorder the children
        while (t != null) {
            t.children = SourceOrder(t.children);
            t = t.sibling;
        }
        return b;
    }
    private static void EmitDecl(T t, Visitor v) {
        while (t != null) {
            t.accept(v);
            EmitDecl(t.children, v);
            t = t.sibling;
        }
    }
    private static void EmitBody(T t, Visitor v) {
        while (t != null) {
            t.accept(v);
            EmitBody(t.children, v);
            // move to the next sibling, but leave this guy on the "done" list
            T a = t.sibling;
            t.sibling = done; done = t;
            t = a;
        }
    }

    public static void Reset() {
        current = null;
        head = null;
        done = null;
        depth = 0;
    }
}
