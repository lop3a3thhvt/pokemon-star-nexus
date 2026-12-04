package com.gameplay.uiux.screen.menu;

import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.widget.button.Button;
import com.gameplay.uiux.widget.button.ButtonGroup;

import java.awt.*;
import java.util.List;

public class MainMenuScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.  Constants                                                                            */

	private static final int BUTTON_WIDTH = 320;
	private static final int BUTTON_HEIGHT = 56;
	private static final int BUTTON_GAP = 18;

	/*------------------------------------------------------------------------------------------------------------------
	.  Entry                                                                                */

	//  Một mục của menu: chữ trên nút + việc làm khi bấm
	public record Entry(String label, Runnable action) {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Fields																											*/

	private final ButtonGroup buttons = new ButtonGroup();
	private final int count;

	/*------------------------------------------------------------------------------------------------------------------
	.  Constructor                                                                          							*/

	public MainMenuScreen(List<Entry> entries) {
		this.count = entries.size();
		for (Entry entry : entries) {
			buttons.add(new Button(entry.label(), entry.action()));
		}
	}

	public MainMenuScreen(Entry... entries) {
		this(List.of(entries));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Rendering                                                                            							*/

	@Override
	public void paint(Graphics2D g, int width, int height) {
		g.setPaint(new GradientPaint(0, 0, new Color(8, 10, 28), 0, height, new Color(30, 22, 64)));
		g.fillRect(0, 0, width, height);

		int totalHeight = count * BUTTON_HEIGHT + Math.max(0, count - 1) * BUTTON_GAP;
		buttons.layoutColumn(width / 2, (height - totalHeight) / 2, BUTTON_WIDTH, BUTTON_HEIGHT, BUTTON_GAP);
		buttons.paint(g);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Input                                                                                							*/

	@Override
	public void onClick(int x, int y) {
		buttons.click(x, y);
	}
}
