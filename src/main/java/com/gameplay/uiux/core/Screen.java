package com.gameplay.uiux.core;

import java.awt.*;
import java.awt.event.KeyEvent;

public interface Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.	Lifecycle																										*/

	default void onEnter() {}

	default void onExit() {}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	void paint(Graphics2D g, int width, int height);

	/*------------------------------------------------------------------------------------------------------------------
	.	Input																											*/

	//	Chuột bấm tại (x, y)
	default void onClick(int x, int y) {
	}

	//	Phím được nhấn
	default void onKey(KeyEvent event) {
	}

	default void onMouseMove(int x, int y) {}
}
