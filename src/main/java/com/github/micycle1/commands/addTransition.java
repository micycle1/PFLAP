package com.github.micycle1.commands;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.automaton.AutomatonModel;

public final class addTransition implements Command {

	private final Transition t;
	
	public addTransition(Transition t) {
		this.t = t;
	}

	@Override
	public void execute() {
		AutomatonModel.addTransition(t);
	}

	@Override
	public void undo() {
		AutomatonModel.deleteTransition(t);
	}

	@Override
	public String description() {
		return "Add Transition: " + t.toString();
	}
}
