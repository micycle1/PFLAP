package com.github.micycle1.commands;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;

import com.github.micycle1.main.AppContext;
import com.github.micycle1.p5.AbstractArrow;
import com.github.micycle1.p5.State;

/**
 * Container object for multiple Commands, such as when multiple states are
 * deleted/moved at once.
 * <p>
 * Allows a single undo/redo action to undo/redo many different Commands.
 */
public final class Batch implements Command {

	private final ArrayList<Command> commandBatch;

	public Batch(ArrayList<Command> batch) {
		commandBatch = batch;
	}

	public Batch(Command... batch) {
		commandBatch = new ArrayList<>();
		commandBatch.addAll(Arrays.asList(batch));
	}

	@Override
	public void execute(AppContext ctx) {
		commandBatch.forEach(c -> c.execute(ctx));
	}

	@Override
	public void undo(AppContext ctx) {
		commandBatch.forEach(c -> c.undo(ctx));
	}

	@Override
	public String description() {
		return "Command batch of size " + commandBatch.size();
	}

	/**
	 * Include description of child Commands.
	 */
	public String extendedDescription() {
		StringBuilder sb = new StringBuilder();
		commandBatch.forEach(c -> sb.append(c.description() + "\n"));
		return "Command batch of size " + commandBatch.size() + "{ " + sb.toString() + " }";
	}

	/**
	 * Creates a an ArrayList of Commands; suitable for input into a Batch instance.
	 * @param states HashSet of {@link State States} to be deleted.
	 * @return ArrayList of {@link deleteState} Commands.
	 */
	public static ArrayList<Command> createDeleteBatch(AppContext ctx, Set<Integer> states) {
		ArrayList<Command> tempCommands = new ArrayList<Command>();
		// Copy first: deleting mutates the model's own node set.
		for (Integer s : new ArrayList<>(states)) {
			tempCommands.add(new deleteState(ctx, s));
		}
		return tempCommands;
	}

	/**
	 * Creates a an ArrayList of Commands; suitable for input into a Batch instance.
	 * @param states HashSet of {@link State States} to be moved.
	 * @return ArrayList of {@link moveState} Commands.
	 */
	public static ArrayList<Command> createMoveBatch(AppContext ctx, Set<Integer> states) {
		ArrayList<Command> tempCommands = new ArrayList<Command>();
		for (Integer s : states) {
			// BUG (preserved): oldPosition is the node's CURRENT position, which moveState also
			// reads as its newPos, so a batched move records old == new and cannot be undone.
			tempCommands.add(new moveState(ctx, s, ctx.view().getStateByID(s).getPosition()));
		}
		return tempCommands;
	}

	/**
	 * Creates a an ArrayList of Commands; suitable for input into a Batch instance.
	 * @param arrows Arraylist of {@link ArrowOld Arrows} to be deleted.
	 * @return ArrayList of {@link deleteTransition} Commands.
	 */
	public static ArrayList<Command> createDeleteTransitionBatch(ArrayList<AbstractArrow> arrows) {
		ArrayList<Command> tempCommands = new ArrayList<Command>();
		for (AbstractArrow a : arrows) {
			tempCommands.add(new deleteTransition(a.transitions));
		}
		return tempCommands;
	}
}
