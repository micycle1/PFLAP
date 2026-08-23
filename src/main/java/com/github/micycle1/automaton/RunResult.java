package com.github.micycle1.automaton;

/**
 * The result of a fast-run. Returned by the machine rather than pushed into the GUI, so that
 * machines need not know a GUI exists.
 *
 * @param outcome the verdict
 * @param output the output tape for transducers (Mealy/Moore); empty otherwise
 */
public record RunResult(Outcome outcome, String output) {

	public static RunResult of(Outcome outcome) {
		return new RunResult(outcome, "");
	}
}
