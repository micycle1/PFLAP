package com.github.micycle1.automaton.machines;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.automaton.Machine;
import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.RunResult;
import com.github.micycle1.automaton.StepResult;

/**
 * <p><b>Deterministic Finite Automaton</b></p>
 * Accepts iff accepting state and input consumed
 */
public class DFA implements Machine {

	private int stepState;
	private String stepInput;
	private int stepIndex; // index to slice stepinput

	public DFA() {
	}

	@Override
	public RunResult run(String input) { // todo lambda

		int s = AutomatonModel.getInitialState();
		char symbol;

		while (!(input.isEmpty())) {
			symbol = input.charAt(0);
			boolean ok = false;
			for (Transition t : AutomatonModel.transitionGraph.outEdges(s)) {
				if (t.getSymbol() == symbol) {
					input = input.substring(1);
					s = t.head;
					ok = true;
					break;
				}
			}
			if (!ok) {
				return RunResult.of(Outcome.FAIL);
			}
		}
		if (AutomatonModel.acceptingStates.contains(s)) {
			return RunResult.of(Outcome.SUCCESS);
		} else {
			return RunResult.of(Outcome.NOTACCEPTING);
		}
	}

	@Override
	public StepResult beginStep(String input) {
		stepState = AutomatonModel.getInitialState();
		stepInput = input;
		stepIndex = 0;
		return StepResult.running(stepState);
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
					ok = true;
					break;
				}
			}
			if (!ok) {
				return StepResult.terminated(stepState, false);
			}
			stepIndex++;
			return StepResult.running(stepState);

		} else {
			StepResult r = StepResult.terminated(prevState, AutomatonModel.isAccepting(stepState));
			stepState = prevState;
			return r;
		}
	}

	@Override
	public StepResult stepBackward(Integer s) {
		stepState = s;
		stepIndex--;
		return StepResult.running(stepState);
	}
}
