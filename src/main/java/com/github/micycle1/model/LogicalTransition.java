package com.github.micycle1.model;

import java.io.Serializable;

import com.github.micycle1.main.PFLAP;
import com.github.micycle1.p5.State;

/**
 * Model/Logical representation (not graphical) of transition.
 */
public class LogicalTransition implements Serializable {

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

	public LogicalTransition(Integer head, Integer tail, char transitionSymbol, char stackPop, String stackPush) {
		this.head = head;
		this.tail = tail;
		this.transitionSymbol = transitionSymbol;
		this.stackPop = stackPop;
		this.stackPush = stackPush;
	}

	public LogicalTransition(State head, State tail, char transitionSymbol, char stackPop, String stackPush) {
		this.head = PFLAP.PApplet.view.getIDByState(head);
		this.tail = PFLAP.PApplet.view.getIDByState(tail);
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
