package com.github.micycle1.automaton.machines;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.automaton.Machine;
import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.RunResult;
import com.github.micycle1.automaton.StepResult;

/**
 * <b>Moore Machine</b>
 * <p>Each transition specifies only a symbol to consume.
 * Unlike other machines, states must specify an output symbol.
 * Transitioning from a state appends its output symbol to the machine output.
 */

public final class Moore implements Machine {

	private Integer stepIndex, stepState;
	private String output, stepInput;

	public Moore() {
	}

	@Override
	public RunResult run(String input) {

		int s = AutomatonModel.getInitialState();
		char symbol;
		output = "";

		while (!(input.isEmpty())) {
			symbol = input.charAt(0);
			boolean ok = false;
			for (Transition t : AutomatonModel.transitionGraph.outEdges(s)) {
				if (t.getSymbol() == symbol) {
					input = input.substring(1);
					s = t.head;
					// BUG (preserved): run() appends the DESTINATION state's output symbol, while
					// stepForward() appends the SOURCE state's. The two paths disagree.
					output += AutomatonModel.getStateOutput(s);
					ok = true;
					break;
				}
			}
			if (!ok) {
				break;
			}
		}
		return new RunResult(Outcome.COMPLETE, output);
	}

	@Override
	public StepResult beginStep(String input) {
		stepState = AutomatonModel.getInitialState();
		stepInput = input;
		output = "";
		stepIndex = 0;
		return StepResult.running(stepState).withOutput(output);
	}

	@Override
	public StepResult stepForward() {
		Integer prevState = stepState;

		if (stepIndex < stepInput.length()) {
			char symbol = stepInput.charAt(stepIndex);

			boolean ok = false;
			for (Transition t : AutomatonModel.transitionGraph.outEdges(prevState)) {
				if (t.getSymbol() == symbol) {
					stepState = t.head;
					// BUG (preserved): the SOURCE state's output symbol -- see run().
					output += AutomatonModel.getStateOutput(prevState);
					ok = true;
					break;
				}
			}
			if (!ok) {
				return StepResult.terminated(stepState, false).withOutput(output);
			}
			stepIndex++;
			return StepResult.running(stepState).withOutput(output);

		} else {
			StepResult r = StepResult.terminated(prevState, true).withOutput(output);
			stepState = prevState;
			return r;
		}
	}

	@Override
	public StepResult stepBackward(Integer s) {
		stepIndex--;
		output = output.substring(0, output.length() - AutomatonModel.getStateOutput(s).length());
		stepState = s;
		return StepResult.running(stepState).withOutput(output);
	}

	public String getOutput() {
		return output;
	}

}
