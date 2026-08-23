package com.github.micycle1.automaton;

import java.io.Serializable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A serialisable picture of an automaton: everything a machine needs, and nothing about how it is
 * drawn.
 * <p>
 * This replaces the previous save format, which serialised the graphical p5.State objects and a log
 * of undo commands, then rebuilt the model by replaying that log on load. The model is now saved
 * directly, so loading no longer depends on the shape of the command classes.
 *
 * @param stateOutputs every state's ID, mapped to its Moore output symbol ("" when unset)
 */
public record ModelSnapshot(MachineType type, Map<Integer, String> stateOutputs, List<Transition> transitions,
		int initialState, Set<Integer> acceptingStates, DpaOptions dpaOptions, int nextStateID)
		implements Serializable {

	public static ModelSnapshot of(MachineType type, AutomatonModel model) {
		Map<Integer, String> outputs = new HashMap<>();
		for (Integer id : model.getStates()) {
			outputs.put(id, model.getStateOutput(id));
		}
		return new ModelSnapshot(type, outputs, List.copyOf(model.getTransitions()), model.getInitialState(),
				new HashSet<>(model.getAcceptingStates()), model.getDpaOptions(), model.getNextStateID());
	}

	/**
	 * Repopulates an already-reset model from this snapshot.
	 */
	public void restore(AutomatonModel model) {
		stateOutputs.forEach((id, output) -> {
			model.addState(id);
			model.setStateOutput(id, output);
		});
		model.addTransition(transitions);
		model.setInitialState(initialState);
		acceptingStates.forEach(s -> model.setAccepting(s, true));
		model.setDpaOptions(dpaOptions);
		model.setnextStateID(nextStateID);
	}
}
