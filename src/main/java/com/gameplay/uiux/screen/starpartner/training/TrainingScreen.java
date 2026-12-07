package com.gameplay.uiux.screen.starpartner.training;

import com.gameplay.data.masterdata.data.config.LevelConfig;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.play.collection.ownedstarpartner.OwnedStarPartner;
import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.session.GameSession;
import com.gameplay.uiux.widget.button.Button;
import com.gameplay.uiux.widget.collection.unit.UnitIconCache;
import com.i18n.I18n;
import com.utils.StringUtils;

import java.awt.*;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

public class TrainingScreen implements Screen {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final long TEST_EXP = 100000L;					//	TODO: thay bằng cơ chế luyện tập thật (tốn tài nguyên gì, nhận bao nhiêu EXP)

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final Supplier<String> nameGetter;
	private final OwnedStarPartner<?> partner;
	private final Button gainExpButton;
	private final Button unlockButton;
	private final Button backButton;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	//	onChanged: partner vừa đổi (gọi session.save()); onBack: quay lại màn Collection
	public TrainingScreen(OwnedStarPartner<?> partner, Runnable onChanged, Runnable onBack, Supplier<String> nameGetter) {
		this.partner = partner;
		this.gainExpButton = new Button("Luyện tập (+" + TEST_EXP + " EXP)", () -> {
			partner.gainEXP(TEST_EXP);
			onChanged.run();
		});
		this.unlockButton = new Button("Mở giới hạn cấp", () -> {
			partner.unlockLevelCap();
			onChanged.run();
		});
		this.nameGetter = nameGetter;
		this.backButton = new Button("Quay lại", onBack);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	@Override
	public void paint(Graphics2D g, int width, int height) {
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setPaint(new GradientPaint(0, 0, new Color(8, 10, 28), 0, height, new Color(30, 22, 64)));
		g.fillRect(0, 0, width, height);

		String id = partner.getStarUnit().getStarUnitId();
		String label = String.valueOf(I18n.get("star_partner." + StringUtils.lowerSnakeCase(id), nameGetter.get()));
		UnitIconCache.draw(g, id, 80, 110, 220);

		int x = 340;
		text(g, label, x, 140, 34f, Color.WHITE);
		text(g, "Cấp " + partner.getLevel() + " / " + partner.getLevelCap(), x, 190, 24f, Color.WHITE);

		//	Thanh EXP: đầy rồi (đang ở giới hạn cấp) thì hiện đầy
		//	getEXPToNextLevel() là EXP cần cho cấp hiện tại (0 nếu đã chạm giới hạn)
		long need = partner.getEXPToNextLevel();
		float ratio = (need <= 0) ? 1f : Math.min(1f, partner.getCurrentEXP() / (float) need);
		bar(g, x, 205, 420, 14, ratio, new Color(120, 200, 255));
		text(g, (need <= 0) ? "Đã đạt giới hạn cấp" : partner.getCurrentEXP() + " / " + need + " EXP", x, 245, 16f,
				new Color(255, 255, 255, 190));

		text(g, "Nexus Evolution: " + partner.getNexusEvolutionRank() + " / " + LevelConfig.MAX_EVOLUTION_RANK,
				x, 290, 18f, Color.WHITE);

		List<Move> moves = partner.getMoveset();
		text(g, "Bộ chiêu", x, 340, 20f, Color.WHITE);
		for (int i = 0; i < moves.size(); i++) {
			text(g, "• " + moves.get(i), x + 10, 372 + i * 26, 16f, new Color(255, 255, 255, 210));
		}

		gainExpButton.setBounds(80, 380, 220, 52).paint(g);
		unlockButton.setBounds(80, 446, 220, 52).paint(g);
		backButton.setBounds(40, height - 80, 160, 48).paint(g);
	}

	private static void text(Graphics2D g, String s, int x, int baseline, float size, Color color) {
		g.setFont(g.getFont().deriveFont(Font.BOLD, size));
		g.setColor(color);
		g.drawString(s, x, baseline);
	}

	private static void bar(Graphics2D g, int x, int y, int w, int h, float ratio, Color color) {
		g.setColor(new Color(255, 255, 255, 40));
		g.fillRoundRect(x, y, w, h, h, h);
		g.setColor(color);
		g.fillRoundRect(x, y, Math.round(w * ratio), h, h, h);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Input																											*/

	@Override
	public void onClick(int x, int y) {
		if (gainExpButton.click(x, y) || unlockButton.click(x, y)) {
			return;
		}
		backButton.click(x, y);
	}
}