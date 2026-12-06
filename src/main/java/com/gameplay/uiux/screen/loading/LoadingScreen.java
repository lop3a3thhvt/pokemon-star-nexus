package com.gameplay.uiux.screen.loading;

import com.gameplay.uiux.audio.MusicPlayer;
import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.core.ScreenManager;
import com.gameplay.uiux.widget.AnimatedGif;
import com.gameplay.uiux.widget.OutlinedText;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.Optional;

public class LoadingScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.  Constants                                                                            							*/

	private static final long MIN_SHOW_MILLIS = 5000;            //  Tải quá nhanh thì vẫn giữ một lúc, tránh nháy màn hình
	private static final int BAR_WIDTH = 1100;
	private static final int BAR_HEIGHT = 16;                    //  Mỏng gọn nhưng vẫn đủ để thấy khối nổi

	//  Màu thanh tiến độ
	private static final Color BAR_TRACK_DARK = new Color(70, 52, 96, 150);      //  Rãnh: mép trên tối (đổ bóng vào trong)
	private static final Color BAR_TRACK_LIGHT = new Color(255, 255, 255, 90);   //  Rãnh: đáy sáng
	private static final Color BAR_RIM = new Color(255, 255, 255, 170);          //  Viền sáng bao ngoài rãnh
	private static final Color[] BAR_FILL_COLORS = {                             //  Xanh nước: sáng ở trên, đậm dần xuống dưới
			new Color(0xC4F6FF), new Color(0x57DCF7), new Color(0x1AAEE3), new Color(0x0B80C2)
	};
	private static final float[] BAR_FILL_STOPS = {0f, 0.35f, 0.7f, 1f};
	private static final int BAR_STAR_COUNT = 36;                                //  Số ngôi sao lấp lánh trên thanh
	private static final int REPAINT_INTERVAL_MILLIS = 33;                       //  Repaint đều để sọc chạy mượt

	private static final int RUNNER_WIDTH = 110;
	//  Ngôi sao lấp lánh: vị trí cố định theo chiều dài thanh, mỗi sao sáng lên rồi tắt theo chu kỳ riêng
	private static final float[][] BAR_STARS = createStars();      //  {x (0..1), y (0..1), pha, chu kỳ (ms), cỡ}

	private static float[][] createStars() {
		java.util.Random rnd = new java.util.Random(7);
		float[][] stars = new float[BAR_STAR_COUNT][];
		for (int i = 0; i < BAR_STAR_COUNT; i++) {
			stars[i] = new float[]{
					rnd.nextFloat(),
					0.25f + rnd.nextFloat() * 0.5f,
					rnd.nextFloat() * (float) (Math.PI * 2),
					1200f + rnd.nextFloat() * 1600f,
					0.7f + rnd.nextFloat() * 0.5f
			};
		}
		return stars;
	}

	private static final Optional<AnimatedGif> RUNNER = AnimatedGif.load("ui/loading/loading.gif");

	private static final String MEMORY_PATH = "assets/ui/loading/memory-capture.png";       //  Nền thứ 2 (quyển sách), nền trong suốt
	private static final String LOGO_PATH = "assets/ui/loading/logo.png";                //  Logo dưới tiêu đề (đổi đường dẫn tại đây)
	private static final String COVER_DIR = "assets/ui/collection/";        //  Kho ảnh: tên file chính là tiêu đề hiện trên trang sách
	private static final String COVER_INDEX = COVER_DIR + "index.txt";   //  Danh sách tên ảnh (mỗi dòng một tên), cần khi chạy từ file .jar
	private static final long COVER_SWITCH_MILLIS = 3000;                //  Cứ mỗi 3 giây đổi sang ảnh + tiêu đề mới
	private static final int COVER_BORDER_WIDTH = 2;                     //  Viền tối quanh ảnh, vẽ vào trong mép nên kích thước ảnh không đổi
	private static final Color COVER_BORDER_COLOR = new Color(38, 26, 26);
	private static final float LOGO_HEIGHT_RATIO = 0.12f;                //  Logo dưới tiêu đề: cao tối đa 12% chiều cao màn hình
	private static final float LOGO_MAX_WIDTH_RATIO = 0.28f;             //  ...và rộng tối đa 28% chiều rộng (bằng khung tiêu đề)
	private static final float COVER_HEIGHT_RATIO = 0.50f;               //  Chiều cao ảnh cố định = 50% chiều cao màn hình; chiều rộng tự theo tỉ lệ ảnh
	private static final double TILT_DEGREES = -3.45;
	private static final String[] IMAGE_EXTENSIONS = {".png", ".jpg", ".jpeg"};

	private static final Optional<BufferedImage> MEMORY = loadImage(MEMORY_PATH);
	private static final Optional<BufferedImage> LOGO = loadImage(LOGO_PATH);
	private static final Font TITLE_FONT = pickTitleFont();
	//  Kiểu chữ tiêu đề: ruột nâu đậm chuyển màu, viền be, bóng nhẹ (Style tạo tại đây, không đụng OutlinedText)
	private static final OutlinedText.Style TITLE_STYLE = new OutlinedText.Style(TITLE_FONT,
			new Color(0x6A4545), new Color(68, 46, 46),
			new Color(0xE6C9A8), 4f,
			new Color(0, 0, 0, 40), 2);
	private static final Color SHADOW_COLOR = new Color(170, 60, 75, 110);

	private static final String MUSIC = "title-screen";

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
	.  Cover                                                                                							*/

	//  Một ảnh trong kho: tên (cũng là tiêu đề), ảnh gốc và bản đã co sẵn để vẽ
	private static final class Cover {

		final String name;
		final BufferedImage image;
		BufferedImage ready;                                    //  Đã co về đúng kích thước + viền trong suốt 1px
		int readyHeight;

		Cover(String name, BufferedImage image) {
			this.name = name;
			this.image = image;
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Fields                                                                               							*/

	private final ScreenManager screens;
	private final String title;                                 //  Tiêu đề dự phòng khi kho ảnh trống
	private final Consumer<Progress> task;
	private final Runnable onDone;                              //  Chạy trên EDT sau khi tải xong

	private final Progress progress;
	private volatile boolean cancelled;
	private float shownValue;                                   //  Thanh đuổi theo giá trị thật cho mượt

	private List<Cover> covers = new ArrayList<>();             //  Kho ảnh, xáo ngẫu nhiên mỗi lần vào màn hình
	private long coverStart;                                    //  Mốc thời gian để tính ảnh hiện tại

	private BufferedImage bookReady;                            //  Nền sách đã co về đúng kích thước màn hình (chất lượng cao)
	private int bookReadyW, bookReadyH;

	private final MusicPlayer music;

	private BufferedImage logoReady;                            //  Logo đã co sẵn
	private int logoReadyW, logoReadyH;

	private javax.swing.Timer repaintTimer;                     //  Repaint đều đặn để sọc trên thanh luôn chạy

	/*------------------------------------------------------------------------------------------------------------------
	.  Constructor                                                                          							*/

	public LoadingScreen(ScreenManager screens, String title, MusicPlayer music, Consumer<Progress> task, Runnable onDone) {
		this.screens = screens;
		this.title = title;
		this.music = music;
		this.task = task;
		this.onDone = onDone;
		this.progress = new Progress(screens::requestRepaint);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Lifecycle                                                                            							*/

	@Override
	public void onEnter() {
		music.play(MUSIC);
		covers = loadCovers();
		Collections.shuffle(covers);
		coverStart = System.currentTimeMillis();
		cancelled = false;
		shownValue = 0f;

		repaintTimer = new javax.swing.Timer(REPAINT_INTERVAL_MILLIS, e -> screens.requestRepaint());
		repaintTimer.start();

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
		if (!title.equals("Begin Loading")) {
			music.stop();
		}
		cancelled = true;
		if (repaintTimer != null) {
			repaintTimer.stop();
			repaintTimer = null;
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Rendering                                                                           								*/

	@Override
	public void paint(Graphics2D g, int width, int height) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		g.setPaint(new GradientPaint(0, 0, new Color(199, 206, 255), 0, height, new Color(234, 229, 255)));
		g.fillRect(0, 0, width, height);

		//  Nền thứ 2 (sách + ảnh + tiêu đề) nằm trên nền gradient, dưới thanh tiến độ
		if (MEMORY.isPresent()) {
			paintBook(g, width, height);
		}

		//  Thanh tiến độ đuổi theo giá trị thật
		shownValue += (progress.value - shownValue) * 0.12f;

		int barX = (width - BAR_WIDTH) / 2;
		int barY = height - BAR_HEIGHT - 30;

		g.setFont(g.getFont().deriveFont(Font.BOLD, 34f));
		if (MEMORY.isEmpty()) {
			drawCentered(g, title, width / 2, height / 2 - 20, Color.WHITE);
		}

		paintBar(g, barX, barY, BAR_WIDTH, BAR_HEIGHT, shownValue);

		g.setFont(g.getFont().deriveFont(Font.PLAIN, 30f));
		drawCentered(g, progress.message, width / 2, barY + 48, new Color(255, 255, 255, 190));

		if (RUNNER.isPresent()) {
			//  Pikachu chạy theo thanh tiến độ: chân đứng trên thanh, giữa thân nằm tại đầu thanh
			AnimatedGif runner = RUNNER.get();
			int runnerHeight = runner.heightForWidth(RUNNER_WIDTH);
			int runnerX = barX + Math.round(BAR_WIDTH * shownValue) - RUNNER_WIDTH;
			runnerX = Math.max(barX - RUNNER_WIDTH / 2, Math.min(barX + BAR_WIDTH - RUNNER_WIDTH / 2, runnerX));
			runner.draw(g, runnerX, barY + 2 - runnerHeight, RUNNER_WIDTH, runnerHeight);
		} else {
			int phase = (int) ((System.nanoTime() / 300_000_000L) % 4);
			drawCentered(g, ".".repeat(phase), width / 2, barY - 20, Color.WHITE);
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Progress bar                                                                           							*/

	private static void paintBar(Graphics2D g, int x, int y, int w, int h, float value) {
		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			int arc = h;

			//  Bóng đổ mềm dưới thanh để thanh như nổi khỏi nền
			for (int i = 4; i >= 1; i--) {
				g2.setColor(new Color(60, 40, 110, 14));
				g2.fillRoundRect(x - i, y + 3 + i, w + i * 2, h, arc + i * 2, arc + i * 2);
			}

			//  Rãnh: nền tối mờ + viền sáng bên ngoài
			g2.setColor(new Color(60, 44, 100, 70));
			g2.fillRoundRect(x, y, w, h, arc, arc);
			g2.setColor(BAR_RIM);
			g2.setStroke(new BasicStroke(2f));
			g2.drawRoundRect(x - 1, y - 1, w + 1, h + 1, arc + 2, arc + 2);

			//  Rãnh lõm: bóng tối ở mép trên, ánh sáng ở mép dưới
			Shape oldClip = g2.getClip();
			g2.clip(new RoundRectangle2D.Float(x, y, w, h, arc, arc));
			g2.setPaint(new GradientPaint(0, y, BAR_TRACK_DARK, 0, y + h * 0.45f, new Color(0, 0, 0, 0)));
			g2.fillRect(x, y, w, Math.round(h * 0.5f));
			g2.setPaint(new GradientPaint(0, y + h * 0.7f, new Color(0, 0, 0, 0), 0, y + h, BAR_TRACK_LIGHT));
			g2.fillRect(x, y + Math.round(h * 0.7f), w, h);
			g2.setClip(oldClip);

			//  Phần đã tải
			int fillW = Math.round(w * value);
			if (fillW >= 2) {
				int inset = 2;                                       //  Chừa mép để thấy rãnh bao quanh khối
				int fx = x + inset;
				int fy = y + inset;
				int fh = h - inset * 2;
				int fw = Math.max(fh, fillW - inset * 2);            //  Tối thiểu bằng chiều cao để đầu bo tròn không méo
				int farc = fh;

				Shape fillShape = new RoundRectangle2D.Float(fx, fy, fw, fh, farc, farc);

				//  Khối chính: gradient dọc nhiều tầng tạo cảm giác tròn khối
				g2.setPaint(new LinearGradientPaint(0, fy, 0, fy + fh, BAR_FILL_STOPS, BAR_FILL_COLORS));
				g2.fill(fillShape);

				Shape prev = g2.getClip();
				g2.clip(fillShape);

				//  Sao lấp lánh: hiện dần rồi tắt hẳn, mỗi sao một nhịp riêng
				long now = System.currentTimeMillis();
				for (float[] st : BAR_STARS) {
					double wave = Math.sin(now / st[3] * Math.PI * 2 + st[2]);
					if (wave <= 0) {
						continue;                                    //  Nửa chu kỳ còn lại: sao biến mất
					}
					float alpha = (float) (wave * wave);
					float r = fh * 0.32f * st[4] * (0.6f + 0.4f * alpha);
					float sx = fx + st[0] * (w - inset * 2);
					float sy = fy + st[1] * fh;
					Path2D star = new Path2D.Float();
					star.moveTo(sx, sy - r);
					star.lineTo(sx + r * 0.28f, sy - r * 0.28f);
					star.lineTo(sx + r, sy);
					star.lineTo(sx + r * 0.28f, sy + r * 0.28f);
					star.lineTo(sx, sy + r);
					star.lineTo(sx - r * 0.28f, sy + r * 0.28f);
					star.lineTo(sx - r, sy);
					star.lineTo(sx - r * 0.28f, sy - r * 0.28f);
					star.closePath();
					g2.setColor(new Color(1f, 1f, 1f, Math.min(1f, alpha)));
					g2.fill(star);
				}

				//  Vệt sáng bóng loáng nửa trên (kiểu gương)
				g2.setPaint(new GradientPaint(0, fy, new Color(255, 255, 255, 150), 0, fy + fh * 0.5f, new Color(255, 255, 255, 10)));
				g2.fillRect(fx, fy, fw, Math.round(fh * 0.5f));

				//  Bóng tối ở đáy khối
				g2.setPaint(new GradientPaint(0, fy + fh * 0.65f, new Color(0, 0, 0, 0), 0, fy + fh, new Color(0, 50, 120, 90)));
				g2.fillRect(fx, fy + Math.round(fh * 0.65f), fw, fh);

				g2.setClip(prev);

				//  Viền xanh đậm mảnh quanh khối để tách khỏi rãnh
				g2.setColor(new Color(0, 90, 150, 170));
				g2.setStroke(new BasicStroke(1.2f));
				g2.draw(fillShape);

				//  Chấm sáng nhỏ ở đầu thanh (phần "mũi" đang chạy)
				int capX = fx + fw - fh / 2;
				g2.setPaint(new RadialGradientPaint(capX, fy + fh / 2f, fh * 0.9f,
						new float[]{0f, 1f}, new Color[]{new Color(255, 255, 255, 140), new Color(255, 255, 255, 0)}));
				g2.fillOval(capX - fh, fy - fh / 2, fh * 2, fh * 2);
			}
		} finally {
			g2.dispose();
		}
	}

	private static void drawCentered(Graphics2D g, String text, int centerX, int baseline, Color color) {
		g.setColor(color);
		g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, baseline);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Book layer                                                                           							*/

	private void paintBook(Graphics2D g, int width, int height) {
		Graphics2D g2 = (Graphics2D) g.create();                //  Bản sao: không làm đổi trạng thái của phần vẽ cũ
		try {
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

			if (bookReady == null || bookReadyW != width || bookReadyH != height) {
				bookReady = scaleSmooth(MEMORY.get(), width, height);
				bookReadyW = width;
				bookReadyH = height;
			}
			g2.drawImage(bookReady, 0, 0, null);

			//  Java quay dương = thuận chiều kim đồng hồ nên đảo dấu để -4 độ nghiêng đúng như thiết kế
			double angle = Math.toRadians(-TILT_DEGREES);

			//  Ảnh + tiêu đề cùng đổi theo thời gian; kho trống thì dùng tiêu đề truyền vào
			Cover current = currentCover(height);
			String shownTitle = (current != null) ? current.name : title;

			//  Ảnh + bóng: bóng là khối cùng kích thước, kéo lùi xuống (lệch trái-dưới), nghiêng cùng ảnh
			if (current != null) {
				BufferedImage img = current.ready;
				int pw = img.getWidth() - 2;                    //  Bỏ viền trong suốt 1px mỗi bên
				int ph = img.getHeight() - 2;
				int cx = Math.round(width * 0.65f);
				int cy = Math.round(height * 0.32f);
				int off = Math.round(width * 0.01f);

				Graphics2D gp = (Graphics2D) g2.create();
				gp.rotate(angle, cx, cy);
				gp.setColor(SHADOW_COLOR);
				gp.fillRect(cx - pw / 2 - off, cy - ph / 2 + off, pw, ph);
				gp.drawImage(img, cx - pw / 2 - 1, cy - ph / 2 - 1, null);
				gp.dispose();
			}

			//  Tiêu đề trang bên trái, nghiêng cùng góc
			int tx = Math.round(width * 0.25f);
			int ty = Math.round(height * 0.26f);
			Graphics2D gt = (Graphics2D) g2.create();
			gt.rotate(angle, tx, ty);
			gt.setFont(TITLE_FONT);
			FontMetrics fm = gt.getFontMetrics();                //  Chỉ để đo và ngắt dòng; màu và viền do TITLE_STYLE vẽ
			List<String> lines = wrap(shownTitle, fm, Math.round(width * 0.28f));
			int lineH = Math.round(fm.getHeight() * 1.1f);
			int y = ty - (lines.size() - 1) * lineH / 2 + fm.getAscent() / 3;
			for (String line : lines) {
				OutlinedText.drawCentered(gt, line, TITLE_STYLE, tx, y);
				y += lineH;
			}

			//  Logo ngay dưới dòng tiêu đề cuối, căn giữa theo tiêu đề, nghiêng cùng góc
			BufferedImage logoImg = readyLogo(width, height);
			if (logoImg != null) {
				int lastBaseline = y - lineH;
				int logoTop = lastBaseline + fm.getDescent() + Math.round(height * 0.02f);
				gt.drawImage(logoImg, tx - logoImg.getWidth() / 2, logoTop, null);
			}
			gt.dispose();
		} finally {
			g2.dispose();
		}
	}

	//  Ảnh hiện tại theo thời gian: mỗi COVER_SWITCH_MILLIS đi tới ảnh kế tiếp, hết kho thì quay vòng
	private Cover currentCover(int height) {
		List<Cover> list = covers;
		if (list.isEmpty()) {
			return null;
		}

		long elapsed = Math.max(0, System.currentTimeMillis() - coverStart);
		Cover cover = list.get((int) ((elapsed / COVER_SWITCH_MILLIS) % list.size()));

		int ph = Math.max(1, Math.round(height * COVER_HEIGHT_RATIO));      //  Chiều cao cố định cho mọi ảnh
		if (cover.ready == null || cover.readyHeight != ph) {
			int pw = Math.max(1, Math.round((float) ph * cover.image.getWidth() / cover.image.getHeight()));
			BufferedImage scaled = scaleSmooth(cover.image, pw, ph);

			//  Viền trong suốt 1px: nội suy khi xoay sẽ hòa mép ảnh vào nền, hết răng cưa
			BufferedImage padded = new BufferedImage(pw + 2, ph + 2, BufferedImage.TYPE_INT_ARGB);
			Graphics2D pg = padded.createGraphics();
			pg.drawImage(scaled, 1, 1, null);
			pg.setColor(COVER_BORDER_COLOR);
			int b = COVER_BORDER_WIDTH;
			pg.fillRect(1, 1, pw, b);                           //  Trên
			pg.fillRect(1, 1 + ph - b, pw, b);                  //  Dưới
			pg.fillRect(1, 1, b, ph);                           //  Trái
			pg.fillRect(1 + pw - b, 1, b, ph);                  //  Phải
			pg.dispose();

			cover.ready = padded;
			cover.readyHeight = ph;
		}
		return cover;
	}

	//  Logo co sẵn theo màn hình: giữ tỉ lệ, không vượt LOGO_HEIGHT_RATIO / LOGO_MAX_WIDTH_RATIO
	private BufferedImage readyLogo(int width, int height) {
		if (LOGO.isEmpty()) {
			return null;
		}
		if (logoReady == null || logoReadyW != width || logoReadyH != height) {
			BufferedImage src = LOGO.get();
			float scale = Math.min(Math.round(height * LOGO_HEIGHT_RATIO) / (float) src.getHeight(),
					Math.round(width * LOGO_MAX_WIDTH_RATIO) / (float) src.getWidth());
			int lw = Math.max(1, Math.round(src.getWidth() * scale));
			int lh = Math.max(1, Math.round(src.getHeight() * scale));
			logoReady = scaleSmooth(src, lw, lh);
			logoReadyW = width;
			logoReadyH = height;
		}
		return logoReady;
	}

	private static List<String> wrap(String text, FontMetrics fm, int maxWidth) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String next = (line.length() == 0) ? word : line + " " + word;
			if (line.length() > 0 && fm.stringWidth(next) > maxWidth) {
				lines.add(line.toString());
				line = new StringBuilder(word);
			} else {
				line = new StringBuilder(next);
			}
		}
		if (line.length() > 0) {
			lines.add(line.toString());
		}
		return lines;
	}

	//  Co ảnh nhiều bước (giảm dần tối đa một nửa mỗi lần) bằng bicubic: giữ nét, không vỡ khi ảnh gốc quá lớn
	private static BufferedImage scaleSmooth(BufferedImage src, int targetW, int targetH) {
		BufferedImage current = src;
		int w = src.getWidth();
		int h = src.getHeight();

		while (w > targetW * 2 || h > targetH * 2) {
			w = Math.max(targetW, w / 2);
			h = Math.max(targetH, h / 2);
			current = drawScaled(current, w, h);
		}
		if (w != targetW || h != targetH || current.getType() != BufferedImage.TYPE_INT_ARGB) {
			current = drawScaled(current, targetW, targetH);
		}
		return current;
	}

	private static BufferedImage drawScaled(BufferedImage src, int w, int h) {
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.drawImage(src, 0, 0, w, h, null);
		g.dispose();
		return out;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Resources                                                                           								*/

	//  Nạp cả kho: mỗi file là một ảnh, tên file (bỏ đuôi) là tiêu đề của ảnh đó
	private static List<Cover> loadCovers() {
		List<Cover> list = new ArrayList<>();
		for (String name : listCoverNames()) {
			for (String ext : IMAGE_EXTENSIONS) {
				Optional<BufferedImage> img = loadImage(COVER_DIR + name + ext);
				if (img.isPresent()) {
					list.add(new Cover(name, img.get()));
					break;
				}
			}
		}
		return list;
	}

	//  Lấy danh sách tên ảnh: ưu tiên index.txt (chạy được cả trong .jar), không có thì quét thư mục khi chạy từ IDE
	private static List<String> listCoverNames() {
		Set<String> names = new LinkedHashSet<>();

		try (InputStream in = LoadingScreen.class.getClassLoader().getResourceAsStream(COVER_INDEX)) {
			if (in != null) {
				BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
				String line;
				while ((line = reader.readLine()) != null) {
					String name = stripExtension(line.replace("\uFEFF", "").trim());
					if (!name.isEmpty() && !name.startsWith("#")) {
						names.add(name);
					}
				}
			}
		} catch (IOException e) {
			//  Đọc lỗi thì chuyển sang quét thư mục
		}

		if (names.isEmpty()) {
			try {
				URL dir = LoadingScreen.class.getClassLoader().getResource(COVER_DIR);
				if (dir != null && "file".equals(dir.getProtocol())) {
					File[] files = new File(dir.toURI()).listFiles();
					if (files != null) {
						for (File f : files) {
							String lower = f.getName().toLowerCase();
							for (String ext : IMAGE_EXTENSIONS) {
								if (lower.endsWith(ext)) {
									names.add(stripExtension(f.getName()));
									break;
								}
							}
						}
					}
				}
			} catch (Exception e) {
				//  Không quét được thì kho trống, màn hình dùng tiêu đề dự phòng
			}
		}
		return new ArrayList<>(names);
	}

	private static String stripExtension(String name) {
		String lower = name.toLowerCase();
		for (String ext : IMAGE_EXTENSIONS) {
			if (lower.endsWith(ext)) {
				return name.substring(0, name.length() - ext.length());
			}
		}
		return name;
	}

	private static Optional<BufferedImage> loadImage(String path) {
		try (InputStream in = LoadingScreen.class.getClassLoader().getResourceAsStream(path)) {
			return (in == null) ? Optional.empty() : Optional.ofNullable(ImageIO.read(in));
		} catch (IOException e) {
			return Optional.empty();
		}
	}

	private static Font pickTitleFont() {
		Font f = new Font("Gabriola", Font.BOLD, 42);
		if (!"Gabriola".equalsIgnoreCase(f.getFamily())) {
			f = new Font(Font.SERIF, Font.BOLD | Font.ITALIC, 42);      //  Máy không có Gabriola thì dùng tạm serif nghiêng
		}
		return f;
	}
}