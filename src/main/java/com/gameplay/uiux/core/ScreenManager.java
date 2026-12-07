package com.gameplay.uiux.core;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Objects;

public class ScreenManager {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final long DEFAULT_FADE_MILLIS = 450;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private Screen current;
	private Runnable repaintRequest = () -> {};				//	Vẽ lại khi đổi màn (để trống nếu chưa có giao diện)

	//	Đang chuyển cảnh: màn cũ mờ dần, màn mới hiện dần
	private Screen fadingFrom;
	private long fadeStartNanos;
	private long fadeDurationNanos;
	private BufferedImage fromLayer;
	private BufferedImage toLayer;

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public Screen getCurrent() {
		return current;
	}

	public boolean isTransitioning() {
		return fadingFrom != null;
	}

	public void setRepaintRequest(Runnable repaintRequest) {
		this.repaintRequest = (repaintRequest == null) ? () -> {} : repaintRequest;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Navigation																										*/

	//	Chuyển ngay: màn cũ onExit, màn mới onEnter, rồi vẽ lại
	public void show(Screen screen) {
		Objects.requireNonNull(screen, "screen");
		if (screen == current) {
			return;
		}

		fadingFrom = null;									//	Đang fade dở thì bỏ
		if (current != null) {
			current.onExit();
		}

		current = screen;
		current.onEnter();
		repaintRequest.run();
	}

	//	Chuyển mờ dần: onExit / onEnter gọi ngay lúc bắt đầu, click và phím bị chặn tới khi chuyển xong
	public void fadeTo(Screen screen) {
		fadeTo(screen, DEFAULT_FADE_MILLIS);
	}

	public void fadeTo(Screen screen, long millis) {
		Objects.requireNonNull(screen, "screen");
		if (screen == current || isTransitioning()) {
			return;
		}
		if (current == null || millis <= 0) {
			show(screen);
			return;
		}

		fadingFrom = current;
		fadeStartNanos = System.nanoTime();
		fadeDurationNanos = millis * 1_000_000L;

		fadingFrom.onExit();
		current = screen;
		current.onEnter();
		repaintRequest.run();
	}

	//	Màn hình hiện tại cần vẽ lại (vd. dữ liệu đổi, animation)
	public void requestRepaint() {
		repaintRequest.run();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering (GamePanel gọi thay cho getCurrent().paint)															*/

	public void paint(Graphics2D g, int width, int height) {
		if (current == null) {
			return;
		}
		if (fadingFrom == null) {
			current.paint(g, width, height);
			return;
		}

		float progress = (System.nanoTime() - fadeStartNanos) / (float) fadeDurationNanos;
		if (progress >= 1f) {
			fadingFrom = null;								//	Xong: lần vẽ này đã là màn mới
			current.paint(g, width, height);
			return;
		}

		fromLayer = ensureLayer(fromLayer, width, height);
		toLayer = ensureLayer(toLayer, width, height);
		paintToLayer(fadingFrom, fromLayer, width, height);
		paintToLayer(current, toLayer, width, height);

		g.drawImage(fromLayer, 0, 0, null);
		Composite old = g.getComposite();
		g.setComposite(AlphaComposite.SrcOver.derive(progress));
		g.drawImage(toLayer, 0, 0, null);
		g.setComposite(old);

		repaintRequest.run();								//	Còn đang chuyển: xin vẽ khung tiếp
	}

	private static BufferedImage ensureLayer(BufferedImage layer, int width, int height) {
		if (layer != null && layer.getWidth() == width && layer.getHeight() == height) {
			return layer;
		}
		return new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_ARGB);
	}

	private static void paintToLayer(Screen screen, BufferedImage layer, int width, int height) {
		Graphics2D lg = layer.createGraphics();
		lg.setComposite(AlphaComposite.Clear);
		lg.fillRect(0, 0, width, height);
		lg.setComposite(AlphaComposite.SrcOver);
		screen.paint(lg, width, height);
		lg.dispose();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Input (GamePanel gọi thay cho getCurrent().onClick / onMouseMove / onKey; đang chuyển cảnh thì bỏ qua)						*/

	public void onClick(int x, int y) {
		if (current != null && !isTransitioning()) {
			current.onClick(x, y);
		}
	}

	public void onMouseMove(int x, int y) {
		if (current != null && !isTransitioning()) {
			current.onMouseMove(x, y);
		}
	}

	public void onKey(KeyEvent event) {
		if (current != null && !isTransitioning()) {
			current.onKey(event);
		}
	}
}