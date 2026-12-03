package com.gameplay.uiux.core;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public final class GamePanel extends JPanel {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final ScreenManager screens;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public GamePanel(ScreenManager screens, int width, int height) {
		this.screens = screens;
		setPreferredSize(new Dimension(width, height));
		setBackground(new Color(0x1b1f3a));
		setFocusable(true);		//	Cần để nhận phím

		screens.setRepaintRequest(this::repaint);
		addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent event) {
				requestFocusInWindow();
				Screen current = screens.getCurrent();
				if (current != null) {
					current.onClick(event.getX(), event.getY());
					repaint();
				}
			}
		});
		addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent event) {
				Screen current = screens.getCurrent();
				if (current != null) {
					current.onKey(event);
					repaint();
				}
			}
		});
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	@Override
	protected void paintComponent(Graphics graphics) {
		super.paintComponent(graphics);		//	Tô nền
		Screen current = screens.getCurrent();
		if (current == null) {
			return;
		}

		Graphics2D g = (Graphics2D) graphics.create();	//	Bản sao: màn hình đổi màu / font không ảnh hưởng lần vẽ sau
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			current.paint(g, getWidth(), getHeight());
		} finally {
			g.dispose();
		}
	}
}
