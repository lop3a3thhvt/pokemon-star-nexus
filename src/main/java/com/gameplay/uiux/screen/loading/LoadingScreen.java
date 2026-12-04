package com.gameplay.uiux.screen.loading;

import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.core.ScreenManager;
import com.gameplay.uiux.widget.AnimatedGif;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;
import java.util.Optional;

public class LoadingScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.  Constants                                                                            							*/

	private static final long MIN_SHOW_MILLIS = 5000;            //  Tải quá nhanh thì vẫn giữ một lúc, tránh nháy màn hình
	private static final int BAR_WIDTH = 1100;
	private static final int BAR_HEIGHT = 10;

	private static final int RUNNER_WIDTH = 110;
	private static final Optional<AnimatedGif> RUNNER = AnimatedGif.load("ui/loading.gif");

	/*------------------------------------------------------------------------------------------------------------------
	.  Progress													                            							*/

	public static final class Progress {

		private volatile float value;
    	private volatile String message = "";
    	private final Runnable repaint;

		private Progress(Runnable repaint) {
			this.repaint = repaint;
		}

		//  value 0..1; message hiện dưới thanh (vd. "Đang tải sprite...")
    	public void report(float value, String message) {
			this.value = Math.max(0f, Math.min(1f, value));
			this.message = (message == null) ? "" : message;
			repaint.run();
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Fields                                                                               							*/

	private final ScreenManager screens;
	private final String title;
	private final Consumer<Progress> task;
	private final Runnable onDone;                              //  Chạy trên EDT sau khi tải xong

	private final Progress progress;
	private volatile boolean cancelled;
	private float shownValue;                                   //  Thanh đuổi theo giá trị thật cho mượt

	/*------------------------------------------------------------------------------------------------------------------
	.  Constructor                                                                          							*/

	public LoadingScreen(ScreenManager screens, String title, Consumer<Progress> task, Runnable onDone) {
		this.screens = screens;
		this.title = title;
		this.task = task;
		this.onDone = onDone;
		this.progress = new Progress(screens::requestRepaint);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Lifecycle                                                                            							*/

	@Override
	public void onEnter() {
		cancelled = false;
		shownValue = 0f;

		Thread worker = new Thread(() -> {
			long start = System.currentTimeMillis();
			try {
				task.accept(progress);
			} catch (RuntimeException e) {
				e.printStackTrace();                            //  Lỗi tải: vẫn chuyển tiếp, màn sau tự xử lý thiếu dữ liệu
			}

			long wait = MIN_SHOW_MILLIS - (System.currentTimeMillis() - start);
			if (wait > 0) {
				try {
					Thread.sleep(wait);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
			}
			if (!cancelled) {
				SwingUtilities.invokeLater(() -> {
					if (!cancelled) {
						onDone.run();
					}
				});
			}
		}, "loading-worker");
		worker.setDaemon(true);
		worker.start();
	}

	@Override
	public void onExit() {
		cancelled = true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Rendering                                                                           								*/

	@Override
	public void paint(Graphics2D g, int width, int height) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		g.setPaint(new GradientPaint(0, 0, new Color(199, 206, 255), 0, height, new Color(234, 229, 255)));
		g.fillRect(0, 0, width, height);

		//  Thanh tiến độ đuổi theo giá trị thật
		shownValue += (progress.value - shownValue) * 0.12f;

		int barX = (width - BAR_WIDTH) / 2;
		int barY = height - BAR_HEIGHT - 20;

		g.setFont(g.getFont().deriveFont(Font.BOLD, 34f));
		drawCentered(g, title, width / 2, height / 2 - 20, Color.WHITE);

		g.setColor(new Color(255, 255, 255, 40));
		g.fillRoundRect(barX, barY, BAR_WIDTH, BAR_HEIGHT, BAR_HEIGHT, BAR_HEIGHT);
		g.setColor(new Color(0xFFA500));
		g.fillRoundRect(barX, barY, Math.round(BAR_WIDTH * shownValue), BAR_HEIGHT, BAR_HEIGHT, BAR_HEIGHT);

		g.setFont(g.getFont().deriveFont(Font.PLAIN, 30f));
		drawCentered(g, progress.message, width / 2, barY + 44, new Color(255, 255, 255, 190));

		if (RUNNER.isPresent()) {
			//  Pikachu chạy theo thanh tiến độ: chân đứng trên thanh, giữa thân nằm tại đầu thanh
			AnimatedGif runner = RUNNER.get();
			int runnerHeight = runner.heightForWidth(RUNNER_WIDTH);
			int runnerX = barX + Math.round(BAR_WIDTH * shownValue) - RUNNER_WIDTH;
			runnerX = Math.max(barX - RUNNER_WIDTH / 2, Math.min(barX + BAR_WIDTH - RUNNER_WIDTH / 2, runnerX));
			runner.draw(g, runnerX, barY + BAR_HEIGHT / 2 - runnerHeight + 6, RUNNER_WIDTH, runnerHeight);
		} else {
			int phase = (int) ((System.nanoTime() / 300_000_000L) % 4);
			drawCentered(g, ".".repeat(phase), width / 2, barY - 20, Color.WHITE);
		}
	}

	private static void drawCentered(Graphics2D g, String text, int centerX, int baseline, Color color) {
		g.setColor(color);
		g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, baseline);
	}
}
