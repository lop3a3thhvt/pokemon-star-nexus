package com.gameplay.uiux.screen.starpartner;

import com.gameplay.data.play.collection.ownedstarpartner.OwnedStarPartner;
import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.widget.collection.unit.UnitIconCache;
import com.gameplay.uiux.widget.button.Button;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class StarPartnerCollectionScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final int CELL = 120;
	private static final int GAP = 18;
	private static final int ROWS_PER_PAGE = 3;
	private static final int TOP = 130;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final List<OwnedStarPartner<?>> partners;
	private final Consumer<OwnedStarPartner<?>> onOpen;
	private final Button backButton;
	private final Button prevButton;
	private final Button nextButton;

	private int page;
	private List<Hit> hits = List.of();

	private record Hit(Rectangle bounds, OwnedStarPartner<?> partner) {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public StarPartnerCollectionScreen(List<? extends OwnedStarPartner<?>> partners, Consumer<OwnedStarPartner<?>> onOpen, Runnable onBack) {
		this.partners = new ArrayList<>(partners);
		this.onOpen = onOpen;
		this.backButton = new Button("Return", onBack);
		this.prevButton = new Button("<", () -> page = Math.max(0, page - 1));
		this.nextButton = new Button(">", () -> page = Math.min(pageCount() - 1, page + 1));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Layout																											*/

	private int columns(int width) {
		return Math.max(1, (width - 120) / (CELL + GAP));
	}

	private int pageSize(int width) {
		return columns(width) * ROWS_PER_PAGE;
	}

	private int pageCount() {
		return Math.max(1, (partners.size() + pageSizeCache - 1) / pageSizeCache);
	}

	private int pageSizeCache = 1;

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	@Override
	public void paint(Graphics2D g, int width, int height) {
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setPaint(new GradientPaint(0, 0, new Color(8, 10, 28), 0, height, new Color(30, 22, 64)));
		g.fillRect(0, 0, width, height);

		drawCentered(g, "Star Partner Collection", width / 2, 80, 34f, Color.WHITE);

		int columns = columns(width);
		pageSizeCache = pageSize(width);
		page = Math.min(page, pageCount() - 1);

		List<Hit> next = new ArrayList<>();
		if (partners.isEmpty()) {
			drawCentered(g, "Chưa có Star Partner nào", width / 2, height / 2, 22f, new Color(255, 255, 255, 170));
		}

		int gridWidth = columns * CELL + (columns - 1) * GAP;
		int left = (width - gridWidth) / 2;
		int from = page * pageSizeCache;
		int to = Math.min(partners.size(), from + pageSizeCache);

		for (int i = from; i < to; i++) {
			OwnedStarPartner<?> partner = partners.get(i);
			int index = i - from;
			int x = left + (index % columns) * (CELL + GAP);
			int y = TOP + (index / columns) * (CELL + GAP + 22);

			g.setColor(new Color(20, 26, 52, 190));
			g.fillRoundRect(x - 4, y - 4, CELL + 8, CELL + 8 + 22, 18, 18);
			UnitIconCache.draw(g, String.valueOf(partner.getStarUnit().getStarUnitId()), x, y, CELL);
			drawCentered(g, "Lv." + partner.getLevel(), x + CELL / 2, y + CELL + 16, 14f, Color.WHITE);

			next.add(new Hit(new Rectangle(x - 4, y - 4, CELL + 8, CELL + 30), partner));
		}
		hits = next;

		backButton.setBounds(40, height - 80, 160, 48).paint(g);
		if (pageCount() > 1) {
			prevButton.setBounds(width / 2 - 120, height - 80, 60, 48).paint(g);
			nextButton.setBounds(width / 2 + 60, height - 80, 60, 48).paint(g);
			drawCentered(g, (page + 1) + " / " + pageCount(), width / 2, height - 48, 18f, Color.WHITE);
		}
	}

	private static void drawCentered(Graphics2D g, String text, int centerX, int baseline, float size, Color color) {
		g.setFont(g.getFont().deriveFont(Font.BOLD, size));
		g.setColor(color);
		g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, baseline);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Input																											*/

	@Override
	public void onClick(int x, int y) {
		if (backButton.click(x, y)) {
			return;
		}
		if (pageCount() > 1 && (prevButton.click(x, y) || nextButton.click(x, y))) {
			return;
		}
		for (Hit hit : hits) {
			if (hit.bounds().contains(x, y)) {
				onOpen.accept(hit.partner());
				return;
			}
		}
	}
}