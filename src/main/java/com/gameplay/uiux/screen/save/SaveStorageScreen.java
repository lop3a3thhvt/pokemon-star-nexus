package com.gameplay.uiux.screen.save;

import com.gameplay.data.play.save.data.SaveData;
import com.gameplay.uiux.audio.MusicPlayer;
import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.widget.AnimatedGif;
import com.gameplay.uiux.widget.button.Button;
import com.gameplay.uiux.widget.button.IconButton;
import com.gameplay.uiux.widget.title.MeteorShower;
import com.i18n.I18n;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Consumer;

public class SaveStorageScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.  Constants																										*/

	private static final String BACKGROUND_PATH = "ui/save/save-screen.png";
	private static final String BIRD_PATH = "ui/save/flying.gif";
	private static final String FIRST_FRAME_PATHS = "ui/save/choice.png";
	private static final String OTHER_FRAME_PATHS = "ui/save/choice-2.png";
	private static final int SLOT_FRAME_SLICE = 14;

	private static final int PAGE_SIZE = 5;
	private static final int ROW_WIDTH = 500;
	private static final int FIRST_ROW_WIDTH = 500;
	private static final int FIRST_ROW_HEIGHT = 140;
	private static final int DELETE_WIDTH = 100;
	private static final int ROW_GAP_X = 10;
	private static final int BUTTON_HEIGHT = 60;
	private static final int BUTTON_GAP = 10;

	// Khung tiêu đề riêng (không có khung chung quanh danh sách)
	private static final int TITLE_WIDTH = 640;
	private static final int TITLE_HEIGHT = 84;
	private static final int TITLE_TOP = 28;
	private static final int ROWS_TOP = 142;
	private static final int PANEL_ARC = 30;

	private static final int MAX_BIRDS = 3;
	private static final double MIN_SPAWN_DELAY = 9.0;
	private static final double MAX_SPAWN_DELAY = 22.0;
	private static final double FIRST_SPAWN_DELAY = 3.0;

	private static final DateTimeFormatter TIME_FORMAT =
			DateTimeFormatter.ofPattern("HH:mm dd-MM-yyyy").withZone(ZoneId.systemDefault());

	private static final Color SKY_TOP = new Color(64, 140, 240);
	private static final Color SKY_BOTTOM = new Color(196, 232, 255);
	private static final Color INK = new Color(18, 52, 120);

	private static final Font TITLE_FONT = loadFont("fonts/Lobster.ttf", "Lobster");
	private static final Font SLOT_FONT = loadFont("fonts/Tektur-Bold.ttf", "Tektur");
	private static final Font NEW_JOURNEY_FONT = loadFont("fonts/ChakraPetch-Bold.ttf", "Chakra Petch");

	private static Font loadFont(String file, String... families) {
		try {
			URL url = SaveStorageScreen.class.getResource("/assets/" + file);
			if (url == null) {
				Path path = Path.of("resources", "assets", file);
				if (Files.exists(path)) {
					url = path.toUri().toURL();
				}
			}
			if (url != null) {
				try (InputStream in = url.openStream()) {
					return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(12f);
				}
			}
		} catch (IOException | FontFormatException ignored) {
			// rơi xuống font cài sẵn
		}

		String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
		for (String want : families) {
			for (String have : installed) {
				if (have.equalsIgnoreCase(want)) {
					return new Font(have, Font.BOLD, 12);
				}
			}
		}
		return new Font(Font.SANS_SERIF, Font.BOLD, 12);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Fields																											*/

	private final List<SaveData> data;
	private final Consumer<SaveData> onPick;
	private final Runnable onNew;
	private final Consumer<SaveData> onDelete;

	private int page;
	private SaveData pendingDelete;        // Đang hỏi xác nhận xoá save này (null = không hỏi)

	// Nút của lần dựng hiện tại; vị trí đặt lại mỗi lần vẽ
	private final List<Button> selectButtons = new ArrayList<>();
	private final List<IconButton> deleteButtons = new ArrayList<>();
	private Button pageButton;
	private Button newButton;
	private Button confirmButton;
	private Button cancelButton;

	// Nền + chim
	private final BufferedImage skyImage = loadImage(BACKGROUND_PATH); // null nếu thiếu file → dùng gradient
	private final Optional<AnimatedGif> birdGif = AnimatedGif.load(BIRD_PATH);
	private final BufferedImage firstSlotFrame = loadFirst(FIRST_FRAME_PATHS);   // Khung cho save đầu tiên (choice 1)
	private final BufferedImage otherSlotFrame = loadFirst(OTHER_FRAME_PATHS);   // Khung cho các save còn lại (choice 2); thiếu thì dùng khung đầu
	private BufferedImage backgroundCache;
	//	private final List<Bird> birds = new ArrayList<>();
	private final Random random = new Random();
	private long lastNano;
	private double elapsed;
	private double frameDt;
	private double spawnTimer = FIRST_SPAWN_DELAY;

	private final MeteorShower meteorShower = new MeteorShower();

	/*------------------------------------------------------------------------------------------------------------------
	.  Constructor																										*/

	public SaveStorageScreen(List<SaveData> data, Consumer<SaveData> onPick, Runnable onNew, Consumer<SaveData> onDelete) {
		this.data = new ArrayList<>(data);
		this.onPick = onPick;
		this.onNew = onNew;
		this.onDelete = onDelete;
		rebuild();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Buttons																											*/

	private int pageCount() {
		return Math.max(1, (data.size() + PAGE_SIZE - 1) / PAGE_SIZE);
	}

	private void rebuild() {
		page = Math.min(page, pageCount() - 1);
		selectButtons.clear();
		deleteButtons.clear();

		int from = page * PAGE_SIZE;
		int to = Math.min(data.size(), from + PAGE_SIZE);
		for (SaveData saveData : data.subList(from, to)) {
			Button select = new Button(saveData.profileName() + "   |   " + TIME_FORMAT.format(saveData.lastSaved()),
					() -> onPick.accept(saveData));
			boolean first = (page == 0 && selectButtons.isEmpty());
			select.setFont(SLOT_FONT);
			select.setFontStyle(1);
			select.setLight(first);
			select.setCard(true);
			BufferedImage frame = first ? firstSlotFrame : (otherSlotFrame != null ? otherSlotFrame : firstSlotFrame);
			if (frame != null) {
				select.setFrame(frame, SLOT_FRAME_SLICE);                // Save đầu: choice 1, các save sau: choice 2
			}
			selectButtons.add(select);
			deleteButtons.add(new IconButton("ui/save/delete.png", () -> pendingDelete = saveData));
		}

		pageButton = (pageCount() > 1) ?
				new Button(I18n.get("save.journals") + " " + (page + 1) + "/" + pageCount(), () -> {
					page = (page + 1) % pageCount();
					rebuild();
				}) : null;

		newButton = new Button("+ " + I18n.get("save.start"), onNew)
				.setColors(new Color(131, 143, 203), new Color(130, 156, 244))
				.setFont(NEW_JOURNEY_FONT);

		confirmButton = new Button(I18n.get("save.delete.ask.true"), this::confirmDelete);
		cancelButton = new Button(I18n.get("save.delete.ask.false"), () -> pendingDelete = null);
	}

	private void confirmDelete() {
		SaveData saveData = pendingDelete;
		pendingDelete = null;
		if (saveData == null) {
			return;
		}

		onDelete.accept(saveData);
		data.remove(saveData);
		if (data.isEmpty()) {
			onNew.run();          // Hết save: sang tạo hồ sơ mới
			return;
		}
		rebuild();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Rendering																										*/

	@Override
	public void paint(Graphics2D g, int width, int height) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

		advanceClock();

		// 1. Bầu trời + chim ở phía xa
		if (backgroundCache == null || backgroundCache.getWidth() != width || backgroundCache.getHeight() != height) {
			backgroundCache = buildBackground(width, height);
		}
		g.drawImage(backgroundCache, 0, 0, null);
//		updateBirds(width, height);
//		drawBirds(g);
		meteorShower.paint(g, width, height);

		// 2. Tiêu đề: một khung kính riêng ở trên cùng
		int tw = Math.min(TITLE_WIDTH, width - 40);
		int tx = (width - tw) / 2;
		drawGlassPanel(g, tx, TITLE_TOP, tw, TITLE_HEIGHT);
		drawTitle(g, I18n.get("save.title"), width / 2, TITLE_TOP + TITLE_HEIGHT / 2 + 12);

		// 3. Mỗi dòng: nút chọn save + nút Xóa bên phải. Save đầu tiên to hơn, canh giữa từng dòng
		int y = ROWS_TOP;
		for (int i = 0; i < selectButtons.size(); i++) {
			boolean first = (page == 0 && i == 0);
			int rowW = first ? FIRST_ROW_WIDTH : ROW_WIDTH;
			int rowH = first ? FIRST_ROW_HEIGHT : BUTTON_HEIGHT;
			int left = (width - (rowW + ROW_GAP_X + DELETE_WIDTH)) / 2;

			selectButtons.get(i).setBounds(left, y, rowW, rowH).paint(g);
			deleteButtons.get(i).setBounds(left + rowW + ROW_GAP_X, y, DELETE_WIDTH, rowH).paint(g);
			y += rowH + BUTTON_GAP;
		}

		int rowTotal = ROW_WIDTH + ROW_GAP_X + DELETE_WIDTH;
		int left = (width - rowTotal) / 2;
		if (pageButton != null) {
			pageButton.setBounds(left, y, rowTotal, 50).paint(g);
			y += 50 + BUTTON_GAP;
		}
		newButton.setBounds(left, y, rowTotal, 50).paint(g);

		if (pendingDelete != null) {
			paintConfirm(g, width, height);
		}
	}

	private void paintConfirm(Graphics2D g, int width, int height) {
		g.setColor(new Color(8, 28, 80, 140));
		g.fillRect(0, 0, width, height);

		int boxW = 560, boxH = 200;
		int boxX = (width - boxW) / 2, boxY = (height - boxH) / 2;
		RoundRectangle2D box = new RoundRectangle2D.Double(boxX, boxY, boxW, boxH, PANEL_ARC, PANEL_ARC);
		g.setPaint(new GradientPaint(0, boxY, new Color(60, 110, 200, 235), 0, boxY + boxH, new Color(24, 54, 130, 240)));
		g.fill(box);
		g.setStroke(new BasicStroke(2f));
		g.setColor(new Color(255, 255, 255, 190));
		g.draw(box);

		drawCentered(g, I18n.get("save.delete.data") + " \"" + pendingDelete.profileName() + "\"?", width / 2, boxY + 55, 24f, Color.WHITE);
		drawCentered(g, I18n.get("save.delete.warning"), width / 2, boxY + 90, 16f, new Color(255, 170, 170));

		confirmButton.setBounds(boxX + 60, boxY + 120, 190, 48).paint(g);
		cancelButton.setBounds(boxX + boxW - 250, boxY + 120, 190, 48).paint(g);
	}

	private static void drawGlassPanel(Graphics2D g, int x, int y, int w, int h) {
		RoundRectangle2D panel = new RoundRectangle2D.Double(x, y, w, h, PANEL_ARC, PANEL_ARC);

		// Bóng đổ mềm
		for (int i = 1; i <= 6; i++) {
			g.setColor(new Color(20, 60, 140, 12));
			g.fill(new RoundRectangle2D.Double(x - i * 2, y - i * 2 + 6, w + i * 4, h + i * 4,
					PANEL_ARC + i * 4, PANEL_ARC + i * 4));
		}

		// Thân kính: trong suốt, sáng ở trên, ngả xanh trời ở dưới
		g.setPaint(new GradientPaint(0, y, new Color(255, 255, 255, 105), 0, y + h, new Color(110, 175, 255, 65)));
		g.fill(panel);

		// Viền kính + vệt sáng bên trong
		g.setStroke(new BasicStroke(2f));
		g.setColor(new Color(255, 255, 255, 190));
		g.draw(panel);
		g.setStroke(new BasicStroke(1f));
		g.setColor(new Color(255, 255, 255, 70));
		g.draw(new RoundRectangle2D.Double(x + 5, y + 5, w - 10, h - 10, PANEL_ARC - 6, PANEL_ARC - 6));
	}

	private static void drawTitle(Graphics2D g, String text, int centerX, int baseline) {
		g.setFont(TITLE_FONT.deriveFont(34f));
		int x = centerX - g.getFontMetrics().stringWidth(text) / 2;
		g.setColor(new Color(INK.getRed(), INK.getGreen(), INK.getBlue(), 90));
		g.drawString(text, x + 2, baseline + 3);    // bóng chữ xanh đậm
		g.setColor(Color.WHITE);
		g.drawString(text, x, baseline);
	}

	private static void drawCentered(Graphics2D g, String text, int centerX, int baseline, float size, Color color) {
		g.setFont(SLOT_FONT.deriveFont(size));
		g.setColor(color);
		g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, baseline);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Background																										*/

	private void advanceClock() {
		long now = System.nanoTime();
		frameDt = (lastNano == 0) ? 0 : Math.min(0.1, (now - lastNano) / 1_000_000_000.0);
		lastNano = now;
		elapsed += frameDt;
		spawnTimer -= frameDt;
	}

	private BufferedImage buildBackground(int width, int height) {
		BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = out.createGraphics();
		if (skyImage == null) {
			g.setPaint(new GradientPaint(0, 0, SKY_TOP, 0, height, SKY_BOTTOM));
			g.fillRect(0, 0, width, height);
		} else {
			// Phủ kín màn hình (cover), giữ tỉ lệ ảnh
			double scale = Math.max(width / (double) skyImage.getWidth(), height / (double) skyImage.getHeight());
			int dw = (int) Math.ceil(skyImage.getWidth() * scale);
			int dh = (int) Math.ceil(skyImage.getHeight() * scale);
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.drawImage(skyImage, (width - dw) / 2, (height - dh) / 2, dw, dh, null);
		}
		g.dispose();
		return out;
	}

	// Thử lần lượt các đường dẫn, lấy ảnh đầu tiên tìm thấy; không có thì báo ra console để biết sai ở đâu
	private static BufferedImage loadFirst(String... paths) {
		for (String path : paths) {
			BufferedImage image = loadImage(path);
			if (image != null) {
				return image;
			}
		}
		System.err.println("[SaveStorageScreen] Không tìm thấy ảnh khung, đã thử: " + String.join(", ", paths)
				+ "  (đặt trong resources/assets/...)");
		return null;
	}

	private static BufferedImage loadImage(String path) {
		try {
			URL url = SaveStorageScreen.class.getResource("/assets/" + path);
			if (url == null) {
				Path file = Path.of("resources", "assets", path);
				if (!Files.exists(file)) {
					return null;
				}
				url = file.toUri().toURL();
			}
			return ImageIO.read(url);
		} catch (IOException e) {
			return null;
		}
	}

//	/*------------------------------------------------------------------------------------------------------------------
//	.  Birds																											*/
//
//	private static final class Bird {
//		double x, baseY, vx, phase;
//		int w, h;
//		float alpha;
//	}
//
//	private void updateBirds(int width, int height) {
//		if (birdGif.isEmpty()) {
//			return;
//		}
//
//		// Đến hẹn thì thả 1–2 con, hướng ngẫu nhiên; hẹn lần sau thưa
//		if (spawnTimer <= 0) {
//			int dir = random.nextBoolean() ? 1 : -1;
//			int count = 1 + random.nextInt(2);
//			for (int i = 0; i < count && birds.size() < MAX_BIRDS; i++) {
//				birds.add(newBird(birdGif.get(), width, height, dir));
//			}
//			spawnTimer = MIN_SPAWN_DELAY + random.nextDouble() * (MAX_SPAWN_DELAY - MIN_SPAWN_DELAY);
//		}
//
//		for (Bird b : birds) {
//			b.x += b.vx * frameDt;
//		}
//		birds.removeIf(b -> (b.vx > 0 && b.x > width) || (b.vx < 0 && b.x + b.w < 0));
//	}
//
//	private Bird newBird(AnimatedGif gif, int width, int height, int dir) {
//		double depth = random.nextDouble();      // 0 = rất xa, 1 = gần hơn
//		Bird b = new Bird();
//		b.w = (int) (36 + depth * 54);       // GIF đã cắt sát chim nên nhỏ hơn bản cũ
//		b.h = gif.heightForWidth(b.w);
//		b.vx = dir * (35 + depth * 85);
//		b.alpha = (float) (0.55 + depth * 0.4);
//		b.phase = random.nextDouble() * Math.PI * 2;
//		b.baseY = 20 + random.nextDouble() * Math.max(1, height * 0.55 - 20);
//		double stagger = random.nextDouble() * 220;    // so le trong đàn
//		b.x = (dir > 0) ? -b.w - stagger : width + stagger;
//		return b;
//	}
//
//	private void drawBirds(Graphics2D g) {
//		if (birdGif.isEmpty()) {
//			return;
//		}
//		AnimatedGif gif = birdGif.get();
//		for (Bird b : birds) {
//			double y = b.baseY + Math.sin(elapsed * 1.4 + b.phase) * 6; // nhấp nhô nhẹ
//			Graphics2D bg = (Graphics2D) g.create();
//			bg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, b.alpha));
//			bg.translate(b.x + b.w / 2.0, y + b.h / 2.0);
//			if (b.vx < 0) {
//				bg.scale(-1, 1);        // GIF quay mặt sang phải → lật khi bay trái
//			}
//			gif.draw(bg, -b.w / 2, -b.h / 2, b.w, b.h);
//			bg.dispose();
//		}
//	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Input																											*/

	@Override
	public void onClick(int x, int y) {
		if (pendingDelete != null) {       // Đang hỏi xác nhận: chỉ nhận hai nút của hộp thoại
			if (!confirmButton.click(x, y)) {
				cancelButton.click(x, y);
			}
			return;
		}

		// Nút chọn / xoá có thể làm đổi danh sách nút: duyệt bản sao, dừng sau lần bấm trúng đầu tiên
		for (Button button : new ArrayList<>(selectButtons)) {
			if (button.click(x, y)) {
				return;
			}
		}
		for (IconButton button : new ArrayList<>(deleteButtons)) {
			if (button.click(x, y)) {
				return;
			}
		}
		if ((pageButton != null && pageButton.click(x, y)) || newButton.click(x, y)) {
			return;
		}
	}
}