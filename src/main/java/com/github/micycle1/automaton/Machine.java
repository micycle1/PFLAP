package com.github.micycle1.automaton;

/**
 * A machine that runs over the model's transition graph.
 * <p>
 * Implementations must be free of any GUI dependency: results are returned, never pushed into a
 * view.
 */
public interface Machine {

	/**
	 * Run the machine to completion on the input. Reports {@link Outcome#FAIL} if the input could
	 * not be consumed in full.
	 */
	RunResult run(String input);

	/**
	 * Prepare for a stepping sequence over the input.
	 *
	 * @return the machine's initial state, plus any stack/output to display before the first step
	 */
	StepResult beginStep(String input);

	/**
	 * Advance one symbol.
	 *
	 * @return the machine's state after the step, plus any verdict/stack/output
	 */
	StepResult stepForward();

	/**
	 * Undo the last forward step, restoring the state, the stack and the output tape exactly. Does
	 * nothing at the start of the input.
	 *
	 * @return the machine's restored state, plus any stack/output
	 */
	StepResult stepBackward();

	/**
	 * Whether two transitions out of the same state make it non-deterministic -- that is, whether
	 * both could fire on the same input. Determinism depends on what the machine inspects, so each
	 * machine decides: a DFA looks only at the input symbol, a DPA also at the stack top.
	 */
	default boolean conflicts(Transition existing, Transition candidate) {
		return existing.getSymbol() == candidate.getSymbol();
	}
}
