package com.github.micycle1.main;

import static com.github.micycle1.main.Consts.stepGUIPadding;
import static com.github.micycle1.main.Consts.notificationData.machineAccepted;
import static com.github.micycle1.main.Consts.notificationData.machineRejected;

import static com.github.micycle1.main.Functions.colorToRGB;
import static com.github.micycle1.main.PFLAP.p;

import controlP5.Button;
import controlP5.ControlEvent;
import controlP5.ControlListener;

import com.github.micycle1.automaton.StepSession;
import com.github.micycle1.main.PFLAP.PApplet;

import com.github.micycle1.p5.Notification;

import processing.core.PConstants;
import processing.core.PGraphics;

/**
 * The step-mode overlay: the border, the buttons, and the input/stack/output readout.
 * <p>
 * The stepping logic itself lives in {@link StepSession}, which knows nothing about Processing.
 * This class renders a session and raises the accept/reject notifications for it.
 * <p>Class is non-initialisable.<p/>
 */
public class Step {

	private static final Button closeStep, help;
	private static PGraphics staticGUI;

	private Step() {
		throw new AssertionError();
	}

	static {
		drawStaticGui();

		closeStep = new Button(PFLAP.cp5, "STEPCLOSE");
		//@formatter:off
		closeStep.addListener(new ControlListener() {
			@Override
			public void controlEvent(ControlEvent onClick) {
				endStep();
			}
		})
		.setSize(30, 18)
		.setLabel(" X")
		.setPosition(p.width - stepGUIPadding - 30 - 1, stepGUIPadding + 2)
		.setColorBackground(colorToRGB(80, 0, 0))
		.setColorForeground(colorToRGB(200, 0, 0))
		.setColorActive(colorToRGB(255, 0, 0))
		.hide()
		;
		help = new Button(PFLAP.cp5, "helpSTEP");
		help.addListener(new ControlListener() {
			@Override
			public void controlEvent(ControlEvent onClick) {
				PApplet.controller.stepModeHelp();
			}
		})
		.setSize(30, 18)
		.setLabel(" ?")
		.setPosition(p.width - stepGUIPadding - 60 - 1, stepGUIPadding + 2)
		.setColorBackground(colorToRGB(0, 0, 80))
		.setColorForeground(colorToRGB(0, 0, 200))
		.setColorActive(colorToRGB(0, 0, 255))
		.hide()
		;
		//@formatter:on
	}

	private static StepSession session() {
		return PApplet.app.stepSession();
	}

	public static void beginStep(String input) {
		session().begin(input);
		closeStep.show();
		help.show();
		PFLAP.allowGUIInterraction = false;
		announceIfTerminated();
	}

	protected static void endStep() {
		session().end();
		PFLAP.allowGUIInterraction = true;
		closeStep.hide();
		help.hide();
	}

	/**
	 * Raises the verdict notification once, on the step that reached it.
	 */
	private static void announceIfTerminated() {
		if (session().justTerminated()) {
			Notification.addNotification(session().isAccepted() ? machineAccepted : machineRejected);
		}
	}

	protected static void stepForward() {
		session().forward();
		announceIfTerminated();
	}

	protected static void stepBackward() {
		session().backward();
		announceIfTerminated();
	}

	protected static void draw() {
		StepSession s = session();
		if (s.isLive()) {
			p.image(staticGUI, 0, 0);
			p.textSize(20);
			p.fill(0, 0, 0);
			p.textAlign(PConstants.LEFT, PConstants.BOTTOM);
			p.text("Input: [" + s.getRemainingInput() + "]", stepGUIPadding * 2, p.height - 50);
			switch (PFLAP.mode) {
				case DFA :
					break;
				case DPA :
					p.text("Stack: [" + s.getStack() + "]", stepGUIPadding * 2, p.height - 30);
					break;
				case MEALY :
				case MOORE :
					p.text("Output: [" + s.getOutput() + "]", stepGUIPadding * 2, p.height - 30);
					break;
			}

			PApplet.view.highlightState(s.getLiveState(), colorToRGB(255, 0, 255));// specify color
			if (s.isAtVerdict()) {
				if (s.isAccepted()) {
					PApplet.view.highlightState(s.getLiveState(), colorToRGB(0, 255, 0));
				} else {
					PApplet.view.highlightState(s.getLiveState(), colorToRGB(255, 0, 0));
				}
			}
		}
	}

	/**
	 * Creates and caches step mode GUI border into a PGraphics object.
	 */
	private static void drawStaticGui() {
		int w = p.width;
		int h = p.height;
		staticGUI = p.createGraphics(w, h);
		staticGUI.beginDraw();
		staticGUI.stroke(0);
		staticGUI.strokeWeight(3);
		staticGUI.line(stepGUIPadding, stepGUIPadding, stepGUIPadding, h - stepGUIPadding);
		staticGUI.line(stepGUIPadding, stepGUIPadding, w - stepGUIPadding, stepGUIPadding);
		staticGUI.line(stepGUIPadding, h - stepGUIPadding, w - stepGUIPadding, h - stepGUIPadding);
		staticGUI.line(w - stepGUIPadding, stepGUIPadding, w - stepGUIPadding, h - stepGUIPadding);
		staticGUI.textSize(12);
		staticGUI.fill(0);
		staticGUI.textAlign(PConstants.LEFT, PConstants.TOP);
		staticGUI.text("Step Mode", stepGUIPadding + 5, stepGUIPadding + 5);
		staticGUI.strokeWeight(1);
		staticGUI.line(stepGUIPadding, stepGUIPadding + 20, w - stepGUIPadding, stepGUIPadding + 20);
		staticGUI.endDraw();
	}

	/**
	 * To be called when the app is resized by user to update button locations.
	 */
	public static void stageResized() {
		drawStaticGui();
		closeStep.setPosition(p.width - stepGUIPadding - 30 - 1, stepGUIPadding + 2);
		help.setPosition(p.width - stepGUIPadding - 60 - 1, stepGUIPadding + 2);
	}

}
