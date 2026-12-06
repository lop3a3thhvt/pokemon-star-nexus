package com.gameplay.uiux.screen.starpartner;

import com.gameplay.data.play.collection.ownedstarpartner.OwnedStarPartner;
import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.widget.collection.unit.UnitIconCache;
import com.gameplay.uiux.widget.button.Button;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

public class StarPartnerCollectionScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final int CELL = 100;
	private static final int GAP = 16;
	private static final int LABEL_H = 22;
	private static final int ROW_H = CELL + LABEL_H + GAP;

	private static final int MARGIN = 60;                            //	Lề trái/phải của mọi thứ
	private static final int HEADER_TOP = 24;
	private static final int RIBBON_H = 48;
	private static final int PANEL_TOP = 100;
	private static final int PANEL_PAD = 24;
	private static final int PANEL_ARC = 20;
	private static final int SCROLLBAR_W = 10;
	private static final int SCROLLBAR_INSET = 0;                        //	Khoảng cách từ thanh cuộn tới mép khung kính
	private static final int SCROLLBAR_GAP = 0;                        //	Khoảng cách giữa lưới và thanh cuộn
	private static final int BOTTOM_BAR_H = 84;                        //	Vùng nút phía dưới, tính từ đáy cửa sổ
	private static final int CONTROL_H = 48;

	private static final int CHIP_H = 34;
	private static final int CHIP_GAP = 10;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fonts																											*/

	private static final Font TITLE_FONT = loadFont("fonts/PhantomGuardians-Bold.ttf", "Phantom Guardians");
	private static final Font BODY_FONT = loadFont("fonts/Tektur.ttf", "Tektur");
	private static final Font BUTTON_FONT = loadFont("fonts/ChakraPetch.ttf", "Chakra Petch");

	private static Font loadFont(String file, String... families) {
		try {
			URL url = StarPartnerCollectionScreen.class.getResource("/assets/" + file);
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
	.	Sort / Filter types																								*/

	private enum SortMode {
		LEVEL_HIGH("Level: High", Comparator.comparingDouble((OwnedStarPartner<?> p) -> p.getLevel()).reversed()),
		LEVEL_LOW("Level: Low", Comparator.comparingDouble((OwnedStarPartner<?> p) -> p.getLevel())),
		STAR_ID("Star ID", StarPartnerCollectionScreen::compareIds);

		private final String label;
		private final Comparator<OwnedStarPartner<?>> order;

		SortMode(String label, Comparator<OwnedStarPartner<?>> order) {
			this.label = label;
			this.order = order;
		}

		SortMode next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	//	Một nhóm lọc theo enum. Trong một nhóm: chọn nhiều giá trị = HOẶC. Giữa các nhóm: VÀ. Nhóm không chọn gì = không lọc.
	//	- Thuộc tính một giá trị:  FilterGroup.single("Type", StarType.class, p -> p.getStarUnit().getType())
	//	- Thuộc tính là danh sách: FilterGroup.multi("Trainer Class", TrainerClass.class, p -> p.getStarUnit().getTrainerClasses())
	//	  (Star Partner khớp nếu danh sách của nó có ÍT NHẤT MỘT giá trị đang được chọn)
	public record FilterGroup<E extends Enum<E>>(String label, Class<E> type,
												 Function<OwnedStarPartner<?>, ? extends Collection<? extends E>> values) {

		public static <E extends Enum<E>> FilterGroup<E> single(String label, Class<E> type, Function<OwnedStarPartner<?>, E> getter) {
			return new FilterGroup<>(label, type, p -> {
				E value = getter.apply(p);
				return (value == null) ? List.<E>of() : List.of(value);
			});
		}

		public static <E extends Enum<E>> FilterGroup<E> multi(String label, Class<E> type,
															   Function<OwnedStarPartner<?>, ? extends Collection<? extends E>> getter) {
			return new FilterGroup<>(label, type, getter);
		}

		List<Enum<?>> options() {
			return new ArrayList<Enum<?>>(Arrays.asList(type.getEnumConstants()));
		}
	}

	private static int compareIds(OwnedStarPartner<?> a, OwnedStarPartner<?> b) {
		String x = String.valueOf(a.getStarUnit().getStarUnitId());
		String y = String.valueOf(b.getStarUnit().getStarUnitId());
		try {
			return Long.compare(Long.parseLong(x), Long.parseLong(y));
		} catch (NumberFormatException e) {
			return x.compareTo(y);
		}
	}

	//	FIRE → "Fire", TRAINER_ACE → "Trainer Ace". Enum nào đã tự định nghĩa toString thì dùng nguyên văn
	private static String labelOf(Enum<?> value) {
		String text = value.toString();
		if (!text.equals(value.name())) {
			return text;
		}
		StringBuilder out = new StringBuilder();
		for (String part : text.split("_")) {
			if (part.isEmpty()) {
				continue;
			}
			if (out.length() > 0) {
				out.append(' ');
			}
			out.append(part.charAt(0)).append(part.substring(1).toLowerCase());
		}
		return out.toString();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final List<OwnedStarPartner<?>> partners;
	private final List<FilterGroup<?>> groups;
	private final List<Set<Object>> selected = new ArrayList<>();    //	Song song với groups: các giá trị đang chọn
	private final Consumer<OwnedStarPartner<?>> onOpen;
	private final Button backButton;
	private final Button clearButton;
	private final Button doneButton;

	private List<OwnedStarPartner<?>> shown = List.of();            //	Danh sách sau khi lọc + sắp xếp
	private SortMode sort = SortMode.LEVEL_HIGH;

	private double scroll;                                            //	Độ cuộn của lưới (px)
	private double maxScroll;
	private int viewportH;                                            //	Cao vùng nhìn thấy của lưới (lần vẽ gần nhất)

	private boolean filterOpen;
	private double filterScroll;                                    //	Độ cuộn bên trong hộp thoại lọc
	private double filterMax;
	private int filterViewH;

	private List<Hit> hits = List.of();
	private List<Control> controls = List.of();
	private List<ChipHit> chipHits = List.of();
	private Rectangle trackRect = new Rectangle();
	private Rectangle thumbRect = new Rectangle();
	private Rectangle viewportRect = new Rectangle();
	private Rectangle filterViewport = new Rectangle();

	private record Hit(Rectangle bounds, OwnedStarPartner<?> partner) {
	}

	private record Control(Rectangle bounds, Runnable action) {
	}

	private record ChipHit(Rectangle bounds, int group, Object value) {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	//	Không có nhóm lọc: nút Filter không làm gì
	public StarPartnerCollectionScreen(List<? extends OwnedStarPartner<?>> partners, Consumer<OwnedStarPartner<?>> onOpen, Runnable onBack) {
		this(partners, onOpen, onBack, List.of());
	}

	public StarPartnerCollectionScreen(List<? extends OwnedStarPartner<?>> partners, Consumer<OwnedStarPartner<?>> onOpen,
									   Runnable onBack, List<FilterGroup<?>> groups) {
		this.partners = new ArrayList<>(partners);
		this.onOpen = onOpen;
		this.groups = List.copyOf(groups);
		for (int i = 0; i < this.groups.size(); i++) {
			selected.add(new HashSet<>());
		}
		this.backButton = new Button("Return", onBack).setFont(BUTTON_FONT);
		this.clearButton = new Button("Clear", () -> {
			selected.forEach(Set::clear);
			refresh();
		}).setFont(BUTTON_FONT);
		this.doneButton = new Button("Done", () -> filterOpen = false).setFont(BUTTON_FONT);
		refresh();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Data																											*/

	private boolean matches(OwnedStarPartner<?> partner) {
		for (int i = 0; i < groups.size(); i++) {
			Set<Object> chosen = selected.get(i);
			if (chosen.isEmpty()) {
				continue;
			}
			Collection<?> owned = groups.get(i).values().apply(partner);
			if (owned == null || owned.stream().noneMatch(chosen::contains)) {        //	Khớp nếu có ít nhất một giá trị được chọn
				return false;
			}
		}
		return true;
	}

	private int activeFilterCount() {
		return selected.stream().mapToInt(Set::size).sum();
	}

	private void refresh() {
		shown = partners.stream().filter(this::matches).sorted(sort.order).toList();
		scroll = 0;
	}

	private void scrollBy(double delta) {
		scroll = Math.max(0, Math.min(maxScroll, scroll + delta));
	}

	private void scrollFilterBy(double delta) {
		filterScroll = Math.max(0, Math.min(filterMax, filterScroll + delta));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	@Override
	public void paint(Graphics2D g, int width, int height) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setPaint(new GradientPaint(0, 0, new Color(8, 10, 28), 0, height, new Color(30, 22, 64)));
		g.fillRect(0, 0, width, height);

		//	1. Đầu trang: băng "Star Partner" + số lượng sở hữu
		drawRibbon(g, MARGIN + 250, HEADER_TOP, 150, RIBBON_H, new Color(150, 120, 230, 235), new Color(96, 72, 190, 235));
		drawLabel(g, TITLE_FONT, String.valueOf(partners.size()), MARGIN + 342, HEADER_TOP + RIBBON_H / 2 + 8, 24f);
		drawRibbon(g, MARGIN, HEADER_TOP, 280, RIBBON_H, new Color(96, 152, 240, 240), new Color(40, 84, 190, 240));
		drawLabel(g, TITLE_FONT, "Star Partner", MARGIN + 140, HEADER_TOP + RIBBON_H / 2 + 8, 24f);

		//	2. Khung lớn chứa lưới
		int panelX = MARGIN;
		int panelY = PANEL_TOP;
		int panelW = width - 2 * MARGIN;
		int panelH = Math.max(120, height - PANEL_TOP - BOTTOM_BAR_H);
		drawGlassPanel(g, panelX, panelY, panelW, panelH);

		int viewX = panelX + PANEL_PAD;
		int viewY = panelY + PANEL_PAD;
		int viewW = panelW - PANEL_PAD - SCROLLBAR_INSET - SCROLLBAR_W - SCROLLBAR_GAP;
		int viewH = panelH - 2 * PANEL_PAD;
		viewportH = viewH;
		viewportRect = new Rectangle(viewX, viewY, viewW, viewH);

		int columns = Math.max(1, (viewW + GAP) / (CELL + GAP));
		int rows = (shown.size() + columns - 1) / columns;
		int contentH = (rows == 0) ? 0 : rows * ROW_H - GAP + 8;
		maxScroll = Math.max(0, contentH);
		scroll = Math.max(0, Math.min(maxScroll, scroll));

		int gridW = columns * CELL + (columns - 1) * GAP;
		int left = viewX + (viewW - gridW) / 2;

		List<Hit> nextHits = new ArrayList<>();
		if (shown.isEmpty()) {
			String empty = partners.isEmpty() ? "Empty" : "Empty";
			drawCentered(g, BODY_FONT, empty, viewX + viewW / 2, viewY + viewH / 2, 22f, new Color(255, 255, 255, 170));
		}

		Shape oldClip = g.getClip();
		g.clip(viewportRect);
		for (int i = 0; i < shown.size(); i++) {
			OwnedStarPartner<?> partner = shown.get(i);
			int x = left + (i % columns) * (CELL + GAP);
			int y = (int) Math.round(viewY + 4 + (i / columns) * ROW_H - scroll);
			if (y + CELL + LABEL_H + 8 < viewY || y - 4 > viewY + viewH) {
				continue;
			}

			UnitIconCache.draw(g, String.valueOf(partner.getStarUnit().getStarUnitId()), x, y, CELL);
			drawCentered(g, BODY_FONT, "Lv." + partner.getLevel() + "/" + partner.getLevelCap(), x + CELL / 2, y + CELL + 16, 14f, Color.WHITE);

			Rectangle bounds = new Rectangle(x - 4, y - 4, CELL + 8, CELL + 8 + LABEL_H);
			nextHits.add(new Hit(bounds.intersection(viewportRect), partner));
		}
		g.setClip(oldClip);
		hits = nextHits;

		//	3. Thanh cuộn bên phải khung
		drawScrollbar(g, panelX + panelW - SCROLLBAR_INSET - SCROLLBAR_W, panelY + 16, panelH - 32, viewH, contentH);

		//	4. Hàng nút phía dưới: Return | Sort by ... | Filter
		int barY = height - BOTTOM_BAR_H + (BOTTOM_BAR_H - CONTROL_H) / 2;
		backButton.setBounds(MARGIN, barY, 130, CONTROL_H).paint(g);

		List<Control> nextControls = new ArrayList<>();

		int sortX = MARGIN + 190;
		int sortW = 400;
		int labelW = 170;
		drawRibbon(g, sortX, barY, sortW, CONTROL_H, new Color(96, 152, 240, 240), new Color(40, 84, 190, 240));
		g.setColor(new Color(255, 255, 255, 120));
		g.fillRect(sortX + labelW, barY + 8, 2, CONTROL_H - 16);
		drawLabel(g, BUTTON_FONT, "Sort by", sortX + labelW / 2 + 6, barY + CONTROL_H / 2 + 7, 22f);
		drawLabel(g, BUTTON_FONT, sort.label, sortX + labelW + (sortW - labelW) / 2, barY + CONTROL_H / 2 + 7, 22f);
		nextControls.add(new Control(new Rectangle(sortX, barY, sortW, CONTROL_H), () -> {
			sort = sort.next();
			refresh();
		}));

		int filterW = 320;
		int filterX = width - MARGIN - filterW;
		boolean canFilter = !groups.isEmpty();
		int active = activeFilterCount();
		drawRibbon(g, filterX, barY, filterW, CONTROL_H,
				active > 0 ? new Color(120, 200, 150, 240) : new Color(96, 152, 240, 240),
				active > 0 ? new Color(40, 140, 100, 240) : new Color(40, 84, 190, 240));
		drawLabel(g, BUTTON_FONT, active > 0 ? "Filter (" + active + ")" : "Filter", filterX + filterW / 2, barY + CONTROL_H / 2 + 7, 22f);
		if (canFilter) {
			nextControls.add(new Control(new Rectangle(filterX, barY, filterW, CONTROL_H), () -> {
				filterOpen = true;
				filterScroll = 0;
			}));
		}
		controls = nextControls;

		//	5. Hộp thoại lọc nằm trên cùng
		if (filterOpen) {
			paintFilterDialog(g, width, height);
		} else {
			chipHits = List.of();
		}
	}

	private void paintFilterDialog(Graphics2D g, int width, int height) {
		g.setColor(new Color(4, 8, 30, 170));
		g.fillRect(0, 0, width, height);

		int dw = Math.min(width - 2 * MARGIN, 900);
		int dh = Math.min(height - 100, 560);
		int dx = (width - dw) / 2;
		int dy = (height - dh) / 2;

		g.setColor(new Color(14, 18, 44, 240));
		g.fill(new RoundRectangle2D.Double(dx, dy, dw, dh, PANEL_ARC, PANEL_ARC));
		drawGlassPanel(g, dx, dy, dw, dh);

		drawRibbon(g, dx + (dw - 220) / 2, dy + 14, 220, 44, new Color(96, 152, 240, 240), new Color(40, 84, 190, 240));
		drawLabel(g, TITLE_FONT, "Filter", dx + dw / 2, dy + 14 + 30, 22f);
		drawCentered(g, BODY_FONT, shown.size() + " / " + partners.size(), dx + dw - 70, dy + 42, 16f, new Color(190, 215, 255));

		//	Vùng nội dung cuộn được: các nhóm (Type / Region / Trainer Class) và nút chọn (chip) của từng giá trị
		int vx = dx + 28;
		int vy = dy + 72;
		int vw = dw - 28 - SCROLLBAR_INSET - SCROLLBAR_W - SCROLLBAR_GAP;
		int vh = dh - 72 - 84;
		filterViewH = vh;
		filterViewport = new Rectangle(vx, vy, vw, vh);
		filterScroll = Math.max(0, Math.min(filterMax, filterScroll));

		List<ChipHit> nextChips = new ArrayList<>();
		Shape oldClip = g.getClip();
		g.clip(filterViewport);

		int cy = 0;
		for (int gi = 0; gi < groups.size(); gi++) {
			FilterGroup<?> group = groups.get(gi);
			int labelY = vy + cy - (int) Math.round(filterScroll);
			g.setFont(BODY_FONT.deriveFont(18f));
			g.setColor(new Color(190, 215, 255));
			g.drawString(group.label(), vx, labelY + 20);
			cy += 32;

			g.setFont(BUTTON_FONT.deriveFont(16f));
			FontMetrics fm = g.getFontMetrics();
			int cx = 0;
			for (Enum<?> option : group.options()) {
				String text = labelOf(option);
				int cw = fm.stringWidth(text) + 28;
				if (cx > 0 && cx + cw > vw) {
					cx = 0;
					cy += CHIP_H + CHIP_GAP;
				}
				int x = vx + cx;
				int y = vy + cy - (int) Math.round(filterScroll);
				boolean on = selected.get(gi).contains(option);
				drawChip(g, x, y, cw, CHIP_H, text, on);
				nextChips.add(new ChipHit(new Rectangle(x, y, cw, CHIP_H).intersection(filterViewport), gi, option));
				cx += cw + CHIP_GAP;
			}
			cy += CHIP_H + 22;
		}
		g.setClip(oldClip);
		chipHits = nextChips;

		int contentH = Math.max(0, cy - 22);
		filterMax = Math.max(0, contentH - vh);

		//	Thanh cuộn của hộp thoại (chỉ để xem vị trí)
		int trackX = dx + dw - SCROLLBAR_INSET - SCROLLBAR_W;
		g.setColor(new Color(255, 255, 255, 40));
		g.fillRoundRect(trackX, vy, SCROLLBAR_W, vh, SCROLLBAR_W, SCROLLBAR_W);
		int thumbH = (contentH <= vh) ? vh : Math.max(40, (int) Math.round(vh * (vh / (double) contentH)));
		int thumbY = vy + ((filterMax > 0) ? (int) Math.round((filterScroll / filterMax) * (vh - thumbH)) : 0);
		g.setColor(new Color(255, 255, 255, 170));
		g.fillRoundRect(trackX, thumbY, SCROLLBAR_W, thumbH, SCROLLBAR_W, SCROLLBAR_W);

		int footerY = dy + dh - 66;
		clearButton.setBounds(dx + dw / 2 - 190, footerY, 170, CONTROL_H).paint(g);
		doneButton.setBounds(dx + dw / 2 + 20, footerY, 170, CONTROL_H).paint(g);
	}

	private static void drawChip(Graphics2D g, int x, int y, int w, int h, String text, boolean on) {
		RoundRectangle2D chip = new RoundRectangle2D.Double(x, y, w, h, h, h);
		if (on) {
			g.setPaint(new GradientPaint(0, y, new Color(96, 152, 240), 0, y + h, new Color(40, 84, 190)));
			g.fill(chip);
			g.setColor(Color.WHITE);
		} else {
			g.setColor(new Color(255, 255, 255, 28));
			g.fill(chip);
			g.setColor(new Color(255, 255, 255, 90));
		}
		g.setStroke(new BasicStroke(1.5f));
		g.draw(chip);

		g.setColor(on ? Color.WHITE : new Color(220, 230, 255));
		FontMetrics fm = g.getFontMetrics();
		g.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + (h + fm.getAscent() - fm.getDescent()) / 2);
	}

	private void drawScrollbar(Graphics2D g, int x, int y, int h, int viewH, int contentH) {
		trackRect = new Rectangle(x, y, SCROLLBAR_W, h);
		g.setColor(new Color(255, 255, 255, 40));
		g.fillRoundRect(x, y, SCROLLBAR_W, h, SCROLLBAR_W, SCROLLBAR_W);

		int thumbH = (contentH <= viewH) ? h : Math.max(40, (int) Math.round(h * (viewH / (double) contentH)));
		int thumbY = y;
		if (maxScroll > 0) {
			thumbY = y + (int) Math.round((scroll / maxScroll) * (h - thumbH));
		}
		thumbRect = new Rectangle(x, thumbY, SCROLLBAR_W, thumbH);
		g.setColor(new Color(255, 255, 255, 170));
		g.fillRoundRect(x, thumbY, SCROLLBAR_W, thumbH, SCROLLBAR_W, SCROLLBAR_W);
	}

	private static void drawGlassPanel(Graphics2D g, int x, int y, int w, int h) {
		RoundRectangle2D panel = new RoundRectangle2D.Double(x, y, w, h, PANEL_ARC, PANEL_ARC);

		for (int i = 1; i <= 5; i++) {
			g.setColor(new Color(0, 0, 0, 14));
			g.fill(new RoundRectangle2D.Double(x - i * 2, y - i * 2 + 6, w + i * 4, h + i * 4,
					PANEL_ARC + i * 4, PANEL_ARC + i * 4));
		}

		g.setPaint(new GradientPaint(0, y, new Color(255, 255, 255, 38), 0, y + h, new Color(110, 175, 255, 26)));
		g.fill(panel);
	}

	//	Băng hai đầu nhọn như trong bản phác thảo
	private static void drawRibbon(Graphics2D g, int x, int y, int w, int h, Color top, Color bottom) {
		int tip = h / 3;
		Path2D p = new Path2D.Double();
		p.moveTo(x + tip, y);
		p.lineTo(x + w - tip, y);
		p.lineTo(x + w, y + h / 2.0);
		p.lineTo(x + w - tip, y + h);
		p.lineTo(x + tip, y + h);
		p.lineTo(x, y + h / 2.0);
		p.closePath();

		g.setColor(new Color(0, 0, 0, 70));
		g.translate(0, 3);
		g.fill(p);
		g.translate(0, -3);

		g.setPaint(new GradientPaint(0, y, top, 0, y + h, bottom));
		g.fill(p);
		g.setStroke(new BasicStroke(2f));
		g.setColor(new Color(255, 255, 255, 200));
		g.draw(p);
	}

	private static void drawLabel(Graphics2D g, Font font, String text, int centerX, int baseline, float size) {
		g.setFont(font.deriveFont(size));
		int x = centerX - g.getFontMetrics().stringWidth(text) / 2;
		g.setColor(new Color(0, 20, 70, 130));
		g.drawString(text, x + 1, baseline + 2);
		g.setColor(Color.WHITE);
		g.drawString(text, x, baseline);
	}

	private static void drawCentered(Graphics2D g, Font font, String text, int centerX, int baseline, float size, Color color) {
		g.setFont(font.deriveFont(size));
		g.setColor(color);
		g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, baseline);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Input																											*/

	@Override
	public void onClick(int x, int y) {
		if (filterOpen) {                                            //	Hộp thoại lọc đang mở: chỉ nhận các nút trong hộp thoại
			if (doneButton.click(x, y) || clearButton.click(x, y)) {
				return;
			}
			if (filterViewport.contains(x, y)) {
				for (ChipHit chip : chipHits) {
					if (chip.bounds().contains(x, y)) {
						Set<Object> set = selected.get(chip.group());
						if (!set.remove(chip.value())) {
							set.add(chip.value());
						}
						refresh();
						return;
					}
				}
			}
			return;
		}

		if (backButton.click(x, y)) {
			return;
		}
		for (Control control : controls) {
			if (control.bounds().contains(x, y)) {
				control.action().run();
				return;
			}
		}

		//	Bấm lên/xuống thanh cuộn (ngoài con trượt) để cuộn cả một trang
		if (trackRect.contains(x, y)) {
			if (!thumbRect.contains(x, y)) {
				scrollBy(y < thumbRect.y ? -viewportH : viewportH);
			}
			return;
		}

		if (!viewportRect.contains(x, y)) {
			return;
		}
		for (Hit hit : hits) {
			if (hit.bounds().contains(x, y)) {
				onOpen.accept(hit.partner());
				return;
			}
		}
	}

	@Override
	public void onKey(KeyEvent event) {
		if (event.getID() != KeyEvent.KEY_PRESSED) {
			return;
		}
		int code = event.getKeyCode();

		if (filterOpen) {
			switch (code) {
				case KeyEvent.VK_ESCAPE, KeyEvent.VK_ENTER -> filterOpen = false;
				case KeyEvent.VK_UP -> scrollFilterBy(-ROW_H / 2.0);
				case KeyEvent.VK_DOWN -> scrollFilterBy(ROW_H / 2.0);
				case KeyEvent.VK_PAGE_UP -> scrollFilterBy(-filterViewH);
				case KeyEvent.VK_PAGE_DOWN -> scrollFilterBy(filterViewH);
				default -> {
				}
			}
			return;
		}

		switch (code) {
			case KeyEvent.VK_UP -> scrollBy(-ROW_H);
			case KeyEvent.VK_DOWN -> scrollBy(ROW_H);
			case KeyEvent.VK_PAGE_UP -> scrollBy(-viewportH);
			case KeyEvent.VK_PAGE_DOWN -> scrollBy(viewportH);
			case KeyEvent.VK_HOME -> scroll = 0;
			case KeyEvent.VK_END -> scroll = maxScroll;
			default -> {
			}
		}
	}

	//	Gọi từ chỗ nhận sự kiện lăn chuột (MouseWheelEvent.getWheelRotation()): dương = cuộn xuống
	public void onWheel(int rotation) {
		if (filterOpen) {
			scrollFilterBy(rotation * ROW_H / 2.0);
		} else {
			scrollBy(rotation * ROW_H / 2.0);
		}
	}
}