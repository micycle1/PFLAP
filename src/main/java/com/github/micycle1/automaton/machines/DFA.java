package com.github.micycle1.automaton.machines;

import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.Transition;

/**
 * <p><b>Deterministic Finite Automaton</b></p>
 * Accepts iff the input is consumed and the machine ends in an accepting state.
 */
public class DFA extends AbstractMachine {

	public DFA(AutomatonModel model) {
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
	protected boolean isAccepted() {
		return model.isAccepting(state);
	}

	@Override
	protected Outcome completedOutcome() {
		return isAccepted() ? Outcome.SUCCESS : Outcome.NOTACCEPTING;
	}
}
