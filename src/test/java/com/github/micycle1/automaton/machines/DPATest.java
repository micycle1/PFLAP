package com.github.micycle1.automaton.machines;

import static com.github.micycle1.automaton.Symbols.LAMBDA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.automaton.ModelFixture;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.StepResult;

/**
 * The DPA reads its acceptance configuration from DpaOptions in the model. Before the decoupling it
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
	@DisplayName("a lambda pop matches any stack top and consumes nothing")
	void aLambdaPopInspectsAndConsumesNothing() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', LAMBDA, "");
		f.dpaOptions(true, false, 'Z');

		machine.beginStep("a");
		assertEquals("Z", machine.stepForward().stack());
	}

	@Test
	@DisplayName("a lambda pop applies even to an empty stack")
	void aLambdaPopAppliesToAnEmptyStack() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.accepting(q1);
		f.transition(q0, q1, 'a', LAMBDA, "");
		f.dpaOptions(false, true, null); // no initial stack symbol at all

		machine.beginStep("a");
		assertEquals("", machine.stepForward().stack());
		assertTrue(machine.stepForward().accepted());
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
	@DisplayName("the stack is last-in first-out: the leftmost pushed character ends up on top")
	void aMultiCharacterPushIsStackedTopFirst() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'Z', "AB");
		f.transition(q1, q2, 'b', 'A', ""); // 'A' is on top, so this is the transition that applies
		f.dpaOptions(true, false, 'Z');

		machine.beginStep("ab");
		assertEquals("AB", machine.stepForward().stack());
		assertEquals("B", machine.stepForward().stack());
	}

	@Test
	@DisplayName("the character pushed last is popped first")
	void theLastPushIsPoppedFirst() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', LAMBDA, "A"); // stack: A above Z
		f.transition(q1, q2, 'b', 'A', ""); // pops the A, not the Z
		f.dpaOptions(true, false, 'Z');

		machine.beginStep("ab");
		assertEquals("AZ", machine.stepForward().stack());
		assertEquals("Z", machine.stepForward().stack());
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
		assertEquals("Z", machine.stepBackward().stack());
	}

	@Test
	@DisplayName("stepping backwards repeatedly unwinds the whole stack history")
	void stepBackwardUnwindsMoreThanOneStep() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'Z', "AB");
		f.transition(q1, q2, 'b', 'A', "");
		f.dpaOptions(true, false, 'Z');

		machine.beginStep("ab");
		assertEquals("AB", machine.stepForward().stack());
		assertEquals("B", machine.stepForward().stack());

		assertEquals("AB", machine.stepBackward().stack());
		assertEquals("Z", machine.stepBackward().stack());
	}

	@Test
	@DisplayName("stepping back past the start of the input does nothing")
	void stepBackwardAtTheStartIsANoOp() {
		int q0 = f.state();
		f.initial(q0);
		f.dpaOptions(true, false, 'Z');

		machine.beginStep("");
		assertEquals("Z", machine.stepBackward().stack());
		assertEquals("Z", machine.stepBackward().stack());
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

	// --- fast run ---

	@Test
	@DisplayName("a fast run seeds the stack with the initial symbol, exactly as stepping does")
	void fastRunSeedsTheStack() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.accepting(q1);
		f.transition(q0, q1, 'a', 'Z', "");
		f.dpaOptions(true, true, 'Z');

		assertEquals(Outcome.SUCCESS, machine.run("a").outcome());
	}

	@Test
	@DisplayName("a fast run accepts on an empty stack when that is the only condition selected")
	void fastRunHonoursAcceptByEmptyStack() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'Z', "");
		f.dpaOptions(true, false, 'Z');

		// q1 is not accepting, but the stack is empty and that is what was asked for.
		assertEquals(Outcome.SUCCESS, machine.run("a").outcome());
	}

	@Test
	@DisplayName("a fast run does not accept on an empty stack when only accept-by-state is selected")
	void fastRunIgnoresAnEmptyStackWhenNotAskedFor() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'Z', "");
		f.dpaOptions(false, true, 'Z');

		assertEquals(Outcome.NOTACCEPTING, machine.run("a").outcome());
	}

	@Test
	void fastRunFailsWhenNoTransitionApplies() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'W', "");
		f.dpaOptions(true, false, 'Z');

		assertEquals(Outcome.FAIL, machine.run("a").outcome());
	}

	@Test
	@DisplayName("a fast run and a stepped run reach the same verdict")
	void fastRunAndSteppingAgree() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.accepting(q2);
		f.transition(q0, q1, 'a', 'Z', "AB");
		f.transition(q1, q2, 'b', 'A', "");
		f.dpaOptions(false, true, 'Z');

		Outcome fast = machine.run("ab").outcome();

		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();
		StepResult end = machine.stepForward();

		assertEquals(Outcome.SUCCESS, fast);
		assertTrue(end.accepted());
	}
}
