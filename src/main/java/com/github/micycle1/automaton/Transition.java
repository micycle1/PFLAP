package com.github.micycle1.automaton;

import java.io.Serializable;

/**
 * The logical (not graphical) representation of a transition: which states it joins, the symbol it
 * consumes, and its stack effect.
 * <p>
 * Immutable, and deliberately <b>not</b> a record and without {@code equals}/{@code hashCode}: it
 * is used as the edge object of a Guava {@code MutableNetwork}, which identifies edges by object
 * identity. Value equality would silently merge two structurally identical parallel transitions
 * into one edge.
 */
public final class Transition implements Serializable {

	private static final long serialVersionUID = 1L;

	private final int tail, head;
	private final char transitionSymbol;
	/**
	 * The single stack character this transition consumes (pops).
	 */
	private final char stackPop;
	/**
	 * The stack characters this transition pushes, top-first. For a Mealy machine this doubles as
	 * the output symbol.
	 */
	private final String stackPush;

	/**
	 * @param tail the state the transition leaves
	 * @param head the state the transition arrives at
	 */
	public Transition(int tail, int head, char transitionSymbol, char stackPop, String stackPush) {
		this.tail = tail;
		this.head = head;
		this.transitionSymbol = transitionSymbol;
		this.stackPop = stackPop;
		this.stackPush = stackPush == null ? "" : stackPush;
	}

	public int getHead() {
		return head;
	}

	public int getTail() {
		return tail;
	}

	public char getStackPop() {
		return stackPop;
	}

	public String getStackPush() {
		return stackPush;
	}

	public char getSymbol() {
		return transitionSymbol;
	}

	@Override
	public String toString() {
		return tail + " -> " + transitionSymbol + " -> " + head;
	}
}
