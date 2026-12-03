package com.gameplay.uiux.screen.title;

import com.gameplay.uiux.audio.MusicPlayer;
import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.core.ScreenManager;
import com.gameplay.uiux.widget.ImageAssets;
import com.gameplay.uiux.widget.OutlinedText;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Optional;

public final class TitleScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final int BLINK_MS = 600;

	private static final int LOGO_MAX_WIDTH = 480;
	private static final int LOGO_MAX_HEIGHT = 260;

	private static final int FRAME_MS = 33;
	private static final double PULSE_PERIOD_MS = 1600;
	private static final float PROMPT_MIN_ALPHA = 0.3f;

	private static final String MUSIC = "audio/title-screen.mp3";

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final ScreenManager screens;
	private final String title;
	private final Runnable onStart;
	private final Timer pulseTimer;
	private boolean started;
	private final Optional<BufferedImage> logo = ImageAssets.load("ui/logo.png");

	private final MusicPlayer music;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public TitleScreen(ScreenManager screens, MusicPlayer music, String title, Runnable onStart) {
		this.screens = screens;
		this.music = music;
		this.title = title;
		this.onStart = onStart;
		this.pulseTimer = new Timer(FRAME_MS, event -> screens.requestRepaint());
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Lifecycle																										*/

	@Override
	public void onEnter() {
		started = false;
		pulseTimer.start();
		music.play(MUSIC);
	}

	@Override
	public void onExit() {
		pulseTimer.stop();
		music.stop();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	@Override
	public void paint(Graphics2D g, int width, int height) {
		int titleBaseline;
		if (logo.isPresent()) {
			int logoBottom = drawLogo(g, logo.get(), width, height / 2 - 40);
			titleBaseline = logoBottom + 70;					//	Tên game nằm dưới logo
		} else {
			titleBaseline = height / 2;							//	Không có logo: tên game ở giữa
		}

		OutlinedText.drawCentered(g, title, OutlinedText.Style.title(64), width / 2, titleBaseline);

		OutlinedText.drawCentered(g, "Tap to Start", OutlinedText.Style.prompt(22), width / 2, titleBaseline + 70, promptAlpha());
	}

	private static void drawCentered(Graphics2D g, String text, int width, int baselineY) {
		FontMetrics metrics = g.getFontMetrics();
		g.drawString(text, (width - metrics.stringWidth(text)) / 2, baselineY);
	}

	private static int drawLogo(Graphics2D g, BufferedImage image, int width, int centerY) {
		double scale = Math.min(1.0, Math.min((double) LOGO_MAX_WIDTH / image.getWidth(), (double) LOGO_MAX_HEIGHT / image.getHeight()));
		int w = (int) Math.round(image.getWidth() * scale);
		int h = (int) Math.round(image.getHeight() * scale);

		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(image, (width - w) / 2, centerY - h / 2, w, h, null);
		return centerY + h / 2;
	}

	private static float promptAlpha() {
		double phase = (System.currentTimeMillis() % (long) PULSE_PERIOD_MS) / PULSE_PERIOD_MS;	//	0..1
		double wave = 0.5 + 0.5 * Math.cos(phase * 2 * Math.PI);								//	1 → 0 → 1
		return (float) (PROMPT_MIN_ALPHA + (1 - PROMPT_MIN_ALPHA) * wave);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Input																											*/

	@Override
	public void onClick(int x, int y) {
		start();
	}

	@Override
	public void onKey(KeyEvent event) {
		if (event.getKeyCode() == KeyEvent.VK_ENTER || event.getKeyCode() == KeyEvent.VK_SPACE) {
			start();
		}
	}

	private void start() {
		if (started) {
			return;
		}
		started = true;
		onStart.run();
	}
}
