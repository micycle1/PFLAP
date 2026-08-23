package com.github.micycle1.automaton.machines;

import static com.github.micycle1.automaton.Symbols.LAMBDA;

import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.DpaOptions;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.Transition;

/**
 * <p><b>Deterministic Pushdown Automaton</b>
 * <p>
 * Accepts on an accepting state, on an empty stack, or either, according to {@link DpaOptions}.
 * <p>
 * The stack is a stack: the last symbol pushed is the first popped. A push string is written
 * top-first, so pushing "AB" leaves A above B.
 */
public class DPA extends AbstractMachine {

	public DPA(AutomatonModel model) {
		super(model);
	}

	private DpaOptions options() {
		return model.getDpaOptions();
	}

	@Override
	protected boolean usesStack() {
		return true;
	}

	@Override
	protected void seed() {
		Character initial = options().initialStackSymbol();
		if (initial != null) {
			stack.push(initial);
		}
	}

	@Override
	protected Transition findTransition(int from, char symbol) {
		Character top = stack.peek();
		for (Transition t : model.outEdges(from)) {
			if (t.getSymbol() != symbol) {
				continue;
			}
			// A lambda pop inspects nothing, so it applies whatever the stack holds -- including
			// nothing at all.
			if (t.getStackPop() == LAMBDA || (top != null && t.getStackPop() == top.charValue())) {
				return t;
			}
		}
		return null;
	}

	@Override
	protected void applyEffects(Transition t) {
		if (t.getStackPop() != LAMBDA) {
			stack.poll();
		}
		String push = t.getStackPush();
		// Back to front, so the leftmost character of the push string ends up on top.
		for (int i = push.length() - 1; i >= 0; i--) {
			char c = push.charAt(i);
			if (c != LAMBDA) {
				stack.push(c);
			}
		}
	}

	@Override
	protected boolean isAccepted() {
		DpaOptions options = options();
		return (options.acceptByAcceptingState() && model.isAccepting(state))
				|| (options.acceptByEmptyStack() && stack.isEmpty());
	}

	@Override
	protected Outcome completedOutcome() {
		return isAccepted() ? Outcome.SUCCESS : Outcome.NOTACCEPTING;
	}

	@Override
	public boolean conflicts(Transition existing, Transition candidate) {
		if (existing.getSymbol() != candidate.getSymbol()) {
			return false;
		}
		// Determinism is about which transition can fire, so two transitions clash when their pop
		// symbols can both match the same stack top. A lambda pop matches every top.
		return existing.getStackPop() == candidate.getStackPop() || existing.getStackPop() == LAMBDA
				|| candidate.getStackPop() == LAMBDA;
	}
}
