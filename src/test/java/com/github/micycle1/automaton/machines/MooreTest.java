package com.github.micycle1.automaton.machines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.automaton.ModelFixture;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.StepResult;

/**
 * A Moore machine's output symbol belongs to the state, not the transition. It used to be read out
 * of the graphical p5.State via the view; it now lives in the model, which is what lets these tests
 * exist at all.
 * <p>
 * The output tape is the output of every state the machine occupies, beginning with the initial one,
 * so n input symbols produce n+1 output symbols.
 */
class MooreTest {

	private ModelFixture f;
	private Moore machine;

	@BeforeEach
	void setUp() {
		f = ModelFixture.of(MachineType.MOORE);
		machine = f.machine();
	}

	/**
	 * q0[x] -a-> q1[y] -b-> q2[z]
	 */
	private int[] chainXyz() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.output(q0, "x");
		f.output(q1, "y");
		f.output(q2, "z");
		f.transition(q0, q1, 'a');
		f.transition(q1, q2, 'b');
		return new int[]{q0, q1, q2};
	}

	@Test
	@DisplayName("the tape is the output of every state visited, starting with the initial one")
	void emitsTheOutputOfEveryStateVisited() {
		chainXyz();
		assertEquals(Outcome.COMPLETE, machine.run("ab").outcome());
		assertEquals("xyz", machine.run("ab").output());
	}

	@Test
	void statesWithNoOutputSymbolContributeNothing() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a');
		assertEquals("", machine.run("a").output());
	}

	@Test
	@DisplayName("empty input still emits the initial state's own output")
	void emptyInputEmitsOnlyTheInitialStatesOutput() {
		chainXyz();
		assertEquals("x", machine.run("").output());
	}

	@Test
	void aSecondRunDoesNotAppendToTheFirstOutput() {
		chainXyz();
		machine.run("ab");
		assertEquals("xyz", machine.run("ab").output());
	}

	@Test
	@DisplayName("stopping on an invalid transition reports FAIL, with the tape written so far")
	void stoppingOnAnInvalidTransitionReportsFail() {
		chainXyz();
		var stuck = machine.run("az");

		assertEquals(Outcome.FAIL, stuck.outcome());
		assertEquals("xy", stuck.output());
	}

	@Test
	void steppingAccumulatesTheOutputOfEachStateEntered() {
		int[] q = chainXyz();

		assertEquals("x", machine.beginStep("ab").output());

		StepResult first = machine.stepForward();
		assertEquals(q[1], first.state());
		assertEquals("xy", first.output());

		StepResult second = machine.stepForward();
		assertEquals(q[2], second.state());
		assertEquals("xyz", second.output());
	}

	@Test
	void steppingToTheEndTerminatesAccepting() {
		chainXyz();
		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();

		StepResult end = machine.stepForward();
		assertTrue(end.terminated());
		assertTrue(end.accepted());
	}

	@Test
	@DisplayName("stepBackward truncates the tape by the output of the state being left")
	void stepBackwardTruncatesTheOutput() {
		chainXyz();
		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();

		assertEquals("xy", machine.stepBackward().output());
		assertEquals("x", machine.stepBackward().output());
	}

	@Test
	void steppingForwardAgainAfterARewindRebuildsTheSameTape() {
		chainXyz();
		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();
		machine.stepBackward();

		assertEquals("xyz", machine.stepForward().output());
	}

	@Test
	void stepResultsNeverCarryAStack() {
		chainXyz();
		assertNull(machine.beginStep("ab").stack());
		assertNull(machine.stepForward().stack());
	}

	@Test
	@DisplayName("a fast run and a stepped run produce the same output tape")
	void fastRunAndSteppingAgree() {
		chainXyz();

		String fastRun = machine.run("ab").output();

		machine.beginStep("ab");
		machine.stepForward();
		String stepped = machine.stepForward().output();

		assertEquals("xyz", fastRun);
		assertEquals(fastRun, stepped);
	}
}
