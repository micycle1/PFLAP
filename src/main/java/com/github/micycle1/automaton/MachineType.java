package com.github.micycle1.automaton;

import java.util.List;

import com.github.micycle1.automaton.machines.DFA;
import com.github.micycle1.automaton.machines.DPA;
import com.github.micycle1.automaton.machines.Mealy;
import com.github.micycle1.automaton.machines.Moore;

/**
 * The kinds of machine PFLAP can simulate. Replaces the old PFLAP.modes enum, so that the machine
 * taxonomy lives with the machines rather than in the sketch.
 * <p>
 * The per-type differences the UI cares about are answered here, rather than by a switch over the
 * current mode repeated at every site that needs one. These answers are data -- field lists, label
 * text -- never widgets, so the model layer stays free of the GUI.
 */
public enum MachineType {

	/**
	 * Deterministic finite automaton: transitions carry an input symbol only.
	 */
	DFA,
	/**
	 * Deterministic pushdown automaton: transitions also pop and push stack symbols.
	 */
	DPA,
	/**
	 * Mealy machine: transitions also carry an output symbol.
	 */
	MEALY,
	/**
	 * Moore machine: transitions carry an input symbol; the output symbol belongs to the state.
	 */
	MOORE;

	/**
	 * The values a user is prompted for when creating a transition, in order.
	 */
	public enum EntryField {
		SYMBOL, POP, PUSH
	}

	/**
	 * Builds the machine for this type, bound to the model it runs over.
	 */
	public Machine create(AutomatonModel model) {
		switch (this) {
			case DFA :
				return new DFA(model);
			case DPA :
				return new DPA(model);
			case MEALY :
				return new Mealy(model);
			default :
				return new Moore(model);
		}
	}

	/**
	 * Whether the machine has a stack, and so needs an initial stack symbol before running.
	 */
	public boolean usesStack() {
		return this == DPA;
	}

	/**
	 * Whether states carry their own output symbol (Moore only).
	 */
	public boolean hasStateOutput() {
		return this == MOORE;
	}

	/**
	 * Whether the machine writes an output tape instead of accepting or rejecting.
	 */
	public boolean isTransducer() {
		return this == MEALY || this == MOORE;
	}

	public List<EntryField> entryFields() {
		switch (this) {
			case DPA :
				return List.of(EntryField.SYMBOL, EntryField.POP, EntryField.PUSH);
			case MEALY :
				return List.of(EntryField.SYMBOL, EntryField.PUSH);
			default :
				return List.of(EntryField.SYMBOL);
		}
	}

	/**
	 * How a transition is labelled on its arrow.
	 */
	public String transitionLabel(Transition t) {
		switch (this) {
			case DPA :
				return t.getSymbol() + " ; " + t.getStackPop() + "/" + t.getStackPush();
			case MEALY :
				return t.getSymbol() + " ; " + t.getStackPush();
			default :
				return String.valueOf(t.getSymbol());
		}
	}

	/**
	 * The extra line shown under the remaining input while stepping, or {@code null} when the machine
	 * has nothing more to show.
	 */
	public String stepStatusLine(StepSession session) {
		switch (this) {
			case DPA :
				return "Stack: [" + session.getStack() + "]";
			case MEALY :
			case MOORE :
				return "Output: [" + session.getOutput() + "]";
			default :
				return null;
		}
	}
}
