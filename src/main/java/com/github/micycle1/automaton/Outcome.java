package com.github.micycle1.automaton;

/**
 * The verdict of running a machine to completion on an input.
 */
public enum Outcome {
	/**
	 * Machine consumed input and final state is accepting.
	 */
	SUCCESS,
	/**
	 * Machine consumed input and final state is not accepting.
	 */
	NOTACCEPTING,
	/**
	 * Machine did not consume input fully (invalid transition).
	 */
	FAIL,
	/**
	 * Machine completed (for Mealy/Moore machines, where there is no accept/reject).
	 */
	COMPLETE
}
