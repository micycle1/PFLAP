package com.github.micycle1.machines;

import com.github.micycle1.model.LogicalTransition;
import com.github.micycle1.model.Machine;
import com.github.micycle1.model.Model;
import com.github.micycle1.model.Outcome;
import com.github.micycle1.model.RunResult;
import com.github.micycle1.model.StepResult;

/**
 * <b>Mealy Machine</b>
 * <p>Each transition specifies an input and output symbol.
 * An output tape is built up as the machine transitions.
 */
public final class Mealy implements Machine {

	private String output = "", stepInput;
	private Integer stepState, stepIndex;

	public Mealy() {
	}

	@Override
	public RunResult run(String input) {

		int s = Model.getInitialState();
		char symbol;
		output = "";

		while (!(input.isEmpty())) {
			symbol = input.charAt(0);
			boolean ok = false;
			for (LogicalTransition t : Model.transitionGraph.outEdges(s)) {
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
		stepState = Model.getInitialState();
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
			for (LogicalTransition t : Model.transitionGraph.outEdges(prevState)) {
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
		for (LogicalTransition t : Model.transitionGraph.edgesConnecting(s, stepState)) {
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
