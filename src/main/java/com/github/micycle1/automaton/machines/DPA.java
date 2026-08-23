package com.github.micycle1.automaton.machines;

import static com.github.micycle1.automaton.Symbols.LAMBDA;

import java.util.LinkedList;
import java.util.Queue;

import com.github.micycle1.automaton.DpaOptions;
import com.github.micycle1.automaton.Transition;
import com.github.micycle1.automaton.Machine;
import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.RunResult;
import com.github.micycle1.automaton.StepResult;

/**
 * <p><b> Deterministic Pushdown Automaton</b>
 * <p> Accepts on accept state or stack empty.
 */
public class DPA implements Machine {

	private Queue<Character> stack, previousStack;
	private String stepInput;
	private int stepState, stepIndex; // index to slice stepinput

	public DPA() {
		stack = new LinkedList<Character>();
	}

	private DpaOptions options() {
		return AutomatonModel.getDpaOptions();
	}

	/**
	 * @return the stack rendered for display; carried out on the {@link StepResult}.
	 */
	private String renderStack() {
		String stackString = "";
		for (char c : stack) {
			stackString += c;
		}
		return stackString;
	}

	@Override
	public StepResult beginStep(String input) {
		stack.clear();
		stack.add(options().initialStackSymbol());
		stepState = AutomatonModel.getInitialState();
		stepInput = input;
		stepIndex = 0;
		previousStack = new LinkedList<>();
		return StepResult.running(stepState).withStack(renderStack());
	}
	
	@Override
	public StepResult stepForward() {
		Integer prevState = stepState;

		if (stepIndex < stepInput.length()) {
			previousStack = new LinkedList<>(stack);
			char symbol = stepInput.charAt(stepIndex);

			boolean ok = false;
			for (Transition t : AutomatonModel.transitionGraph.outEdges(prevState)) {
				if (t.getSymbol() == symbol && (t.getStackPop() == stack.peek() || t.getStackPop() == LAMBDA)) {
					stack.poll();
					stepState = t.head;
					t.getStackPush().chars().forEach(c -> {
						if (c != LAMBDA) {
							stack.add((char) c);
						}
					});
					ok = true;
					break;
				}
			}
			if (!ok) {
				return StepResult.terminated(stepState, false).withStack(renderStack());
			}
			stepIndex++;
			return StepResult.running(stepState).withStack(renderStack());

		} else {
			DpaOptions opts = options();
			boolean accepted = (AutomatonModel.isAccepting(stepState) && opts.acceptByAcceptingState())
					|| (stack.isEmpty() && opts.acceptByEmptyStack());
			stepState = prevState;
			return StepResult.terminated(prevState, accepted).withStack(renderStack());
		}
	}

	@Override
	public StepResult stepBackward(Integer s) {
		stepState = s;
		stepIndex--;
		stack = new LinkedList<>(previousStack);
		return StepResult.running(stepState).withStack(renderStack());
	}

	@Override
	public RunResult run(String input) {

		// BUG (preserved): the stack is never seeded with initialStackSymbol here (only beginStep
		// does that), so on a fresh machine stack.peek() below is null and comparing it against the
		// transition's pop symbol throws NullPointerException. See DPATest.
		int s = AutomatonModel.getInitialState();
		char symbol;

		while (!(input.isEmpty())) {
			symbol = input.charAt(0);
			boolean ok = false;
			for (Transition t : AutomatonModel.transitionGraph.outEdges(s)) {
				if (t.getSymbol() == symbol && (t.getStackPop() == stack.peek() || t.getStackPop() == LAMBDA)) {
					stack.poll();
					t.getStackPush().chars().forEach(c -> {
						if (c != LAMBDA) {
							stack.add((char) c);
						}
					});
					input = input.substring(1);
					s = t.head;
					ok = true;
					break;
				}
			}
			if (!ok) {
				return RunResult.of(Outcome.FAIL);
			}
		}
		// BUG (preserved): this only consults toggleAcceptByAcceptState, so with accept-by-empty-
		// stack selected alone run() can never return SUCCESS. stepForward() tests both toggles.
		if (options().acceptByAcceptingState() && (AutomatonModel.acceptingStates.contains(s) || stack.isEmpty())) {
			return RunResult.of(Outcome.SUCCESS);
		} else {
			return RunResult.of(Outcome.NOTACCEPTING);
		}
	}
}