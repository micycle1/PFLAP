package com.github.micycle1.transitionView;

import static com.github.micycle1.main.Functions.withinRange;
import static com.github.micycle1.main.Functions.withinRegion;

import static processing.core.PApplet.constrain;
import static processing.core.PConstants.CENTER;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;

import com.github.micycle1.commands.addState;

import com.github.micycle1.main.Consts;
import com.github.micycle1.main.Functions;
import com.github.micycle1.main.AppContext;
import com.github.micycle1.main.PFLAP;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.ModelListener;

import com.github.micycle1.p5.AbstractArrow;
import com.github.micycle1.p5.BezierArrow;
import com.github.micycle1.p5.DirectArrow;
import com.github.micycle1.p5.EntryArrow;
import com.github.micycle1.p5.SelfArrow;
import com.github.micycle1.p5.State;

import processing.core.PApplet;
import processing.core.PVector;

/**
 * Renders the view of the abstract transitions etc.
 * handle initial & accepting state here, not in state class
 * @author micycle1
 */
public final class View implements ModelListener {

	private final ArrayList<AbstractArrow> liveTransitions; // rendered transitions (type of transition) or hashmap of tail state to transition
	private final BiMap<Integer, State> liveStates; // record of cp5 state objects
	private final BiMap<Integer, State> disposedStates; // non-live (after undo, etc)
	
	private PApplet p;
	private final AppContext context;
	private final AutomatonModel model;

	private EntryArrow entryArrow;

	public View(PApplet parent, AppContext context) {
		p = parent;
		this.context = context;
		this.model = context.model();
		liveTransitions = new ArrayList<>();
		liveStates = HashBiMap.create();
		disposedStates = HashBiMap.create();
	}
	
	public void moveState(State s, PVector pos) {
		s.setPosition(pos);
		liveTransitions.forEach(t -> t.update());
	}
	
	public void entryArrow(State head, State tail) {
		entryArrow = new EntryArrow(head, tail);
	}

	/**
	 * Called when user clicks to create a new state.
	 * Here the view calls the model, which then updates the view.
	 */
	public State newState(PVector mouseCoords) {
		// One ID for both: the node used to be labelled with liveStates.size() while the model was
		// keyed by the allocated ID, so after a delete the label and the ID disagreed.
		int id = model.getNextIdAndInc();
		State s = new State(mouseCoords, id);
		liveStates.put(id, s);
		context.history().buffer(new addState(id));
		return s;
	}
	
	@Override
	public void onTransitionsChanged() {
		rebuild();
	}

	@Override
	public void onStateAdded(Integer id) {
		rebuild(id);
	}

	@Override
	public void onStateRemoved(Integer id) {
		deleteState(id);
	}

	/**
	 * Called by the model, via {@link #onStateRemoved(Integer)}.
	 */
	private void deleteState(int n) {
		disposedStates.put(n, liveStates.get(n));
		disposedStates.get(n).deselect();
		liveStates.remove(n);
		rebuild();
	}

	public void dragging(State s, PVector mouseCoords) {
		if (liveStates.values().contains(s)) {
			liveTransitions.forEach(t -> t.update());
		}
		s.setPosition(mouseCoords);
	}

	/**
	 * Multi-state drag
	 */
	public void dragging(PVector mouseClickXY, PVector mouseCoords) {
		PVector offset = new PVector(mouseCoords.x - mouseClickXY.x, mouseCoords.y - mouseClickXY.y);
		for (State s : liveStates.values()) {
			if (s.isSelected()) {
				s.setPosition(new PVector(constrain(offset.x + s.getSelectedPosition().x, 0, p.width),
						constrain(offset.y + s.getSelectedPosition().y, 0, p.height)));
			}
		}
		liveTransitions.forEach(t -> t.update());
	}

	public void draw() {
		p.textAlign(CENTER, CENTER);
		p.strokeWeight(2);
		p.stroke(Functions.colorToRGB(PFLAP.transitionColour));
		p.textSize(18);
		p.noFill();
		liveTransitions.forEach(t -> t.draw());
		if (entryArrow != null) {
			if (entryArrow.dispose) {
				entryArrow = null;
			} else {
				entryArrow.draw();
			}
		}

		p.textSize(Consts.stateFontSize);
		p.stroke(0);
		p.strokeWeight(3);
		p.textAlign(CENTER, CENTER);
		liveStates.values().forEach(s -> s.draw());
	}
	
	public void highlightState(Integer state, Integer color) {
		liveStates.get(state).highLight(color);
	}

	public void selectAllStates() {
		for (State state : liveStates.values()) {
			state.select();
		}
	}

	public void deselectAllStates() {
		for (State state : liveStates.values()) {
			state.deselect();
		}
	}

	/**
	 * Invert user selection
	 */
	public void invertSelectedStates() {
		for (State state : liveStates.values()) {
			if (state.isSelected()) {
				state.deselect();
			} else {
				state.select();
			}
		}
	}
	
	public HashSet<Integer> getSelectedStates() {
		HashSet<Integer> selected = new HashSet<>();		
		for (Integer n : liveStates.keySet()) {
			if (liveStates.get(n).isSelected()) {
				selected.add(n);
			}
		}
		return selected;
	}
	
	/**
	 * Return live state GUI object corresponding to abstract ID
	 * @return
	 */
	public State getStateByID(int n) {
		return liveStates.get(n);
	}
	
	public Integer getIDByState(State s) {
		return liveStates.inverse().get(s);
	}

	public void hideUI() {
		liveTransitions.forEach(a -> a.hideUI());
	}

	/**
	 * Rebuilds list of p5 arrows
	 * todo Rebuild only those that are affected?
	 */
	public void rebuild() {
		checkInvariant();
		liveTransitions.forEach(t -> t.disposeUI());
		liveTransitions.clear();
		LinkedList<Transition> edges = new LinkedList<>(model.getTransitions());

		while (!edges.isEmpty()) {
			Transition edge = edges.poll();
			AbstractArrow a;
			State head = liveStates.get(edge.getHead()); // need to save livestates
			State tail = liveStates.get(edge.getTail());
			
			if (head.equals(tail)) {
				a = new SelfArrow(head, new ArrayList<Transition>(model.edgesConnecting(edge.getTail(), edge.getHead())));
			} else {
				if (model.edgesConnecting(edge.getHead(), edge.getTail()).size() == 0) {
					a = new DirectArrow(head, tail,
							new ArrayList<Transition>(model.edgesConnecting(edge.getTail(), edge.getHead())));
				} else {
					a = new BezierArrow(head, tail,
							new ArrayList<Transition>(model.edgesConnecting(edge.getTail(), edge.getHead())));
				}
			}
			edges.removeAll(model.edgesConnecting(edge.getTail(), edge.getHead()));
			liveTransitions.add(a);
		}
	}
	
	/**
	 * Every state in the model graph must have exactly one live GUI node, otherwise
	 * {@link #rebuild()} would NPE on an edge endpoint. Fail loudly instead.
	 */
	private void checkInvariant() {
		for (Integer n : model.getStates()) {
			if (!liveStates.containsKey(n)) {
				throw new IllegalStateException(
						"View/AutomatonModel desync: model state " + n + " has no live GUI node. live=" + liveStates.keySet()
								+ " disposed=" + disposedStates.keySet());
			}
		}
	}

	public void rebuild(Integer n) {
		if (disposedStates.keySet().contains(n)) {
			liveStates.put(n, disposedStates.get(n));
			disposedStates.remove(n);
		}
		rebuild();
	}
	
	public void reset() {
		liveTransitions.forEach(t -> t.disposeUI());
		liveTransitions.clear();
		liveStates.values().forEach(n -> n.disposeUI());
		liveStates.clear();
		disposedStates.values().forEach(n -> n.disposeUI());
		disposedStates.clear();
	}
	
	/**
	 * Where each live node currently sits, for saving.
	 */
	public ViewLayout exportLayout() {
		HashMap<Integer, ViewLayout.NodeLayout> nodes = new HashMap<>();
		liveStates.forEach((id, s) -> nodes.put(id, new ViewLayout.NodeLayout(s.getPosition().x, s.getPosition().y,
				s.getRadius(), s.getLabel())));
		return new ViewLayout(nodes);
	}

	/**
	 * Builds graphical nodes for a loaded layout. Called <i>before</i> the model is repopulated:
	 * restoring the model fires listener events that rebuild the arrows, and {@code rebuild}
	 * requires a node for every model state. {@code SaveFile.validate} has already checked that the
	 * two sides name the same states.
	 */
	public void applyLayout(ViewLayout layout) {
		layout.nodes().forEach((id, n) -> {
			State s = new State(new PVector(n.x(), n.y()), id, n.label(), n.radius());
			liveStates.put(id, s);
		});
	}

	public AbstractArrow transitionMouseOver(PVector mouseClick) {
		for (AbstractArrow a : liveTransitions) {
			if (a.isMouseOver(mouseClick)) {
				return a;
			}
		}
		return null;
	}

	public State stateMouseOver(PVector mouseClick) {
		for (State s : liveStates.values()) {
			if (withinRange(s.getPosition().x, s.getPosition().y, s.getRadius(), mouseClick.x, mouseClick.y)
					|| s.isMouseOver()) {
				return s;
			}
		}
		return null;
	}

	public void statesInRegion(PVector startPos, PVector mouseCoords) {
		liveStates.values().forEach(s -> s.deselect());
		for (State s : liveStates.values()) { // check for nodes in selection box
			if (withinRegion(s.getPosition(), startPos, mouseCoords)) {
				s.select();
			}
		}
	}
}