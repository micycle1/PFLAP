package com.github.micycle1.automaton;

/**
 * The result of a single step. Returned by the machine rather than pushed into the GUI, replacing
 * the old {@code Step.setMachineOutcome(boolean)} / {@code Step.setStack(String)} back-calls.
 *
 * @param state the machine's state after the step
 * @param terminated whether the machine reached a verdict on this step
 * @param accepted the verdict; meaningless unless {@code terminated}
 * @param stack the stack rendering for pushdown automata; {@code null} for machines without a stack
 * @param output the output tape so far for transducers; empty otherwise
 */
public record StepResult(int state, boolean terminated, boolean accepted, String stack, String output) {

	/**
	 * A step that did not reach a verdict.
	 */
	public static StepResult running(int state) {
		return new StepResult(state, false, false, null, "");
	}

	/**
	 * A step that reached a verdict.
	 */
	public static StepResult terminated(int state, boolean accepted) {
		return new StepResult(state, true, accepted, null, "");
	}

	public StepResult withStack(String stack) {
		return new StepResult(state, terminated, accepted, stack, output);
	}

	public StepResult withOutput(String output) {
		return new StepResult(state, terminated, accepted, stack, output);
	}
}
