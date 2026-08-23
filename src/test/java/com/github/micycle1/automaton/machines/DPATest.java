package com.github.micycle1.automaton.machines;

import static com.github.micycle1.automaton.Symbols.LAMBDA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;

import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.automaton.ModelFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.StepResult;

/**
 * The DPA reads its acceptance configuration from DpaOptions in the model. Before this refactor it
 * read two controlP5 toggles it owned itself, so none of this could be tested.
 */
class DPATest {

	private ModelFixture f;
	private DPA machine;

	@BeforeEach
	void setUp() {
		f = ModelFixture.of(MachineType.DPA);
		machine = f.machine();
	}

	@Test
	@DisplayName("stepping accepts on an empty stack when configured to")
	void acceptsByEmptyStack() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'Z', "");
		f.dpaOptions(true, false, 'Z');

		assertEquals("Z", machine.beginStep("a").stack());
		assertEquals("", machine.stepForward().stack());

		StepResult end = machine.stepForward();
		assertTrue(end.terminated());
		assertTrue(end.accepted());
	}

	@Test
	@DisplayName("stepping accepts on an accepting state when configured to")
	void acceptsByAcceptingState() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.accepting(q1);
		// Leave something on the stack, so only the accepting state can justify acceptance.
		f.transition(q0, q1, 'a', LAMBDA, "Y");
		f.dpaOptions(false, true, 'Z');

		machine.beginStep("a");
		machine.stepForward();

		StepResult end = machine.stepForward();
		assertTrue(end.terminated());
		assertTrue(end.accepted());
	}

	@Test
	void rejectsWhenNeitherAcceptanceConditionHolds() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', LAMBDA, "Y");
		f.dpaOptions(true, true, 'Z');

		machine.beginStep("a");
		machine.stepForward();

		StepResult end = machine.stepForward();
		assertTrue(end.terminated());
		assertFalse(end.accepted());
	}

	@Test
	void steppingTerminatesRejectingWhenNoTransitionMatchesTheStackTop() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'W', ""); // pops W, but the stack holds Z
		f.dpaOptions(true, false, 'Z');

		machine.beginStep("a");
		StepResult stuck = machine.stepForward();
		assertTrue(stuck.terminated());
		assertFalse(stuck.accepted());
	}

	@Test
	@DisplayName("a lambda pop matches any stack top -- but still consumes it")
	void lambdaPopIsAWildcardThatStillPops() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', LAMBDA, "");
		f.dpaOptions(true, false, 'Z');

		machine.beginStep("a");
		assertEquals("", machine.stepForward().stack());
	}

	@Test
	@DisplayName("lambda characters in a push string are not placed on the stack")
	void lambdaIsNotPushed() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'Z', String.valueOf(LAMBDA));
		f.dpaOptions(true, false, 'Z');

		machine.beginStep("a");
		assertEquals("", machine.stepForward().stack());
	}

	@Test
	@DisplayName("the stack is a FIFO queue, not a stack: a multi-character push is matched front-first")
	void multiCharacterPushIsQueuedNotStacked() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'Z', "AB");
		f.transition(q1, q2, 'b', 'A', ""); // 'A' -- the FIRST pushed character, not the last
		f.dpaOptions(true, false, 'Z');

		machine.beginStep("ab");
		assertEquals("AB", machine.stepForward().stack());
		assertEquals("B", machine.stepForward().stack());
	}

	@Test
	@DisplayName("stepBackward restores the stack as it was one step earlier")
	void stepBackwardRestoresTheStack() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'Z', "AB");
		f.dpaOptions(true, false, 'Z');

		machine.beginStep("a");
		assertEquals("AB", machine.stepForward().stack());
		assertEquals("Z", machine.stepBackward(q0).stack());
	}

	@Test
	void stepResultsCarryNoOutputTape() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'Z', "");
		f.dpaOptions(true, false, 'Z');

		assertEquals("", machine.beginStep("a").output());
		assertEquals("", machine.stepForward().output());
	}

	@Test
	@DisplayName("BUG (preserved): run() never seeds the stack, so it throws on the first symbol")
	void fastRunThrowsBecauseTheStackWasNeverSeeded() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.accepting(q1);
		f.transition(q0, q1, 'a', 'Z', "");
		f.dpaOptions(true, true, 'Z');

		// beginStep() seeds the stack with the initial symbol; run() does not. Comparing the
		// transition's pop symbol against a null stack top unboxes null.
		assertThrows(NullPointerException.class, () -> machine.run("a"));
	}

	@Test
	@DisplayName("BUG (preserved): run() ignores accept-by-empty-stack, so it can never accept on it alone")
	void fastRunIgnoresAcceptByEmptyStack() {
		int q0 = f.state();
		f.initial(q0);
		f.dpaOptions(true, false, 'Z');

		// The stack is empty and accept-by-empty-stack is selected, yet run() only ever consults
		// accept-by-accepting-state. stepForward() tests both.
		assertEquals(Outcome.NOTACCEPTING, machine.run("").outcome());
	}

	@Test
	@DisplayName("BUG (preserved): run() accepts on an empty stack even when only accept-by-state is selected")
	void fastRunAcceptsOnAnEmptyStackWhenOnlyAcceptByStateIsSelected() {
		int q0 = f.state();
		f.initial(q0);
		f.dpaOptions(false, true, 'Z');

		// q0 is not accepting, but run()'s condition is
		// acceptByAcceptingState && (isAccepting || stackEmpty), so the empty stack carries it.
		assertEquals(Outcome.SUCCESS, machine.run("").outcome());
	}
}
