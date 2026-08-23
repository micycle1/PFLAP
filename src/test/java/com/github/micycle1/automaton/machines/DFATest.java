package com.github.micycle1.automaton.machines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;

import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.automaton.ModelFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.StepResult;

class DFATest {

	private ModelFixture f;
	private DFA machine;

	@BeforeEach
	void setUp() {
		f = ModelFixture.of(MachineType.DFA);
		machine = f.machine();
	}

	/**
	 * q0 -a-> q1 -b-> q2(accepting)
	 */
	private int[] acceptsAb() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.accepting(q2);
		f.transition(q0, q1, 'a');
		f.transition(q1, q2, 'b');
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
		int q0 = f.state();
		f.initial(q0);
		f.accepting(q0);
		assertEquals(Outcome.SUCCESS, machine.run("").outcome());
	}

	@Test
	void emptyInputIsRejectedWhenTheInitialStateIsNotAccepting() {
		int q0 = f.state();
		f.initial(q0);
		assertEquals(Outcome.NOTACCEPTING, machine.run("").outcome());
	}

	@Test
	void followsSelfLoops() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.accepting(q1);
		f.transition(q0, q0, 'a');
		f.transition(q0, q1, 'b');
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
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a');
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

		assertEquals(q[1], machine.stepBackward().state());
		assertEquals(q[0], machine.stepBackward().state());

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
	@DisplayName("with no initial state, a run reports FAIL rather than throwing")
	void noInitialStateReportsFail() {
		int q0 = f.state();
		f.accepting(q0);
		// getInitialState() is -1, which is not a node in the graph. The machine checks for that
		// rather than letting Guava reject the outEdges lookup.
		assertEquals(Outcome.FAIL, machine.run("a").outcome());
	}

	@Test
	@DisplayName("with no initial state, stepping terminates immediately rather than throwing")
	void noInitialStateTerminatesStepping() {
		f.state();

		StepResult start = machine.beginStep("a");
		assertTrue(start.terminated());
		assertFalse(start.accepted());
	}
}
