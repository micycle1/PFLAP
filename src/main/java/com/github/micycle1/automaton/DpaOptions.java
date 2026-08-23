package com.github.micycle1.automaton;

import java.io.Serializable;

/**
 * Acceptance configuration for a {@link com.github.micycle1.automaton.machines.DPA DPA}. These used to be read
 * straight off two controlP5 toggles owned by the machine class; the machine now consumes plain
 * data and the UI edits it.
 *
 * @param acceptByEmptyStack accept when the stack is empty once the input is consumed
 * @param acceptByAcceptingState accept when the terminating state is an accepting one
 * @param initialStackSymbol the symbol the stack is seeded with, or {@code null} if unset
 */
public record DpaOptions(boolean acceptByEmptyStack, boolean acceptByAcceptingState, Character initialStackSymbol)
		implements Serializable {

	/**
	 * Matches the defaults the two toggles used to be created with.
	 */
	public static DpaOptions defaults() {
		return new DpaOptions(true, false, null);
	}

	public DpaOptions withAcceptByEmptyStack(boolean b) {
		return new DpaOptions(b, acceptByAcceptingState, initialStackSymbol);
	}

	public DpaOptions withAcceptByAcceptingState(boolean b) {
		return new DpaOptions(acceptByEmptyStack, b, initialStackSymbol);
	}

	public DpaOptions withInitialStackSymbol(Character c) {
		return new DpaOptions(acceptByEmptyStack, acceptByAcceptingState, c);
	}
}
