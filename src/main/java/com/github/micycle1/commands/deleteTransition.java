package com.github.micycle1.commands;

import java.util.ArrayList;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.automaton.AutomatonModel;

import com.github.micycle1.p5.AbstractArrow;

public final class deleteTransition implements Command {

	private final ArrayList<Transition> transitions;

	public deleteTransition(AbstractArrow a) {
		this.transitions = a.transitions;
	}

	@Override
	public void execute() {
		AutomatonModel.deleteTransition(transitions);
	}

	@Override
	public void undo() {
		AutomatonModel.addTransition(transitions);
	}

	@Override
	public String description() {
		return "Delete Transition: " + transitions.get(0).toString();
	}
}
