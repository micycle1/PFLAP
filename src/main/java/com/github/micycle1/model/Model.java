package com.github.micycle1.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.google.common.graph.MutableNetwork;
import com.google.common.graph.NetworkBuilder;

import com.github.micycle1.machines.DFA;

/**
 * Contains live machine, and data needed by machine to run
 * @author micycle1
 */
public final class Model {

	private static Machine m = new DFA(); // runs on model data
	public static MutableNetwork<Integer, LogicalTransition> transitionGraph; // logical transitions

	private static int initialState = -1; // -1 = none
	public static final HashSet<Integer> acceptingStates;
	/**
	 * Per-state output symbol, used by Moore machines. Keyed by state ID.
	 */
	private static final Map<Integer, String> stateOutput = new HashMap<>();

	private static int nextStateID = 0;

	private static final List<ModelListener> listeners = new ArrayList<>();

	private static DpaOptions dpaOptions = DpaOptions.defaults();

	static {
		transitionGraph = NetworkBuilder.directed().allowsParallelEdges(true).expectedNodeCount(50)
				.expectedEdgeCount(200).allowsSelfLoops(true).build();
		acceptingStates = new HashSet<>();
	}

	/**
	 * Registers a listener for model changes. Listeners survive {@link #reset(Machine)}.
	 */
	public static void addListener(ModelListener l) {
		listeners.add(l);
	}

	public static void removeListener(ModelListener l) {
		listeners.remove(l);
	}

	private static void fireTransitionsChanged() {
		listeners.forEach(ModelListener::onTransitionsChanged);
	}

	private static void fireStateAdded(Integer n) {
		listeners.forEach(l -> l.onStateAdded(n));
	}

	private static void fireStateRemoved(Integer n) {
		listeners.forEach(l -> l.onStateRemoved(n));
	}

	/**
	 * Note: listeners are deliberately not cleared -- they are wired up once at startup and must
	 * survive a machine change.
	 */
	public static void reset(Machine m) {
		Model.m = m;
		transitionGraph = NetworkBuilder.directed().allowsParallelEdges(true).expectedNodeCount(50)
				.expectedEdgeCount(200).allowsSelfLoops(true).build();
		acceptingStates.clear();
		stateOutput.clear();
		dpaOptions = DpaOptions.defaults();
		initialState = -1;
		nextStateID = 0;
	}

	/**
	 * Runs the live machine to completion. The caller decides how to present the result -- the model
	 * raises no notifications of its own.
	 */
	public static RunResult run(String input) {
		return m.run(input);
	}

	public static StepResult beginStep(String input) {
		return m.beginStep(input);
	}

	public static StepResult stepForward() {
		return m.stepForward();
	}

	public static StepResult stepBackward(Integer s) {
		return m.stepBackward(s);
	}

	public static boolean assureUniqueTransition(LogicalTransition t) { // does this work for all?
		for (LogicalTransition a : transitionGraph.outEdges(t.getTail())) {
			if (a.getSymbol() == t.getSymbol() && a.getStackPop() == t.getStackPop()
					&& a.getStackPush().equals(t.getStackPush())) {
				return false;
			}
		}
		return true;
	}

	public static void addTransition(LogicalTransition t) {
		transitionGraph.addEdge(t.tail, t.head, t);
		fireTransitionsChanged();
	}

	public static void addTransition(ArrayList<LogicalTransition> transitions) {
		for (LogicalTransition t : transitions) {
			transitionGraph.addEdge(t.tail, t.head, t);
		}
		fireTransitionsChanged();
	}

	public static void deleteTransition(LogicalTransition t) {
		transitionGraph.removeEdge(t);
		fireTransitionsChanged();
	}

	public static void deleteTransition(ArrayList<LogicalTransition> transitions) {
		for (LogicalTransition t : transitions) {
			transitionGraph.removeEdge(t); // delete all transitions it represented
		}
		fireTransitionsChanged();
	}

	public static void addState(Integer n) {
		transitionGraph.addNode(n);
		fireStateAdded(n);
	}

	public static void deleteState(Integer n) {
		// NOTE: the state's output symbol is deliberately NOT removed. The view parks the deleted
		// State in its 'disposedStates' graveyard so that undo can resurrect it; dropping the
		// output here would silently blank a Moore symbol on undo.
		transitionGraph.removeNode(n);
		fireStateRemoved(n);
	}
	
	public static ArrayList<LogicalTransition> getConnectingTransitions(Integer s) {
		return new ArrayList<>(transitionGraph.incidentEdges(s));
	}
	
	public static DpaOptions getDpaOptions() {
		return dpaOptions;
	}

	public static void setDpaOptions(DpaOptions options) {
		dpaOptions = options;
	}

	/**
	 * After load, set nextStateID to next free int.
	 */
	public static void setnextStateID(int n) {
		nextStateID = n;
	}
	
	public static int getInitialState() {
		return initialState;
	}

	public static void setInitialState(int n) {
		initialState = n;
	}

	public static int getNextIdAndInc() {
		nextStateID++;
		return nextStateID - 1;
	}

	public static int getLastID() {
		return nextStateID - 1;
	}

	public static Set<Integer> getStates() {
		return transitionGraph.nodes();
	}

	public static boolean isAccepting(Integer i) {
		return acceptingStates.contains(i);
	}

	/**
	 * The state's output symbol (Moore machines). Empty string when unset.
	 */
	public static String getStateOutput(Integer n) {
		return stateOutput.getOrDefault(n, "");
	}

	public static void setStateOutput(Integer n, String output) {
		stateOutput.put(n, output);
	}

	public static int nTransitions() {
		return transitionGraph.edges().size();
	}

	public static int nStates() {
		return transitionGraph.nodes().size();
	}

}
