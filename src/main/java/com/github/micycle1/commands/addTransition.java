package com.github.micycle1.commands;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.main.AppContext;

public final class addTransition implements Command {

	private final Transition t;

	public addTransition(Transition t) {
		this.t = t;
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.model().addTransition(t);
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.model().deleteTransition(t);
	}

	@Override
	public String description() {
		return "Add Transition: " + t.toString();
	}
}
