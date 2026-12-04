package com.gameplay.uiux.screen.title;

import com.gameplay.uiux.audio.MusicPlayer;
import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.core.ScreenManager;
import com.gameplay.uiux.widget.CoverImage;
import com.gameplay.uiux.widget.ImageAssets;
import com.gameplay.uiux.widget.title.MeteorShower;
import com.gameplay.uiux.widget.OutlinedText;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Optional;

public final class TitleScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final String MUSIC = "title-screen";
	private static final int FRAME_MS = 33;						//	~30 khung hình / giây

	//	Mốc thời gian tính từ lúc vào màn (ms)
	private static final long LOGO_START = 0;
	private static final long LOGO_DURATION = 800;
	private static final long TITLE_START = 600;
	private static final long TITLE_DURATION = 800;
	private static final long PROMPT_START = 3200;
	private static final long PROMPT_FADE_IN = 500;
	private static final long INTRO_END = PROMPT_START + PROMPT_FADE_IN;

	private static final double PULSE_PERIOD_MS = 1600;			//	Một nhịp mờ → rõ → mờ của dòng nhắc
	private static final float PROMPT_MIN_ALPHA = 0.2f;
	private static final int LOGO_RISE = 100;					//	Logo trượt lên bao nhiêu px khi hiện

	private static final int LOGO_MAX_WIDTH = 480;
	private static final int LOGO_MAX_HEIGHT = 260;
	private static final int LOGO_OFFSET_Y = 0;				//	Dời riêng logo lên (âm) / xuống (dương)
	private static final int BLOCK_OFFSET_Y = -100;			//	Dời cả cụm logo + tên game
	private static final int GAP_LOGO_TITLE = 70;			//	Mép dưới logo → chân chữ tên game
	private static final int PROMPT_BOTTOM = 90;			//	Chân chữ dòng nhắc cách mép dưới màn hình
	private static final int TITLE_SIZE = 64;
	private static final int PROMPT_SIZE = 32;

	private static final int SETTING_BUTTON_WIDTH = 75;
	private static final int SETTING_BUTTON_HEIGHT = 75;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final ScreenManager screens;
	private final MusicPlayer music;
	private final String title;
	private final Runnable onStart;
	private final Timer frameTimer;
	private final Optional<BufferedImage> logo = ImageAssets.load("ui/title/logo.png");

	private long enterMs;										//	Lúc vào màn (mốc của phần mở đầu)
	private boolean started;									//	Đã gọi onStart (chặn bấm hai lần)

	private final CoverImage background = new CoverImage("ui/title/title-bg.png", new Color(0x070b1f), new Color(0x2a1b4d));
	private final MeteorShower meteors = new MeteorShower();

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public TitleScreen(ScreenManager screens, MusicPlayer music, String title, Runnable onStart) {
		this.screens = screens;
		this.music = music;
		this.title = title;
		this.onStart = onStart;
		this.frameTimer = new Timer(FRAME_MS, event -> screens.requestRepaint());
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Lifecycle																										*/

	@Override
	public void onEnter() {
		music.play(MUSIC);
		enterMs = System.currentTimeMillis();
		started = false;
		frameTimer.start();
	}

	@Override
	public void onExit() {
		music.stop();
		frameTimer.stop();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	@Override
	public void paint(Graphics2D g, int width, int height) {
		background.paint(g, width, height);
		meteors.paint(g, width, height);

		long t = elapsed();

		//	Dòng nhắc: neo riêng theo mép dưới
		int promptBaseline = height - PROMPT_BOTTOM;

		//	Cụm logo + tên game: căn giữa trong phần phía trên dòng nhắc
		int logoHeight = logo.map(TitleScreen::logoHeight).orElse(0);
		int logoPart = logo.isPresent() ? logoHeight + GAP_LOGO_TITLE : 0;
		int areaHeight = promptBaseline - PROMPT_SIZE * 2;			//	Chừa một khoảng trên dòng nhắc
		int blockTop = (areaHeight - logoPart) / 2 + BLOCK_OFFSET_Y;
		int titleBaseline = blockTop + logoPart;

		if (logo.isPresent()) {
			float logoAlpha = fade(t, LOGO_START, LOGO_DURATION);
			int rise = Math.round(LOGO_RISE * (1 - logoAlpha));
			int logoCenterY = blockTop + logoHeight / 2 + LOGO_OFFSET_Y + rise;
			drawLogo(g, logo.get(), width, logoCenterY, logoAlpha);
		}

		float titleAlpha = fade(t, TITLE_START, TITLE_DURATION);
		if (titleAlpha > 0) {
			OutlinedText.drawCentered(g, title, OutlinedText.Style.title(TITLE_SIZE), width / 2, titleBaseline, titleAlpha);
		}

		float promptAlpha = fade(t, PROMPT_START, PROMPT_FADE_IN) * pulse();
		if (promptAlpha > 0) {
			OutlinedText.drawCentered(g, "Tap to Start", OutlinedText.Style.prompt(PROMPT_SIZE), width / 2, promptBaseline, promptAlpha);
		}
	}

	//	Chiều cao logo sau khi thu nhỏ vừa khung
	private static int logoHeight(BufferedImage image) {
		return (int) Math.round(image.getHeight() * logoScale(image));
	}

	private static double logoScale(BufferedImage image) {
		return Math.min(1.0, Math.min((double) LOGO_MAX_WIDTH / image.getWidth(), (double) LOGO_MAX_HEIGHT / image.getHeight()));
	}

	//	Thời gian đã trôi từ lúc vào màn
	private long elapsed() {
		return System.currentTimeMillis() - enterMs;
	}

	//	0 trước start, tăng mượt (ease-out) tới 1 sau start + duration
	private static float fade(long t, long start, long duration) {
		double p = Math.max(0, Math.min(1, (t - start) / (double) duration));
		return (float) (1 - Math.pow(1 - p, 3));
	}

	//	Mờ rõ liên tục giữa PROMPT_MIN_ALPHA và 1
	private static float pulse() {
		double phase = (System.currentTimeMillis() % (long) PULSE_PERIOD_MS) / PULSE_PERIOD_MS;
		double wave = 0.5 + 0.5 * Math.cos(phase * 2 * Math.PI);
		return (float) (PROMPT_MIN_ALPHA + (1 - PROMPT_MIN_ALPHA) * wave);
	}

	//	Logo thu nhỏ vừa khung (giữ tỉ lệ), tâm ở (width / 2, centerY), mờ theo alpha; trả về mép dưới của logo
	private static void drawLogo(Graphics2D g, BufferedImage image, int width, int centerY, float alpha) {
		if (alpha <= 0) {
			return;
		}

		double scale = logoScale(image);
		int w = (int) Math.round(image.getWidth() * scale);
		int h = (int) Math.round(image.getHeight() * scale);

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setComposite(AlphaComposite.SrcOver.derive(alpha));
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2.drawImage(image, (width - w) / 2, centerY - h / 2, w, h, null);
		} finally {
			g2.dispose();
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Input																											*/

	@Override
	public void onClick(int x, int y) {
		press();
	}

	@Override
	public void onKey(KeyEvent event) {
		if (event.getKeyCode() == KeyEvent.VK_ENTER || event.getKeyCode() == KeyEvent.VK_SPACE) {
			press();
		}
	}

	//	Chưa hiện xong: hiện ngay toàn bộ; hiện xong: vào game (một lần)
	private void press() {
		if (elapsed() < INTRO_END) {
			enterMs = System.currentTimeMillis() - INTRO_END;		//	Nhảy tới cuối phần mở đầu
			return;
		}

		if (!started) {
			started = true;
			onStart.run();
		}
	}
}
