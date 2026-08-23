package com.github.micycle1.automaton.machines;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.automaton.Machine;
import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.RunResult;
import com.github.micycle1.automaton.StepResult;

/**
 * <b>Mealy Machine</b>
 * <p>Each transition specifies an input and output symbol.
 * An output tape is built up as the machine transitions.
 */
public final class Mealy implements Machine {

	private String output = "", stepInput;
	private Integer stepState, stepIndex;

	private final AutomatonModel model;

	public Mealy(AutomatonModel model) {
		this.model = model;
	}

	@Override
	public RunResult run(String input) {

		int s = model.getInitialState();
		char symbol;
		output = "";

		while (!(input.isEmpty())) {
			symbol = input.charAt(0);
			boolean ok = false;
			for (Transition t : model.outEdges(s)) {
				if (t.getSymbol() == symbol) {
					output += t.getStackPush();
					input = input.substring(1);
					s = t.head;
					ok = true;
					break;
				}
			}
			if (!ok) {
				// BUG (preserved): a machine stuck on an invalid transition reports COMPLETE, so it
				// is indistinguishable from one that consumed the whole input.
				return new RunResult(Outcome.COMPLETE, output);
			}
		}
		return new RunResult(Outcome.COMPLETE, output);
	}

	@Override
	public StepResult beginStep(String input) {
		stepState = model.getInitialState();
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
			for (Transition t : model.outEdges(prevState)) {
				if (t.getSymbol() == symbol) {
					output += t.getStackPush();
					stepState = t.head;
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
		for (Transition t : model.edgesConnecting(s, stepState)) {
			if (t.getSymbol() == stepInput.charAt(stepIndex) && t.getTail().equals(s)) {
				output = output.substring(0, output.length() - t.getStackPush().length());
				break;
			}
		}
		stepState = s;
		return StepResult.running(stepState).withOutput(output);
	}

	public String getOutput() {
		return output;
	}

}
