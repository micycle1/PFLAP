package com.github.micycle1.automaton;

import com.github.micycle1.automaton.machines.DFA;
import com.github.micycle1.automaton.machines.DPA;
import com.github.micycle1.automaton.machines.Mealy;
import com.github.micycle1.automaton.machines.Moore;

/**
 * Builds the machine for a {@link MachineType}, bound to the model it runs over. This used to be a
 * switch inside the Processing sketch's reset().
 */
public final class MachineFactory {

	private MachineFactory() {
		throw new AssertionError();
	}

	public static Machine create(MachineType type, AutomatonModel model) {
		switch (type) {
			case DFA :
				return new DFA(model);
			case DPA :
				return new DPA(model);
			case MEALY :
				return new Mealy(model);
			case MOORE :
				return new Moore(model);
			default :
				throw new IllegalArgumentException("Unknown machine type: " + type);
		}
	}
}
