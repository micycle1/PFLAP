package com.github.micycle1.commands;

import com.github.micycle1.main.AppContext;

/**
 * A pure-view command: the label is what the node is called on screen, not part of the automaton.
 * Like {@link moveState} it names the node by model ID and resolves it through the view.
 */
public final class relabelState implements Command {

	private final int id;
	private final String oldLabel, newLabel;

	public relabelState(AppContext ctx, int id, String newLabel) {
		this.id = id;
		this.newLabel = newLabel;
		oldLabel = ctx.view().getStateByID(id).getLabel();
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.view().getStateByID(id).setLabel(newLabel);
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.view().getStateByID(id).setLabel(oldLabel);
	}

	@Override
	public String description() {
		return "Relabel State " + id + " to " + newLabel;
	}
}
