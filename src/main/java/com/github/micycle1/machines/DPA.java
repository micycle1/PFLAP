package com.github.micycle1.machines;

import static com.github.micycle1.main.Consts.lambda;

import java.util.LinkedList;
import java.util.Queue;

import controlP5.CallbackEvent;
import controlP5.CallbackListener;
import controlP5.Toggle;

import com.github.micycle1.main.Functions;
import com.github.micycle1.main.PFLAP;
import com.github.micycle1.model.LogicalTransition;
import com.github.micycle1.model.Machine;
import com.github.micycle1.model.Model;
import com.github.micycle1.model.Outcome;
import com.github.micycle1.model.RunResult;
import com.github.micycle1.model.StepResult;

/**
 * <p><b> Deterministic Pushdown Automaton</b>
 * <p> Accepts on accept state or stack empty.
 */
public class DPA implements Machine {

	private Queue<Character> stack, previousStack;
	private Character initialStackSymbol;
	private String stepInput;
	private int stepState, stepIndex; // index to slice stepinput

	private static final Toggle toggleAcceptByStackEmpty, toggleAcceptByAcceptState;

	static {
		// @formatter:off
		toggleAcceptByStackEmpty = 
				PFLAP.cp5.addToggle("Accept by\nEmpty Stack")
				.setValue(true)
				.setColorLabel(0)
				.setPosition(5, 5)
				.setWidth(80)
				.setColorActive(Functions.colorToRGB(0, 200, 0))
				.setColorBackground(Functions.colorToRGB(200, 0, 0))
				.setColorForeground(Functions.colorToRGB(0, 50, 0))
				.addCallback(new CallbackListener() {
					@Override
					public void controlEvent(CallbackEvent event) {
				        if (event.getAction() == 100 && !toggleAcceptByAcceptState.getBooleanValue() 
				        		&& !toggleAcceptByStackEmpty.getBooleanValue()) {
				        	toggleAcceptByAcceptState.toggle();
				        }}})
				;
		toggleAcceptByAcceptState = 
				PFLAP.cp5.addToggle("Accept by\nAccepting State")
				.setValue(false)
				.setColorLabel(0)
				.setPosition(5, 55)
				.setWidth(80)
				.setColorActive(Functions.colorToRGB(0, 200, 0))
				.setColorBackground(Functions.colorToRGB(200, 0, 0))
				.setColorForeground(Functions.colorToRGB(0, 50, 0))
				.addCallback(new CallbackListener() {
					@Override
					public void controlEvent(CallbackEvent event) {
				        if (event.getAction() == 100 && !toggleAcceptByAcceptState.getBooleanValue() 
				        		&& !toggleAcceptByStackEmpty.getBooleanValue()) {
				        	toggleAcceptByStackEmpty.toggle();
				        }}})
				;
		// @formatter:on
	}

	public static void hideUI() {
		toggleAcceptByAcceptState.hide();
		toggleAcceptByStackEmpty.hide();
	}

	public static void showUI() {
		toggleAcceptByAcceptState.show();
		toggleAcceptByStackEmpty.show();
	}

	public DPA() {
		stack = new LinkedList<Character>();
	}

	public void setInitialStackSymbol(Character c) {
		initialStackSymbol = c;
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
		stack.add(initialStackSymbol);
		stepState = Model.getInitialState();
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
			for (LogicalTransition t : Model.transitionGraph.outEdges(prevState)) {
				if (t.getSymbol() == symbol && (t.getStackPop() == stack.peek() || t.getStackPop() == lambda)) {
					stack.poll();
					stepState = t.head;
					t.getStackPush().chars().forEach(c -> {
						if (c != lambda) {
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
			boolean accepted = (Model.isAccepting(stepState) && toggleAcceptByAcceptState.getBooleanValue())
					|| (stack.isEmpty() && toggleAcceptByStackEmpty.getBooleanValue());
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
		// does that), so stack.peek() below is null on the first fast-run and only lambda-pop
		// transitions can fire.
		int s = Model.getInitialState();
		char symbol;

		while (!(input.isEmpty())) {
			symbol = input.charAt(0);
			boolean ok = false;
			for (LogicalTransition t : Model.transitionGraph.outEdges(s)) {
				if (t.getSymbol() == symbol && (t.getStackPop() == stack.peek() || t.getStackPop() == lambda)) {
					stack.poll();
					t.getStackPush().chars().forEach(c -> {
						if (c != lambda) {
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
		if (toggleAcceptByAcceptState.getBooleanValue() && (Model.acceptingStates.contains(s) || stack.isEmpty())) {
			return RunResult.of(Outcome.SUCCESS);
		} else {
			return RunResult.of(Outcome.NOTACCEPTING);
		}
	}
}