package com.gameplay.uiux.widget.button;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class ButtonGroup {

	private final List<Button> buttons = new ArrayList<>();

	public ButtonGroup add(Button button) {
		buttons.add(button);
		return this;
	}

	//	Xếp các nút thành cột dọc, căn giữa quanh centerX
	public ButtonGroup layoutColumn(int centerX, int top, int width, int height, int gap) {
		int y = top;
		for (Button button : buttons) {
			button.setBounds(centerX - width / 2, y, width, height);
			y += height + gap;
		}
		return this;
	}

	public void mouseMoved(int x, int y) {
		buttons.forEach(b -> b.mouseMoved(x, y));
	}

	public void mousePressed(int x, int y) {
		buttons.forEach(b -> b.mousePressed(x, y));
	}

	public void mouseReleased(int x, int y) {
		for (Button button : buttons) {
			if (button.mouseReleased(x, y)) {
				return;												//	Một lần thả chỉ bấm được một nút
			}
		}
	}

	public void paint(Graphics2D g) {
		buttons.forEach(b -> b.paint(g));
	}

	public boolean click(int x, int y) {
		for (Button button : buttons) {
			if (button.click(x, y)) {
				return true;
			}
		}
		return false;
	}
}
