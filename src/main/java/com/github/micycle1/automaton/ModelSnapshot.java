package com.github.micycle1.automaton;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A serialisable picture of an automaton: everything a machine needs, and nothing about how it is
 * drawn.
 * <p>
 * This replaces the previous save format, which serialised the graphical p5.State objects and a log
 * of undo commands, then rebuilt the model by replaying that log on load. The model is now saved
 * directly, so loading no longer depends on the shape of the command classes.
 */
public record ModelSnapshot(MachineType type, List<StateRecord> states, List<TransitionRecord> transitions,
		int initialState, Set<Integer> acceptingStates, DpaOptions dpaOptions, int nextStateID)
		implements Serializable {

	/**
	 * @param output the state's Moore output symbol
	 */
	public record StateRecord(int id, String output) implements Serializable {
	}

	public record TransitionRecord(int tail, int head, char symbol, char stackPop, String stackPush)
			implements Serializable {
	}

	public static ModelSnapshot of(MachineType type, AutomatonModel model) {
		List<StateRecord> states = new ArrayList<>();
		for (Integer id : model.getStates()) {
			states.add(new StateRecord(id, model.getStateOutput(id)));
		}
		List<TransitionRecord> transitions = new ArrayList<>();
		for (Transition t : model.getTransitions()) {
			transitions.add(new TransitionRecord(t.getTail(), t.getHead(), t.getSymbol(), t.getStackPop(),
					t.getStackPush()));
		}
		return new ModelSnapshot(type, states, transitions, model.getInitialState(),
				new HashSet<>(model.getAcceptingStates()), model.getDpaOptions(), model.getNextStateID());
	}

	/**
	 * Repopulates an already-reset model from this snapshot.
	 */
	public void restore(AutomatonModel model) {
		for (StateRecord s : states) {
			model.addState(s.id());
			model.setStateOutput(s.id(), s.output());
		}
		List<Transition> edges = new ArrayList<>();
		for (TransitionRecord t : transitions) {
			edges.add(new Transition(t.head(), t.tail(), t.symbol(), t.stackPop(), t.stackPush()));
		}
		model.addTransition(edges);
		model.setInitialState(initialState);
		acceptingStates.forEach(s -> model.setAccepting(s, true));
		model.setDpaOptions(dpaOptions);
		model.setnextStateID(nextStateID);
	}
}
