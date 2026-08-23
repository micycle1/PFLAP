package com.github.micycle1.automaton;

/**
 * The kinds of machine PFLAP can simulate. Replaces the old PFLAP.modes enum, so that the machine
 * taxonomy lives with the machines rather than in the sketch.
 */
public enum MachineType {
	DFA, DPA, MEALY, MOORE;
}
