package com.github.micycle1.automaton;

import static com.github.micycle1.automaton.MachineType.EntryField.POP;
import static com.github.micycle1.automaton.MachineType.EntryField.PUSH;
import static com.github.micycle1.automaton.MachineType.EntryField.SYMBOL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The per-type differences the UI used to encode as a switch over the current mode, repeated at six
 * sites, are now answered here.
 */
class MachineTypeTest {

	@Test
	void onlyThePushdownAutomatonUsesAStack() {
		assertTrue(MachineType.DPA.usesStack());
		assertFalse(MachineType.DFA.usesStack());
		assertFalse(MachineType.MEALY.usesStack());
		assertFalse(MachineType.MOORE.usesStack());
	}

	@Test
	void onlyTheMooreMachinePutsOutputOnItsStates() {
		assertTrue(MachineType.MOORE.hasStateOutput());
		assertFalse(MachineType.DFA.hasStateOutput());
		assertFalse(MachineType.DPA.hasStateOutput());
		assertFalse(MachineType.MEALY.hasStateOutput());
	}

	@Test
	void mealyAndMooreAreTransducers() {
		assertTrue(MachineType.MEALY.isTransducer());
		assertTrue(MachineType.MOORE.isTransducer());
		assertFalse(MachineType.DFA.isTransducer());
		assertFalse(MachineType.DPA.isTransducer());
	}

	@Test
	void eachTypeAsksForTheFieldsItsTransitionsNeed() {
		assertEquals(List.of(SYMBOL), MachineType.DFA.entryFields());
		assertEquals(List.of(SYMBOL), MachineType.MOORE.entryFields());
		assertEquals(List.of(SYMBOL, POP, PUSH), MachineType.DPA.entryFields());
		assertEquals(List.of(SYMBOL, PUSH), MachineType.MEALY.entryFields());
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	void everyTypeAsksForTheInputSymbolFirst(MachineType type) {
		assertEquals(SYMBOL, type.entryFields().get(0));
	}

	@Test
	void transitionLabelsShowOnlyWhatTheMachineUses() {
		Transition t = new Transition(1, 0, 'a', 'Z', "AB");

		assertEquals("a", MachineType.DFA.transitionLabel(t));
		assertEquals("a", MachineType.MOORE.transitionLabel(t));
		assertEquals("a ; Z/AB", MachineType.DPA.transitionLabel(t));
		assertEquals("a ; AB", MachineType.MEALY.transitionLabel(t));
	}

	@Test
	void theStepStatusLineShowsTheStackOrTheOutputTape() {
		ModelFixture f = ModelFixture.of(MachineType.DPA);
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', 'Z', "AB");
		f.dpaOptions(true, false, 'Z');

		StepSession session = new StepSession(f.model());
		session.begin("a");

		assertNull(MachineType.DFA.stepStatusLine(session));
		assertEquals("Stack: [Z]", MachineType.DPA.stepStatusLine(session));
		assertEquals("Output: []", MachineType.MEALY.stepStatusLine(session));
		assertNotNull(MachineType.MOORE.stepStatusLine(session));
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	void everyTypeCanBuildItsMachine(MachineType type) {
		AutomatonModel model = new AutomatonModel();
		assertNotNull(MachineFactory.create(type, model));
	}
}
