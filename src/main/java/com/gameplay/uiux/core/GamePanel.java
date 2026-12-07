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
				screens.onClick(event.getX(), event.getY());
				repaint();
			}
		});
		addKeyListener(new KeyAdapter() {
		   @Override
		   public void keyPressed(KeyEvent event) {
		      screens.onKey(event);
		      repaint();
		   }

		   //  Chữ gõ vào (kể cả bộ gõ tiếng Việt): NameInputScreen đọc từ KEY_TYPED
		   @Override
		   public void keyTyped(KeyEvent event) {
		      screens.onKey(event);
		      repaint();
		   }
		});
		addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
			@Override
			public void mouseMoved(java.awt.event.MouseEvent e) {
				screens.onMouseMove(e.getX(), e.getY());			//	Không cần repaint: timer 33ms bên dưới đã vẽ lại liên tục
			}
		});

		new Timer(33, e -> repaint()).start();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	@Override
	protected void paintComponent(Graphics graphics) {
		super.paintComponent(graphics);		//	Tô nền

		Graphics2D g = (Graphics2D) graphics.create();	//	Bản sao: màn hình đổi màu / font không ảnh hưởng lần vẽ sau
		try {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			screens.paint(g, getWidth(), getHeight());
		} finally {
			g.dispose();
		}
	}
}