package com.github.micycle1.automaton;

/**
 * Builds an automaton headlessly -- no PFLAP, no View, no controlP5. Each fixture owns its own
 * {@link AutomatonModel}, so tests share no state and could run in parallel.
 */
public final class ModelFixture {

	private final AutomatonModel model = new AutomatonModel();

	private ModelFixture() {
	}

	/**
	 * A fresh, empty automaton with a machine of the given type installed.
	 */
	public static ModelFixture of(MachineType type) {
		ModelFixture f = new ModelFixture();
		f.model.reset(MachineFactory.create(type, f.model));
		return f;
	}

	public AutomatonModel model() {
		return model;
	}

	/**
	 * The installed machine, cast to the caller's expected type.
	 */
	@SuppressWarnings("unchecked")
	public <T extends Machine> T machine() {
		return (T) model.getMachine();
	}

	/**
	 * Adds a state and returns its ID.
	 */
	public int state() {
		int id = model.getNextIdAndInc();
		model.addState(id);
		return id;
	}

	public void initial(int id) {
		model.setInitialState(id);
	}

	public void accepting(int id) {
		model.setAccepting(id, true);
	}

	/**
	 * Sets a state's output symbol (Moore).
	 */
	public void output(int id, String output) {
		model.setStateOutput(id, output);
	}

	/**
	 * A transition consuming {@code symbol}, with no stack or output payload.
	 */
	public void transition(int tail, int head, char symbol) {
		transition(tail, head, symbol, Symbols.LAMBDA, "");
	}

	/**
	 * A transition consuming {@code symbol}. {@code push} doubles as the Mealy output symbol.
	 */
	public void transition(int tail, int head, char symbol, char pop, String push) {
		// Transition's constructor takes (head, tail) in that order.
		model.addTransition(new Transition(head, tail, symbol, pop, push));
	}

	public void dpaOptions(boolean acceptByEmptyStack, boolean acceptByAcceptingState, Character initialStackSymbol) {
		model.setDpaOptions(new DpaOptions(acceptByEmptyStack, acceptByAcceptingState, initialStackSymbol));
	}
}
