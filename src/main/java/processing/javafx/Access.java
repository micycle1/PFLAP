package processing.javafx;

import javafx.scene.canvas.GraphicsContext;
import javafx.stage.Stage;

import processing.core.PApplet;

public final class Access {

	private Access() {
	}

	public static void setSketch(PSurfaceFX surface, PApplet sketch) {
		surface.sketch = sketch;
	}

	public static Stage getStage(PSurfaceFX surface) {
		return surface.stage;
	}

	public static void setStage(PSurfaceFX surface, Stage stage) {
		surface.stage = stage;
	}

	public static void setContext(PSurfaceFX surface, GraphicsContext context) {
		surface.fx.context = context;
	}
}
