package com.github.micycle1.main;

import java.io.InvalidClassException;
import java.io.Serializable;
import java.util.Set;

import com.github.micycle1.automaton.ModelSnapshot;
import com.github.micycle1.automaton.Transition;
import com.github.micycle1.transitionView.ViewLayout;

/**
 * What a .dat file contains: the automaton, where it is drawn, and a version so that an
 * incompatible file can be reported rather than half-loaded.
 * <p>
 * Undo history is deliberately not saved. It used to be, and loading replayed it to rebuild the
 * model; the model is now saved directly.
 */
public record SaveFile(int formatVersion, ModelSnapshot model, ViewLayout layout) implements Serializable {

	public static final int CURRENT_VERSION = 2;

	public SaveFile(ModelSnapshot model, ViewLayout layout) {
		this(CURRENT_VERSION, model, layout);
	}

	/**
	 * Checks that this file describes an automaton that can actually be drawn, before any of it is
	 * installed. {@link ApplicationController#load} resets the live machine as its first act, so a
	 * defect found later would leave the user with a half-loaded automaton -- or with a
	 * view/model desync that only surfaces as an exception out of the draw loop.
	 * <p>
	 * Deserialisation itself guarantees only that the types line up; nothing stops a truncated or
	 * hand-edited file from naming a state that has no node, or an edge with no endpoint.
	 *
	 * @throws InvalidClassException describing the first problem found
	 */
	public void validate() throws InvalidClassException {
		if (formatVersion != CURRENT_VERSION) {
			throw new InvalidClassException("save format version " + formatVersion + ", expected " + CURRENT_VERSION);
		}
		if (model == null || layout == null || model.type() == null || model.stateOutputs() == null
				|| model.transitions() == null || model.acceptingStates() == null || layout.nodes() == null) {
			throw new InvalidClassException("save file is missing a required section");
		}

		Set<Integer> states = model.stateOutputs().keySet();
		Set<Integer> nodes = layout.nodes().keySet();
		if (!states.equals(nodes)) {
			throw new InvalidClassException("every state must have exactly one drawn node; model has " + states
					+ " but the layout has " + nodes);
		}
		for (Transition t : model.transitions()) {
			// Guava's addEdge silently creates a missing endpoint, so an edge naming an unknown
			// state would quietly invent a state with nothing drawing it.
			if (!states.contains(t.getTail()) || !states.contains(t.getHead())) {
				throw new InvalidClassException("transition " + t + " joins a state that does not exist");
			}
		}
		if (!states.containsAll(model.acceptingStates())) {
			throw new InvalidClassException("accepting states " + model.acceptingStates() + " are not all states");
		}
		if (model.initialState() != -1 && !states.contains(model.initialState())) {
			throw new InvalidClassException("initial state " + model.initialState() + " does not exist");
		}
		for (Integer id : states) {
			if (id >= model.nextStateID()) {
				throw new InvalidClassException("state " + id + " was allocated at or beyond the next free ID "
						+ model.nextStateID() + "; loading it would hand out a duplicate");
			}
		}
	}
}
