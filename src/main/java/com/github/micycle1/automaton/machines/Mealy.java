package com.github.micycle1.automaton.machines;

import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.Transition;

/**
 * <b>Mealy Machine</b>
 * <p>
 * Each transition specifies an input and an output symbol. Taking a transition appends its output
 * symbol to the output tape, so the output depends on the transition taken.
 */
public final class Mealy extends AbstractMachine {

	public Mealy(AutomatonModel model) {
		super(model);
	}

	@Override
	protected Transition findTransition(int from, char symbol) {
		for (Transition t : model.outEdges(from)) {
			if (t.getSymbol() == symbol) {
				return t;
			}
		}
		return null;
	}

	@Override
	protected void applyEffects(Transition t) {
		output += t.getStackPush();
	}

	@Override
	protected boolean isAccepted() {
		return true; // a transducer writes a tape; it does not accept or reject
	}

	@Override
	protected Outcome completedOutcome() {
		return Outcome.COMPLETE;
	}

	public String getOutput() {
		return output;
	}
}
