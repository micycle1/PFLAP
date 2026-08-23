package com.github.micycle1.automaton;

/**
 * A machine that runs over the model's transition graph.
 * <p>
 * Implementations must be free of any GUI dependency: results are returned, never pushed into a
 * view.
 */
public interface Machine {

	/**
	 * Run the machine to completion on the input.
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
	 * Revert the machine to a previous state.
	 *
	 * @param s the previous state
	 * @return the machine's restored state, plus any stack/output
	 */
	StepResult stepBackward(Integer s);
}
