package com.github.micycle1.commands;

import java.util.ArrayList;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.main.AppContext;

public final class deleteState implements Command {

	private final int s;
	private final ArrayList<Transition> affectedTransitions;

	public deleteState(AppContext ctx, int s) {
		this.s = s;
		// Captured now, while the state still has its edges, so undo can put them back.
		affectedTransitions = ctx.model().getConnectingTransitions(s);
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.model().deleteState(s);
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.model().addState(s);
		ctx.model().addTransition(affectedTransitions);
	}

	@Override
	public String description() {
		return "Deleted State " + s;
	}

}
