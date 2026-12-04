package com.gameplay.uiux.widget.button;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class Button {

	/*--------------------------------------------------------------------------------------------------------------
	.	Fields																										*/

	private final String label;
	private final Runnable action;
	private final Rectangle bounds = new Rectangle();

	private boolean hovered;
	private boolean pressed;
	private boolean enabled = true;

	/*--------------------------------------------------------------------------------------------------------------
	.	Constructor																									*/

	public Button(String label, Runnable action) {
		this.label = label;
		this.action = action;
	}

	/*--------------------------------------------------------------------------------------------------------------
	.	Layout																										*/

	//	Đặt vị trí / kích thước (toạ độ của màn hình logic, không phải pixel cửa sổ)
	public Button setBounds(int x, int y, int width, int height) {
		bounds.setBounds(x, y, width, height);
		return this;
	}

	public Button setEnabled(boolean enabled) {
		this.enabled = enabled;
		if (!enabled) {
			hovered = pressed = false;
		}
		return this;
	}

	/*--------------------------------------------------------------------------------------------------------------
	.	Input (Screen gọi vào)																						*/

	public void mouseMoved(int x, int y) {
		hovered = enabled && bounds.contains(x, y);
	}

	public void mousePressed(int x, int y) {
		pressed = enabled && bounds.contains(x, y);
	}

	//	Thả chuột trong vùng nút mà lúc nhấn cũng ở trong nút thì mới tính là bấm
	public boolean mouseReleased(int x, int y) {
		boolean clicked = enabled && pressed && bounds.contains(x, y);
		pressed = false;
		if (clicked) {
			action.run();
		}
		return clicked;
	}

	/*--------------------------------------------------------------------------------------------------------------
	.	Paint																										*/

	public void paint(Graphics2D g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		int alpha = !enabled ? 80 : pressed ? 230 : hovered ? 190 : 140;
		Shape shape = new RoundRectangle2D.Float(bounds.x, bounds.y, bounds.width, bounds.height, 18, 18);

		g2.setColor(new Color(20, 24, 48, alpha));
		g2.fill(shape);
		g2.setColor(new Color(255, 255, 255, hovered ? 255 : 160));
		g2.setStroke(new BasicStroke(2f));
		g2.draw(shape);

		g2.setFont(g2.getFont().deriveFont(Font.BOLD, 22f));
		FontMetrics fm = g2.getFontMetrics();
		int textX = bounds.x + (bounds.width - fm.stringWidth(label)) / 2;
		int textY = bounds.y + (bounds.height - fm.getHeight()) / 2 + fm.getAscent() + (pressed ? 2 : 0);
		g2.setColor(enabled ? Color.WHITE : new Color(255, 255, 255, 110));
		g2.drawString(label, textX, textY);
		g2.dispose();
	}

	public boolean click(int x, int y) {
		if (!enabled || !bounds.contains(x, y)) {
			return false;
		}
		action.run();
		return true;
	}
}
