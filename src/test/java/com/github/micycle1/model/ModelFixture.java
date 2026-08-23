package com.github.micycle1.model;

/**
 * Builds a machine in the (still static) {@link Model}, headlessly -- no PFLAP, no View, no
 * controlP5. Every test starts by resetting the model, so tests must not run in parallel; surefire
 * is pinned to a single reused fork for that reason.
 */
public final class ModelFixture {

	private ModelFixture() {
	}

	/**
	 * Resets the model and installs the given machine.
	 */
	public static <T extends Machine> T with(T machine) {
		Model.reset(machine);
		return machine;
	}

	/**
	 * Adds a state and returns its ID.
	 */
	public static int state() {
		int id = Model.getNextIdAndInc();
		Model.addState(id);
		return id;
	}

	/**
	 * Adds {@code n} states, returning their IDs in order.
	 */
	public static int[] states(int n) {
		int[] ids = new int[n];
		for (int i = 0; i < n; i++) {
			ids[i] = state();
		}
		return ids;
	}

	public static void initial(int id) {
		Model.setInitialState(id);
	}

	public static void accepting(int id) {
		Model.acceptingStates.add(id);
	}

	/**
	 * Sets a state's output symbol (Moore).
	 */
	public static void output(int id, String output) {
		Model.setStateOutput(id, output);
	}

	/**
	 * A transition consuming {@code symbol}, with no stack or output payload.
	 */
	public static void transition(int tail, int head, char symbol) {
		transition(tail, head, symbol, Symbols.LAMBDA, "");
	}

	/**
	 * A transition consuming {@code symbol}. {@code push} doubles as the Mealy output symbol.
	 */
	public static void transition(int tail, int head, char symbol, char pop, String push) {
		// LogicalTransition's constructor takes (head, tail) in that order.
		Model.addTransition(new LogicalTransition(head, tail, symbol, pop, push));
	}

	public static void dpaOptions(boolean acceptByEmptyStack, boolean acceptByAcceptingState, Character initialStackSymbol) {
		Model.setDpaOptions(new DpaOptions(acceptByEmptyStack, acceptByAcceptingState, initialStackSymbol));
	}
}
