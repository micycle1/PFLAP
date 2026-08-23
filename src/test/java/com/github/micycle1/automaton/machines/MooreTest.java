package com.github.micycle1.automaton.machines;

import static com.github.micycle1.automaton.ModelFixture.initial;
import static com.github.micycle1.automaton.ModelFixture.output;
import static com.github.micycle1.automaton.ModelFixture.state;
import static com.github.micycle1.automaton.ModelFixture.transition;
import static com.github.micycle1.automaton.ModelFixture.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.StepResult;

/**
 * A Moore machine's output symbol belongs to the state, not the transition. It used to be read out
 * of the graphical p5.State via the view; it now lives in the model, which is what lets these tests
 * exist at all.
 */
class MooreTest {

	private Moore machine;

	@BeforeEach
	void setUp() {
		machine = with(new Moore());
	}

	/**
	 * q0[x] -a-> q1[y] -b-> q2[z]
	 */
	private int[] chainXyz() {
		int q0 = state(), q1 = state(), q2 = state();
		initial(q0);
		output(q0, "x");
		output(q1, "y");
		output(q2, "z");
		transition(q0, q1, 'a');
		transition(q1, q2, 'b');
		return new int[]{q0, q1, q2};
	}

	@Test
	void readsStateOutputFromTheModelWithoutAView() {
		chainXyz();
		assertEquals(Outcome.COMPLETE, machine.run("ab").outcome());
		assertEquals(2, machine.run("ab").output().length());
	}

	@Test
	void statesWithNoOutputSymbolContributeNothing() {
		int q0 = state(), q1 = state();
		initial(q0);
		transition(q0, q1, 'a');
		assertEquals("", machine.run("a").output());
	}

	@Test
	void emptyInputProducesNoOutput() {
		chainXyz();
		assertEquals("", machine.run("").output());
	}

	@Test
	void aSecondRunDoesNotAppendToTheFirstOutput() {
		chainXyz();
		machine.run("ab");
		assertEquals(2, machine.run("ab").output().length());
	}

	@Test
	void stoppingOnAnInvalidTransitionStillReportsComplete() {
		chainXyz();
		assertEquals(Outcome.COMPLETE, machine.run("az").outcome());
	}

	@Test
	void steppingAccumulatesTheSourceStatesOutput() {
		int[] q = chainXyz();

		assertEquals("", machine.beginStep("ab").output());

		StepResult first = machine.stepForward();
		assertEquals(q[1], first.state());
		assertEquals("x", first.output());

		StepResult second = machine.stepForward();
		assertEquals(q[2], second.state());
		assertEquals("xy", second.output());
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
	@DisplayName("stepBackward truncates the output tape by the reverted state's symbol")
	void stepBackwardTruncatesTheOutput() {
		int[] q = chainXyz();
		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();

		assertEquals("x", machine.stepBackward(q[1]).output());
		assertEquals("", machine.stepBackward(q[0]).output());
	}

	@Test
	void stepResultsNeverCarryAStack() {
		chainXyz();
		assertNull(machine.beginStep("ab").stack());
		assertNull(machine.stepForward().stack());
	}

	@Test
	@DisplayName("BUG (preserved): run() uses the destination state's output, stepForward() the source's")
	void runAndStepDisagreeOnWhichStatesOutputToEmit() {
		chainXyz();

		String fastRun = machine.run("ab").output();

		machine.beginStep("ab");
		machine.stepForward();
		String stepped = machine.stepForward().output();

		assertEquals("yz", fastRun); // destinations q1, q2
		assertEquals("xy", stepped); // sources q0, q1
		assertNotEquals(fastRun, stepped);
	}
}
