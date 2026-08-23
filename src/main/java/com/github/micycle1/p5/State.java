package com.github.micycle1.p5;

import static com.github.micycle1.main.Consts.initialNodeIndicatorSize;
import static com.github.micycle1.main.Consts.stateRadius;

import static com.github.micycle1.main.PFLAP.cp5Font;
import static com.github.micycle1.main.PFLAP.p;
import static com.github.micycle1.main.PFLAP.stateColour;
import static com.github.micycle1.main.PFLAP.stateSelectedColour;

import com.github.micycle1.commands.deleteStates;
import com.github.micycle1.commands.relabelState;
import com.github.micycle1.commands.resizeState;
import com.github.micycle1.commands.setInitialState;
import com.github.micycle1.commands.setStateOutput;
import com.github.micycle1.commands.toggleAccepting;

import controlP5.CallbackEvent;
import controlP5.CallbackListener;
import controlP5.ControlEvent;
import controlP5.ControlListener;
import controlP5.ControlP5;
import controlP5.ListBox;
import controlP5.Slider;
import controlP5.Textfield;

import com.github.micycle1.main.Consts;
import com.github.micycle1.main.Functions;
import com.github.micycle1.main.PFLAP;
import com.github.micycle1.automaton.MachineType;

import com.github.micycle1.automaton.AutomatonModel;

import processing.core.PApplet;
import processing.core.PGraphics;
import processing.core.PVector;

public class State {

	private String label;
	private ControlP5 cp5, resizeGUI;
	private ListBox stateOptions;
	private Slider sizeSlider;
	private ControlListener listener, sizeSliderListener;
	private Textfield moorePushInput;
	private boolean selected = false, highlighted = false;
	private PVector position, selectedPosition;

	private int radius = stateRadius, highlightColor;
	/** The size the resize slider opened at, so the whole drag becomes one undo step. */
	private int radiusBeforeResize;
	private final int abstractID;

	/**
	 * The graphical node reads accepting/initial/output straight off the model when drawing, rather
	 * than holding its own copy.
	 */
	private static MachineType type() {
		return PFLAP.PApplet.app.type();
	}

	private static AutomatonModel model() {
		return PFLAP.PApplet.app.model();
	}

	private static State renameState;
	private static final Textfield rename;
	private static final PGraphics initialIndicator;

	static { // only one rename box for all States (class-based)
		// @formatter:off
		rename = PFLAP.cp5.addTextfield("Rename State");
		rename.hide()
		.setSize(45, 20)
		.setFocus(false)
		.addCallback(new CallbackListener() {
			@Override
			public void controlEvent(CallbackEvent input) {
				if (input.getAction() == 100) {
				PFLAP.PApplet.app.history().buffer(
						new relabelState(PFLAP.PApplet.app, renameState.abstractID, rename.getStringValue()));
				rename.setFocus(false).hide();
				rename.clear();
				renameState = null;
				PFLAP.allowGUIInterraction = true;
				}
			}
		});
		// @formatter:on

		initialIndicator = p.createGraphics(50, 50);
		initialIndicator.beginDraw();
		initialIndicator.fill(255, 0, 0);
		initialIndicator.noStroke();
		initialIndicator.triangle(0, 0, 0, initialNodeIndicatorSize * 2, initialNodeIndicatorSize,
				initialNodeIndicatorSize);
		initialIndicator.endDraw();
	}

	public State(PVector XY, int liveID) {
		label = "q" + liveID;
		this.abstractID = liveID;
		position = XY;
		initCP5();
	}

	/**
	 * Rebuilds a node from a saved layout, keeping its label and size.
	 */
	public State(PVector XY, int id, String label, int radius) {
		this.label = label;
		this.abstractID = id;
		this.radius = radius;
		position = XY;
		initCP5();
	}

	public void initCP5() {
		cp5 = new ControlP5(p);
		cp5.setFont(cp5Font);
		resizeGUI = new ControlP5(p);
		resizeGUI.setFont(cp5Font);

		// @formatter:off
		sizeSlider = resizeGUI.addSlider("Size Slider")
				.setWidth(100)
				.setHeight(15)
				.setMin(25)
				.setMax(150)
				// The node's own radius, not the default: a node rebuilt from a save file at a
				// non-default size would otherwise hand the slider 50 and jump on first touch.
				// Range before value, so a saved radius above the default 0..100 is not clamped.
				.setValue(radius)
				.setSliderMode(Slider.FLEXIBLE)
				.hide()
				;
		// @formatter:on
		sizeSliderListener = new ControlListener() {
			@Override
			public void controlEvent(ControlEvent radiusChange) {
				radius = (int) sizeSlider.getValue();
				com.github.micycle1.main.PFLAP.PApplet.view.rebuild();
			}
		};
		sizeSlider.addListener(sizeSliderListener);

		listener = new ControlListener() {
			@Override
			public void controlEvent(ControlEvent optionSelected) {
				stateOptions.hide();
				switch ((int) optionSelected.getValue()) {
					case 0 : // Add Self-Transition
						PFLAP.allowGUIInterraction = false;
						PFLAP.PApplet.view.entryArrow(State.this, State.this);
						break;
					case 1 : // Set As Initial
						PFLAP.PApplet.app.history().buffer(new setInitialState(PFLAP.PApplet.app, abstractID));
						break;
					case 2 : // Toggle Accepting
						PFLAP.PApplet.app.history().buffer(new toggleAccepting(abstractID));
						break;
					case 3 : // Relabel
						renameState = State.this;
						PFLAP.allowGUIInterraction = false;
						rename.setPosition(position.x - rename.getWidth() / 2, position.y + 30);
						rename.setFocus(true);
						rename.show();
						break;
					case 4 : // Resize
						radiusBeforeResize = radius;
						sizeSlider.bringToFront();
						resizeGUI.show();
						sizeSlider.show();
						break;
					case 5 : // Delete
						PFLAP.PApplet.app.history().buffer(
								new deleteStates(PFLAP.PApplet.app, java.util.Set.of(abstractID)));
						break;
					case 6 : // Info
						Notification.addStateInfoNotification(State.this);
						break;
					case 7 : // Moore Input
						moorePushInput.setFocus(true).show();
						PFLAP.allowGUIInterraction = false;
						break;
				}
			}
		};
		stateOptions = cp5.addListBox("           Options");
		// @formatter:off
		stateOptions.addItems(new String[]{"Add Self-Transition", "Set As Inititial",
				"Toggle Accepting", "Relabel", "Resize", "Delete", "State Info"})
			.setWidth(140)
			.setBarHeight(35)
			.setColorLabel(Functions.colorToRGB(PFLAP.stateColour.invert()))
			.setItemHeight(25)
			.setColorValue(Functions.colorToRGB(PFLAP.stateColour.invert()))
			.setColorBackground(Functions.colorToRGB(PFLAP.stateColour))
			.setColorActive(Functions.colorToRGB(PFLAP.stateColour))
			.setColorForeground(Functions.darkenColor(PFLAP.stateColour, 0.33f)) // Mouseover
			.addListener(listener)
			.hide();
		// @formatter:on
		if (type().hasStateOutput()) {
			stateOptions.addItems(new String[]{"Set State Output"});
			moorePushInput = cp5.addTextfield("Set State Output").setSize(45, 20).keepFocus(true)
					.addCallback(new CallbackListener() {
						@Override
						public void controlEvent(CallbackEvent input) {
							if (input.getAction() == 100) {
								if (moorePushInput.getStringValue().length() > 0) {
									PFLAP.PApplet.app.history().buffer(new setStateOutput(PFLAP.PApplet.app, abstractID,
											Functions.testForLambda(moorePushInput.getStringValue())));
									PFLAP.allowGUIInterraction = true;
									moorePushInput.setFocus(false).hide();
								} else {
									Notification.addNotification(Consts.notificationData.symbolInvalid);
								}
							}
						}
					});
			if (model().getStateOutput(abstractID).isEmpty()) {
				moorePushInput.setFocus(true).show();
				PFLAP.allowGUIInterraction = false;
			} else {
				moorePushInput.setFocus(false).hide();
				PFLAP.allowGUIInterraction = true;
			}

		}
		cp5.setPosition((int) this.position.x + 10, (int) this.position.y + 10);
		resizeGUI.setPosition((int) (position.x) - 50, (int) (position.y));
	}

	public final void disposeUI() {
		cp5.dispose();
	}

	public void draw() {

		if (model().getInitialState() == abstractID) {
			p.image(initialIndicator, position.x - radius / 2 - 14, position.y - initialNodeIndicatorSize);
		}
		if (!selected) {
			if (highlighted) {
				p.fill(highlightColor);
			} else {
				p.fill(Functions.colorToRGB(stateColour));
			}
			p.ellipse(position.x, position.y, radius, radius);
			p.fill(0);
		} else {
			p.fill(Functions.colorToRGB(stateSelectedColour));
			p.ellipse(position.x, position.y, radius, radius);
			p.fill(255);
		}
		if (model().isAccepting(abstractID)) {
			p.noFill();
			p.strokeWeight(2);
			p.ellipse(position.x, position.y, radius - 9, radius - 9);
			p.strokeWeight(3);
		}
		p.textSize(PApplet.max(14, (PApplet.sqrt(radius) * 10) - 50));
		p.text(label, position.x, position.y);
		if (type().hasStateOutput()) {
			p.fill(0);
			p.textAlign(PApplet.LEFT);
			p.textSize(18);
			p.text("[" + model().getStateOutput(abstractID) + "]", position.x + 5 + radius / 2, position.y + 5 - radius / 2);
			p.textAlign(PApplet.CENTER, PApplet.CENTER);
		}
		highlighted = false;
	}

	public void setPosition(PVector position) {
		this.position = position;
		cp5.setPosition((int) this.position.x + 10, (int) this.position.y + 10);
		resizeGUI.setPosition((int) (position.x) - 50, (int) (position.y));
	}

	public void select() {
		stateOptions.open();
		selected = true;
		selectedPosition = position;
	}

	public void deselect() {
		hideUI();
		// Dismissing the slider ends the resize gesture, so record the net change now rather than
		// once per value the drag passed through.
		if (sizeSlider.isVisible() && radius != radiusBeforeResize) {
			PFLAP.PApplet.app.history().buffer(new resizeState(abstractID, radiusBeforeResize, radius));
			radiusBeforeResize = radius;
		}
		resizeGUI.hide();
		selected = false;
		selectedPosition = null;
	}

	public void highLight(int highlightColor) {
		this.highlightColor = highlightColor;
		highlighted = true;
		deselect();
	}

	public PVector getPosition() {
		return position;
	}

	public String getMoorePush() {
		return model().getStateOutput(abstractID);
	}

	public PVector getSelectedPosition() {
		return selectedPosition;
	}

	public void setLabel(String label) {
		this.label = label;
	}

	public void setRadius(int radius) {
		this.radius = radius;
		radiusBeforeResize = radius;
		// Silently, or the slider's own listener would set the radius we just set and rebuild again.
		sizeSlider.setBroadcast(false);
		sizeSlider.setValue(radius);
		sizeSlider.setBroadcast(true);
		PFLAP.PApplet.view.rebuild();
	}

	public String getLabel() {
		return label;
	}

	public int getRadius() {
		return radius;
	}

	public int getID() {
		return abstractID;
	}

	private void hideUI() {
		stateOptions.hide();
	}

	public void showUI() {
		stateOptions.show();
	}

	public boolean isMouseOver() {
		return (cp5.isMouseOver() && cp5.isVisible()) || (resizeGUI.isMouseOver() && sizeSlider.isVisible());
	}

	public boolean isSelected() {
		return selected;
	}
}