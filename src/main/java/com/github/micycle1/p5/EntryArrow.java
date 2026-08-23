package com.github.micycle1.p5;

import static com.github.micycle1.main.Consts.notificationData.symbolInvalid;
import static com.github.micycle1.main.Consts.notificationData.transitionInvalid;

import static com.github.micycle1.main.Functions.angleBetween;
import static com.github.micycle1.main.Functions.testForLambda;

import static com.github.micycle1.main.PFLAP.cp5Font;
import static com.github.micycle1.main.PFLAP.p;

import static processing.core.PApplet.cos;
import static processing.core.PApplet.sin;
import static processing.core.PConstants.TWO_PI;

import processing.core.PVector;

import com.github.micycle1.commands.addTransition;

import controlP5.CallbackEvent;
import controlP5.CallbackListener;
import controlP5.ControlP5;
import controlP5.Textfield;

import com.github.micycle1.main.HistoryHandler;
import com.github.micycle1.main.PFLAP;

import java.util.List;

import com.github.micycle1.automaton.MachineType.EntryField;
import com.github.micycle1.automaton.Transition;
import com.github.micycle1.automaton.AutomatonModel;

/**
 * Temporary arrow that displays between user adding arrow and entering transition info
 */
public final class EntryArrow {
	private Textfield transitionSymbolEntry;
	private ControlP5 cp5;
	private char transitionSymbol, stackPop;
	private String stackPush = "";
	private State head, tail;
	/**
	 * The model IDs of head/tail, resolved once here at the UI boundary so that the model never has
	 * to translate graphical objects into IDs.
	 */
	private final int headID, tailID;
	private PVector midPoint, directHead;
	private float angle;
	public boolean dispose = false;

	private static enum entryTypes {
		SYMBOL, POP, PUSH;
	}
	private entryTypes entryType = entryTypes.SYMBOL;

	/**
	 * The field the user is prompted for after {@code current}, or null when this machine asks
	 * for nothing more.
	 */
	private static EntryField nextField(EntryField current) {
		List<EntryField> fields = PFLAP.PApplet.app.type().entryFields();
		int i = fields.indexOf(current);
		return (i >= 0 && i + 1 < fields.size()) ? fields.get(i + 1) : null;
	}

	public EntryArrow(State head, State tail) {
		this.head = head;
		this.tail = tail;
		this.headID = PFLAP.PApplet.view.getIDByState(head);
		this.tailID = PFLAP.PApplet.view.getIDByState(tail);
		midPoint = new PVector((head.getPosition().x + tail.getPosition().x) / 2,
				(head.getPosition().y + tail.getPosition().y) / 2);
		angle = angleBetween(head.getPosition(), tail.getPosition()) % TWO_PI;
		directHead = new PVector(head.getPosition().x + head.getRadius() * -0.5f * cos(angle),
				head.getPosition().y + head.getRadius() * -0.5f * sin(angle));
		initCP5();
	}

	public void draw() {
		if (!head.equals(tail)) {
			p.noFill();
			p.stroke((float) PFLAP.transitionColour.getRed(), (float) PFLAP.transitionColour.getGreen(),
					(float) PFLAP.transitionColour.getBlue(), 80); // 80
			p.pushMatrix();
			p.translate(directHead.x, directHead.y);
			p.rotate(angle);
			p.beginShape();
			p.vertex(-10, -7);
			p.vertex(0, 0);
			p.vertex(-10, 7);
			p.endShape();
			p.popMatrix();
			p.strokeWeight(2);
			p.line(tail.getPosition().x, tail.getPosition().y, head.getPosition().x, head.getPosition().y);
		}
	}

	private void kill() {
		cp5.dispose();
		dispose = true;
	}

	private void initCP5() {
		cp5 = new ControlP5(p);
		cp5.setFont(cp5Font);
		transitionSymbolEntry = cp5.addTextfield("Symbol Entry").setColorLabel(0).setLabel("").setSize(30, 15)
				.setFocus(true).addCallback(new CallbackListener() {
					@Override
					public void controlEvent(CallbackEvent input) {
						if (input.getAction() == 100) {
							String tempSymbol = transitionSymbolEntry.getStringValue();
							if (tempSymbol.length() == 1 && entryType != entryTypes.PUSH) {
								entry(entryType);
							} else {
								if (entryType == entryTypes.PUSH && tempSymbol.length() > 0) {
									entry(entryType);
								} else {
									Notification.addNotification(symbolInvalid);
								}
							}
						}
					}
				});
		if (!head.equals(tail)) {
			transitionSymbolEntry.setPosition(midPoint.x - transitionSymbolEntry.getWidth() / 2, midPoint.y + 10);
		} else {
			transitionSymbolEntry.setPosition(head.getPosition().x - transitionSymbolEntry.getWidth() / 2,
					head.getPosition().y + head.getRadius() / 4 + transitionSymbolEntry.getHeight() * 2);
		}
	}

	private void entry(entryTypes entryType) {
		transitionSymbolEntry.clear();
		switch (entryType) {
			case SYMBOL :
				transitionSymbol = testForLambda(transitionSymbolEntry.getStringValue().charAt(0));
				EntryField next = nextField(EntryField.SYMBOL);
				if (next != null) {
					this.entryType = entryTypes.valueOf(next.name());
					return;
				}
				break;
			case POP :
				stackPop = testForLambda(transitionSymbolEntry.getStringValue().charAt(0));
				this.entryType = entryTypes.PUSH;
				return;
			case PUSH :
				stackPush = testForLambda(transitionSymbolEntry.getStringValue());
		}

		Transition t = new Transition(headID, tailID, transitionSymbol, stackPop, stackPush);

		if (PFLAP.PApplet.app.model().assureUniqueTransition(t)) {
			PFLAP.PApplet.app.history().buffer(new addTransition(t));
			transitionSymbolEntry.hide();
		} else {
			Notification.addNotification(transitionInvalid);
			entryType = entryTypes.SYMBOL;
		}
		PFLAP.allowGUIInterraction = true;
		kill();
	}
}
