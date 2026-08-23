package com.github.micycle1.commands;

import com.github.micycle1.automaton.AutomatonModel;

public class toggleAccepting implements Command {
	
	private final int s;
	
	public toggleAccepting(int s) {
		this.s = s;
	}

	@Override
	public void execute() {
		if (AutomatonModel.acceptingStates.contains(s)) {
			AutomatonModel.acceptingStates.remove(s);
		}
		else {
			AutomatonModel.acceptingStates.add(s);
		}
	}

	@Override
	public void undo() {
		if (AutomatonModel.acceptingStates.contains(s)) {
			AutomatonModel.acceptingStates.remove(s);
		}
		else {
			AutomatonModel.acceptingStates.add(s);
		}
	}

	@Override
	public String description() {
		return "Toggle Accepting: " + s;
	}

}
