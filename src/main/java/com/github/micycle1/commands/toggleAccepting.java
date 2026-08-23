package com.github.micycle1.commands;

import com.github.micycle1.main.AppContext;

public class toggleAccepting implements Command {

	private final int s;

	public toggleAccepting(int s) {
		this.s = s;
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.model().toggleAccepting(s);
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.model().toggleAccepting(s);
	}

	@Override
	public String description() {
		return "Toggle Accepting: " + s;
	}

}
