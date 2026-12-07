package com.gameplay.uiux.screen.battle.turn;

import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.uiux.widget.button.Button;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class TurnMenu {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int HEIGHT = 170;

	private static final int BUTTON_WIDTH = 190;
	private static final int BUTTON_HEIGHT = 44;
	private static final int GAP = 10;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final Function<BattleUnit, String> unitName;
	private final Function<Move, String> moveName;
	private final Runnable onEndTurn;
	private final Runnable onFlee;										//	null = không có nút Bỏ chạy
	private final java.util.function.Consumer<Move> onMovePicked;			//	Bước sau: chọn mục tiêu rồi ra đòn

	private List<Button> buttons = List.of();							//	Chỉ các nút bấm được, dựng lại mỗi lần vẽ

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public TurnMenu(Function<BattleUnit, String> unitName, Function<Move, String> moveName,
					java.util.function.Consumer<Move> onMovePicked, Runnable onEndTurn, Runnable onFlee) {
		this.unitName = unitName;
		this.moveName = moveName;
		this.onMovePicked = onMovePicked;
		this.onEndTurn = onEndTurn;
		this.onFlee = onFlee;
	}

	//	Bản cũ (không có nút Bỏ chạy)
	public TurnMenu(Function<BattleUnit, String> unitName, Function<Move, String> moveName,
					java.util.function.Consumer<Move> onMovePicked, Runnable onEndTurn) {
		this(unitName, moveName, onMovePicked, onEndTurn, null);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	public void paint(Graphics2D g, BattleTurn turn, int width, int height) {
		BattleUnit actor = turn.getBattleUnit();
		int top = height - HEIGHT;

		g.setFont(g.getFont().deriveFont(Font.BOLD, 18f));
		g.setColor(Color.WHITE);
		g.drawString("Lượt của " + unitName.apply(actor) + "   |   Ether: " + actor.getSyncEther() + " / " + actor.getMaxSyncEther(), 30, top + 22);

		List<Button> next = new ArrayList<>();
		int columns = Math.max(1, (width - 60) / (BUTTON_WIDTH + GAP));
		List<Move> moves = actor.getMoveset();

		for (int i = 0; i < moves.size(); i++) {
			Move move = moves.get(i);
			int x = 30 + (i % columns) * (BUTTON_WIDTH + GAP);
			int y = top + 40 + (i / columns) * (BUTTON_HEIGHT + GAP);

			Button button = new Button(moveName.apply(move), () -> onMovePicked.accept(move)).setBounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT);
			button.paint(g);

			if (turn.canUse(move)) {
				next.add(button);
			} else {
				g.setColor(new Color(0, 0, 0, 140));								//	Không dùng được: làm mờ và bỏ khỏi vùng bấm
				g.fillRoundRect(x, y, BUTTON_WIDTH, BUTTON_HEIGHT, 12, 12);
			}
		}

		Button end = new Button("Kết thúc lượt", onEndTurn).setBounds(width - 190, top + HEIGHT - 60, 160, 44);
		end.paint(g);
		next.add(end);

		if (onFlee != null) {
			Button flee = new Button("Bỏ chạy", onFlee).setBounds(width - 190 - 160 - GAP, top + HEIGHT - 60, 140, 44);
			flee.paint(g);
			next.add(flee);
		}

		buttons = next;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Input																											*/

	//	true nếu bấm trúng một nút
	public boolean onClick(int x, int y) {
		for (Button button : buttons) {
			if (button.click(x, y)) {
				return true;
			}
		}
		return false;
	}
}