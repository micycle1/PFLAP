package com.github.micycle1.commands;

import java.util.ArrayList;
import java.util.List;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.main.AppContext;

public final class deleteTransition implements Command {

	private final ArrayList<Transition> transitions;

	/**
	 * Takes the model transitions directly; the caller translates its graphical arrow into them at
	 * the UI boundary.
	 */
	public deleteTransition(List<Transition> transitions) {
		this.transitions = new ArrayList<>(transitions);
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.model().deleteTransition(transitions);
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.model().addTransition(transitions);
	}

	@Override
	public String description() {
		return "Delete Transition: " + transitions.get(0).toString();
	}
}
