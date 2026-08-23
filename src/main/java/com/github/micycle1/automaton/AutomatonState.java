package com.github.micycle1.automaton;

import java.io.Serializable;

/**
 * The logical half of a state: everything a machine needs to know about it. The graphical node that
 * represents it (position, radius, controlP5 widgets) lives in the view and refers to this by ID.
 */
public final class AutomatonState implements Serializable {

	private static final long serialVersionUID = 1L;

	private final int id;
	/**
	 * The symbol this state contributes to a Moore machine's output tape. Empty when unset.
	 */
	private String output = "";

	public AutomatonState(int id) {
		this.id = id;
	}

	public int getID() {
		return id;
	}

	public String getOutput() {
		return output;
	}

	public void setOutput(String output) {
		this.output = output;
	}

	@Override
	public String toString() {
		return "q" + id + (output.isEmpty() ? "" : "[" + output + "]");
	}
}
