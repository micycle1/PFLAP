package com.github.micycle1.automaton;

import java.io.Serializable;

/**
 * AutomatonModel/Logical representation (not graphical) of transition.
 */
public class Transition implements Serializable {

	public Integer head, tail;
	protected char transitionSymbol;
	/**
	 * The single stack character that is consumed (popped off) by this transition. 
	 */
	protected char stackPop;
	/**
	 * The stack characters (represented by a string) that are pushed onto the stack by this transition.
	 */
	protected String stackPush = "";

	public Transition(Integer head, Integer tail, char transitionSymbol, char stackPop, String stackPush) {
		this.head = head;
		this.tail = tail;
		this.transitionSymbol = transitionSymbol;
		this.stackPop = stackPop;
		this.stackPush = stackPush;
	}

	public Integer getHead() {
		return head;
	}

	public Integer getTail() {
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
