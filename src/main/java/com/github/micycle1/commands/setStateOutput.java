package com.github.micycle1.commands;

import com.github.micycle1.main.AppContext;

/**
 * Sets the symbol a Moore machine emits on entering a state. Unlike relabelling and resizing this
 * one is part of the automaton: it changes what the machine outputs.
 */
public final class setStateOutput implements Command {

	private final int id;
	private final String oldOutput, newOutput;

	public setStateOutput(AppContext ctx, int id, String newOutput) {
		this.id = id;
		this.newOutput = newOutput;
		oldOutput = ctx.model().getStateOutput(id);
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.model().setStateOutput(id, newOutput);
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.model().setStateOutput(id, oldOutput);
	}

	@Override
	public String description() {
		return "Set State Output: " + id + " -> " + newOutput;
	}
}
