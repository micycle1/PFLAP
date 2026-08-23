package com.github.micycle1.automaton.machines;

import static com.github.micycle1.automaton.ModelFixture.accepting;
import static com.github.micycle1.automaton.ModelFixture.initial;
import static com.github.micycle1.automaton.ModelFixture.state;
import static com.github.micycle1.automaton.ModelFixture.transition;
import static com.github.micycle1.automaton.ModelFixture.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.StepResult;

class DFATest {

	private DFA machine;

	@BeforeEach
	void setUp() {
		machine = with(new DFA());
	}

	/**
	 * q0 -a-> q1 -b-> q2(accepting)
	 */
	private int[] acceptsAb() {
		int q0 = state(), q1 = state(), q2 = state();
		initial(q0);
		accepting(q2);
		transition(q0, q1, 'a');
		transition(q1, q2, 'b');
		return new int[]{q0, q1, q2};
	}

	@Test
	void acceptsAWordEndingInAnAcceptingState() {
		acceptsAb();
		assertEquals(Outcome.SUCCESS, machine.run("ab").outcome());
	}

	@Test
	void rejectsAConsumedWordEndingInANonAcceptingState() {
		acceptsAb();
		assertEquals(Outcome.NOTACCEPTING, machine.run("a").outcome());
	}

	@Test
	void failsWhenNoTransitionMatches() {
		acceptsAb();
		assertEquals(Outcome.FAIL, machine.run("aa").outcome());
	}

	@Test
	void failsOnTrailingInputAfterTheLastState() {
		acceptsAb();
		assertEquals(Outcome.FAIL, machine.run("abb").outcome());
	}

	@Test
	void emptyInputIsAcceptedWhenTheInitialStateIsAccepting() {
		int q0 = state();
		initial(q0);
		accepting(q0);
		assertEquals(Outcome.SUCCESS, machine.run("").outcome());
	}

	@Test
	void emptyInputIsRejectedWhenTheInitialStateIsNotAccepting() {
		int q0 = state();
		initial(q0);
		assertEquals(Outcome.NOTACCEPTING, machine.run("").outcome());
	}

	@Test
	void followsSelfLoops() {
		int q0 = state(), q1 = state();
		initial(q0);
		accepting(q1);
		transition(q0, q0, 'a');
		transition(q0, q1, 'b');
		assertEquals(Outcome.SUCCESS, machine.run("aaab").outcome());
	}

	@Test
	void runIsRepeatableFromTheInitialState() {
		acceptsAb();
		assertEquals(Outcome.SUCCESS, machine.run("ab").outcome());
		assertEquals(Outcome.SUCCESS, machine.run("ab").outcome());
	}

	@Test
	void carriesNoOutputTape() {
		acceptsAb();
		assertEquals("", machine.run("ab").output());
	}

	@Test
	void steppingWalksTheStatesAndTerminatesAccepting() {
		int[] q = acceptsAb();

		assertEquals(q[0], machine.beginStep("ab").state());

		StepResult first = machine.stepForward();
		assertEquals(q[1], first.state());
		assertFalse(first.terminated());

		StepResult second = machine.stepForward();
		assertEquals(q[2], second.state());
		assertFalse(second.terminated());

		StepResult end = machine.stepForward();
		assertTrue(end.terminated());
		assertTrue(end.accepted());
		assertEquals(q[2], end.state());
	}

	@Test
	void steppingTerminatesRejectingInANonAcceptingState() {
		int q0 = state(), q1 = state();
		initial(q0);
		transition(q0, q1, 'a');
		machine.beginStep("a");
		machine.stepForward();

		StepResult end = machine.stepForward();
		assertTrue(end.terminated());
		assertFalse(end.accepted());
	}

	@Test
	void steppingTerminatesRejectingWhenStuck() {
		acceptsAb();
		machine.beginStep("ax");
		machine.stepForward();

		StepResult stuck = machine.stepForward();
		assertTrue(stuck.terminated());
		assertFalse(stuck.accepted());
	}

	@Test
	@DisplayName("stepBackward rewinds far enough to re-walk the same path")
	void stepBackwardRewindsTheInput() {
		int[] q = acceptsAb();
		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();

		machine.stepBackward(q[1]);
		machine.stepBackward(q[0]);

		assertEquals(q[1], machine.stepForward().state());
		assertEquals(q[2], machine.stepForward().state());
	}

	@Test
	void stepResultsNeverCarryAStack() {
		acceptsAb();
		assertEquals(null, machine.beginStep("ab").stack());
		assertEquals(null, machine.stepForward().stack());
	}

	@Test
	@DisplayName("BUG (preserved): no initial state makes the machine throw rather than report FAIL")
	void noInitialStateThrows() {
		int q0 = state();
		accepting(q0);
		// AutomatonModel.getInitialState() is -1, which is not a node, so Guava rejects the outEdges lookup.
		org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> machine.run("a"));
	}
}
