package com.github.micycle1.automaton;

/**
 * Symbols with meaning to the machines themselves, as opposed to presentation constants.
 */
public final class Symbols {

	/**
	 * The empty/blank symbol. A transition carrying this consumes nothing, pops nothing, or pushes
	 * nothing, depending on where it appears.
	 */
	public static final char LAMBDA = 'λ';

	private Symbols() {
		throw new AssertionError();
	}
}
