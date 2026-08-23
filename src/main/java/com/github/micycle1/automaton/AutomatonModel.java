package com.github.micycle1.automaton;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.common.graph.MutableNetwork;
import com.google.common.graph.NetworkBuilder;

/**
 * The automaton itself: its states, its transitions, which state is initial, which are accepting,
 * and the machine that runs over them.
 * <p>
 * This is deliberately free of any GUI dependency -- no Processing, no controlP5, no JavaFX, no
 * view. It announces changes through {@link ModelListener} rather than calling a view directly, so
 * it can be constructed and run headlessly (see the tests).
 */
public final class AutomatonModel {

	private MutableNetwork<Integer, Transition> transitionGraph = newGraph();
	private final Map<Integer, String> stateOutput = new HashMap<>();
	private final Set<Integer> acceptingStates = new HashSet<>();
	private final List<ModelListener> listeners = new ArrayList<>();

	private Machine machine;
	private int initialState = -1; // -1 = none
	private int nextStateID = 0;
	private DpaOptions dpaOptions = DpaOptions.defaults();

	private static MutableNetwork<Integer, Transition> newGraph() {
		return NetworkBuilder.directed().allowsParallelEdges(true).expectedNodeCount(50).expectedEdgeCount(200)
				.allowsSelfLoops(true).build();
	}

	// --- listeners ---

	/**
	 * Registers a listener for model changes. Listeners survive {@link #reset(Machine)}.
	 */
	public void addListener(ModelListener l) {
		listeners.add(l);
	}

	private void fireTransitionsChanged() {
		listeners.forEach(ModelListener::onTransitionsChanged);
	}

	private void fireStateAdded(Integer n) {
		listeners.forEach(l -> l.onStateAdded(n));
	}

	private void fireStateRemoved(Integer n) {
		listeners.forEach(l -> l.onStateRemoved(n));
	}

	// --- lifecycle ---

	/**
	 * Empties the automaton and installs a new machine.
	 * <p>
	 * Note: listeners are deliberately not cleared -- they are wired up once at startup and must
	 * survive a machine change.
	 */
	public void reset(Machine machine) {
		this.machine = machine;
		transitionGraph = newGraph();
		stateOutput.clear();
		acceptingStates.clear();
		dpaOptions = DpaOptions.defaults();
		initialState = -1;
		nextStateID = 0;
	}

	public Machine getMachine() {
		return machine;
	}

	// --- running ---

	/**
	 * Runs the machine to completion. The caller decides how to present the result -- the model
	 * raises no notifications of its own.
	 */
	public RunResult run(String input) {
		return machine.run(input);
	}

	public StepResult beginStep(String input) {
		return machine.beginStep(input);
	}

	public StepResult stepForward() {
		return machine.stepForward();
	}

	public StepResult stepBackward() {
		return machine.stepBackward();
	}

	// --- transitions ---

	public Set<Transition> outEdges(Integer state) {
		return transitionGraph.outEdges(state);
	}

	public Set<Transition> edgesConnecting(Integer tail, Integer head) {
		return transitionGraph.edgesConnecting(tail, head);
	}

	public Set<Transition> getTransitions() {
		return transitionGraph.edges();
	}

	/**
	 * Whether {@code t} can be added without making the automaton non-deterministic. The rule
	 * belongs to the machine: what makes two transitions clash depends on what the machine looks at
	 * when it chooses one.
	 */
	public boolean assureUniqueTransition(Transition t) {
		if (!transitionGraph.nodes().contains(t.getTail())) {
			return true;
		}
		for (Transition existing : transitionGraph.outEdges(t.getTail())) {
			if (machine.conflicts(existing, t)) {
				return false;
			}
		}
		return true;
	}

	public void addTransition(Transition t) {
		addEdge(t);
		fireTransitionsChanged();
	}

	public void addTransition(Collection<Transition> transitions) {
		for (Transition t : transitions) {
			addEdge(t);
		}
		fireTransitionsChanged();
	}

	/**
	 * Guava's {@code addEdge} silently creates any endpoint it does not already know, which would
	 * leave a state in the graph that nothing ever drew. Refuse instead: an undo that restores
	 * transitions must restore their states first.
	 */
	private void addEdge(Transition t) {
		requireState(t.getTail());
		requireState(t.getHead());
		transitionGraph.addEdge(t.getTail(), t.getHead(), t);
	}

	private void requireState(int id) {
		if (!transitionGraph.nodes().contains(id)) {
			throw new IllegalArgumentException("Unknown state: " + id);
		}
	}

	public void deleteTransition(Transition t) {
		transitionGraph.removeEdge(t);
		fireTransitionsChanged();
	}

	public void deleteTransition(Collection<Transition> transitions) {
		for (Transition t : transitions) {
			transitionGraph.removeEdge(t); // delete all transitions it represented
		}
		fireTransitionsChanged();
	}

	public ArrayList<Transition> getConnectingTransitions(Integer s) {
		return new ArrayList<>(transitionGraph.incidentEdges(s));
	}

	public int degree(Integer s) {
		return transitionGraph.degree(s);
	}

	public int inDegree(Integer s) {
		return transitionGraph.inDegree(s);
	}

	public int outDegree(Integer s) {
		return transitionGraph.outDegree(s);
	}

	/**
	 * The states reachable from {@code s}, including {@code s} itself.
	 */
	public Set<Integer> reachableStates(Integer s) {
		return com.google.common.graph.Graphs.reachableNodes(transitionGraph.asGraph(), s);
	}

	// --- states ---

	public void addState(Integer n) {
		transitionGraph.addNode(n);
		fireStateAdded(n);
	}

	/**
	 * Removes a state and everything that referred to it: its edges, its accepting mark, and its
	 * claim on being the initial state. A caller that wants to undo this must capture that metadata
	 * first -- see the deleteStates command.
	 * <p>
	 * The state's output symbol is deliberately kept, so that resurrecting the state on undo does
	 * not silently blank a Moore output symbol.
	 */
	public void deleteState(Integer n) {
		transitionGraph.removeNode(n);
		acceptingStates.remove(n);
		if (initialState == n) {
			initialState = -1;
		}
		fireStateRemoved(n);
	}

	public Set<Integer> getStates() {
		return transitionGraph.nodes();
	}

	public int nStates() {
		return transitionGraph.nodes().size();
	}

	public int nTransitions() {
		return transitionGraph.edges().size();
	}

	/**
	 * The state's output symbol (Moore machines). Empty string when unset.
	 */
	public String getStateOutput(Integer n) {
		return stateOutput.getOrDefault(n, "");
	}

	public void setStateOutput(Integer n, String output) {
		stateOutput.put(n, output);
	}

	/**
	 * Every state's output symbol, for saving.
	 */
	public Map<Integer, String> getStateOutputs() {
		return Collections.unmodifiableMap(stateOutput);
	}

	// --- initial & accepting ---

	public int getInitialState() {
		return initialState;
	}

	/**
	 * @param n the state to start from, or -1 for none
	 */
	public void setInitialState(int n) {
		if (n != -1) {
			requireState(n);
		}
		initialState = n;
	}

	public boolean isAccepting(Integer i) {
		return acceptingStates.contains(i);
	}

	public void toggleAccepting(Integer i) {
		if (!acceptingStates.remove(i)) {
			acceptingStates.add(i);
		}
	}

	public void setAccepting(Integer i, boolean accepting) {
		if (accepting) {
			acceptingStates.add(i);
		} else {
			acceptingStates.remove(i);
		}
	}

	public Set<Integer> getAcceptingStates() {
		return Collections.unmodifiableSet(acceptingStates);
	}

	// --- DPA configuration ---

	public DpaOptions getDpaOptions() {
		return dpaOptions;
	}

	public void setDpaOptions(DpaOptions options) {
		dpaOptions = options;
	}

	// --- ID allocation ---

	/**
	 * After load, set nextStateID to next free int.
	 */
	public void setnextStateID(int n) {
		nextStateID = n;
	}

	public int getNextIdAndInc() {
		nextStateID++;
		return nextStateID - 1;
	}

	public int getLastID() {
		return nextStateID - 1;
	}

	/**
	 * The next ID that will be handed out; snapshotted so a reload keeps allocating fresh IDs.
	 */
	public int getNextStateID() {
		return nextStateID;
	}
}
