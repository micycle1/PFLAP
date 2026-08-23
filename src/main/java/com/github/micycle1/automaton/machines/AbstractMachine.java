package com.github.micycle1.automaton.machines;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.Machine;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.RunResult;
import com.github.micycle1.automaton.StepResult;
import com.github.micycle1.automaton.Transition;

/**
 * The execution loop every machine shares: walk the input one symbol at a time, following the one
 * transition that matches, until the input runs out or nothing matches.
 * <p>
 * A fast run is the same walk as a step-by-step run -- {@link #run(String)} drives
 * {@link #stepForward()} rather than reimplementing it. The two used to be separate loops per
 * machine, which is how they came to disagree about acceptance (DPA) and about which state's output
 * symbol to emit (Moore).
 * <p>
 * Each forward step snapshots the machine first, so stepping backwards is exact and unlimited.
 * Subclasses supply only what differs: which transition matches, what taking it does, and what
 * counts as acceptance.
 */
abstract class AbstractMachine implements Machine {

	protected final AutomatonModel model;

	/** The current state. */
	protected int state;
	/** The stack. Empty and unused for machines without one; top of stack is the head. */
	protected final Deque<Character> stack = new ArrayDeque<>();
	/** The output tape. Always "" for machines that do not write one. */
	protected String output = "";

	private String input = "";
	private int index;
	private final Deque<Config> history = new ArrayDeque<>();

	/**
	 * Everything a backward step has to put back.
	 */
	private record Config(int state, int index, List<Character> stack, String output) {
	}

	protected AbstractMachine(AutomatonModel model) {
		this.model = model;
	}

	// --- what subclasses define ---

	/**
	 * The transition to follow out of {@code from} on {@code symbol}, or null if none applies. The
	 * first match wins: these machines are deterministic by construction.
	 */
	protected abstract Transition findTransition(int from, char symbol);

	/**
	 * Whatever taking {@code t} does besides moving state -- pushing/popping, appending output.
	 */
	protected void applyEffects(Transition t) {
	}

	/**
	 * Sets up anything the machine starts with, such as the initial stack symbol.
	 */
	protected void seed() {
	}

	/**
	 * Whether the machine, having consumed all its input, accepts.
	 */
	protected abstract boolean isAccepted();

	/**
	 * The verdict of a completed fast run. Transducers report {@link Outcome#COMPLETE}; acceptors
	 * report success or non-acceptance.
	 */
	protected abstract Outcome completedOutcome();

	/**
	 * Whether this machine's step results should carry a rendered stack.
	 */
	protected boolean usesStack() {
		return false;
	}

	// --- the shared walk ---

	@Override
	public final StepResult beginStep(String input) {
		this.input = input == null ? "" : input;
		index = 0;
		stack.clear();
		output = "";
		history.clear();
		state = model.getInitialState();
		if (!hasInitialState()) {
			// The GUI blocks this, but the model must not be left to throw on a missing node.
			return terminated(false);
		}
		seed();
		return running();
	}

	@Override
	public final StepResult stepForward() {
		if (!hasInitialState()) {
			return terminated(false);
		}
		if (index >= input.length()) {
			return terminated(isAccepted());
		}
		Transition t = findTransition(state, input.charAt(index));
		if (t == null) {
			// Nothing matches: the machine is stuck, and this symbol was NOT consumed.
			return terminated(false);
		}
		history.push(snapshot());
		applyEffects(t);
		state = t.getHead();
		index++;
		return running();
	}

	@Override
	public final StepResult stepBackward() {
		if (!history.isEmpty()) {
			restore(history.pop());
		}
		return running();
	}

	@Override
	public final RunResult run(String input) {
		beginStep(input);
		if (!hasInitialState()) {
			return new RunResult(Outcome.FAIL, output);
		}
		while (index < this.input.length()) {
			int before = index;
			stepForward();
			if (index == before) {
				// Stuck part-way through. The output tape holds whatever was written until then.
				return new RunResult(Outcome.FAIL, output);
			}
		}
		return new RunResult(completedOutcome(), output);
	}

	/**
	 * True when the model has an initial state that is actually in the graph.
	 */
	protected final boolean hasInitialState() {
		return model.getStates().contains(model.getInitialState());
	}

	/**
	 * The stack rendered top-of-stack first, for display.
	 */
	protected final String renderStack() {
		StringBuilder sb = new StringBuilder();
		stack.forEach(sb::append);
		return sb.toString();
	}

	private Config snapshot() {
		return new Config(state, index, new ArrayList<>(stack), output);
	}

	private void restore(Config c) {
		state = c.state();
		index = c.index();
		output = c.output();
		stack.clear();
		stack.addAll(c.stack());
	}

	private StepResult running() {
		return decorate(StepResult.running(state));
	}

	private StepResult terminated(boolean accepted) {
		return decorate(StepResult.terminated(state, accepted));
	}

	private StepResult decorate(StepResult r) {
		return (usesStack() ? r.withStack(renderStack()) : r).withOutput(output);
	}
}
