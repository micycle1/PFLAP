package com.github.micycle1.commands;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.main.AppContext;

/**
 * Deletes one or more states, and everything that referred to them.
 * <p>
 * This is a single command rather than one per state on purpose. Undoing a set of separate
 * per-state deletions restores each state together with its edges, so the first state restored can
 * carry an edge to a state that does not exist again yet -- Guava then silently re-adds that node
 * without the view hearing about it, leaving a model state with no graphical node. Restoring every
 * state first, and only then the transitions, cannot get that wrong whatever the order.
 */
public final class deleteStates implements Command {

	private final Set<Integer> states;
	private final List<Transition> affectedTransitions = new ArrayList<>();
	private final Set<Integer> wereAccepting = new LinkedHashSet<>();
	private final int wasInitial;

	public deleteStates(AppContext ctx, Set<Integer> states) {
		// Copied: the caller may well be passing the model's own live node set.
		this.states = new LinkedHashSet<>(states);
		// Captured now, while the states still have their edges and marks, so undo can put them back.
		for (Integer s : this.states) {
			for (Transition t : ctx.model().getConnectingTransitions(s)) {
				if (!affectedTransitions.contains(t)) {
					affectedTransitions.add(t);
				}
			}
			if (ctx.model().isAccepting(s)) {
				wereAccepting.add(s);
			}
		}
		wasInitial = this.states.contains(ctx.model().getInitialState()) ? ctx.model().getInitialState() : -1;
	}

	@Override
	public void execute(AppContext ctx) {
		states.forEach(ctx.model()::deleteState);
	}

	@Override
	public void undo(AppContext ctx) {
		states.forEach(ctx.model()::addState);
		ctx.model().addTransition(affectedTransitions);
		wereAccepting.forEach(s -> ctx.model().setAccepting(s, true));
		if (wasInitial != -1) {
			ctx.model().setInitialState(wasInitial);
		}
	}

	@Override
	public String description() {
		return states.size() == 1 ? "Deleted State " + states.iterator().next()
				: "Deleted " + states.size() + " States";
	}
}
