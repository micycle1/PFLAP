package com.github.micycle1.automaton.machines;

import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.Transition;

/**
 * <b>Moore Machine</b>
 * <p>
 * Transitions specify only a symbol to consume; the output symbol belongs to the state. The output
 * tape is the output of every state the machine occupies, starting with the initial one -- so an
 * input of n symbols produces n+1 output symbols.
 */
public final class Moore extends AbstractMachine {

	public Moore(AutomatonModel model) {
		super(model);
	}

	@Override
	protected void seed() {
		output = model.getStateOutput(state);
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
		output += model.getStateOutput(t.getHead());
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
