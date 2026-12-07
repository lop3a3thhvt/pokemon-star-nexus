package com.gameplay.uiux.screen.battle.queue;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.turn.queue.BattleActionQueue;
import com.gameplay.battle.engine.entity.unit.BattleUnit;

import java.util.ArrayList;
import java.util.List;

//	Đọc hàng đợi hành động từ engine thành các dòng đơn giản cho giao diện (chỉ unit, bỏ mốc hết hạn). Không vẽ gì
public class ActionQueueView {

	/*------------------------------------------------------------------------------------------------------------------
	.	Row																												*/

	//	unit đến lượt; delay = còn bao lâu nữa (đơn vị Action Clock của engine)
	public record Row(BattleUnit unit, double delay) {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleField field;

	private volatile List<Row> lastRows = List.of();					//	Lần đọc thành công gần nhất

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public ActionQueueView(BattleField field) {
		this.field = field;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Read																											*/

	//	Thứ tự lượt hiện tại
	public List<Row> rows(int limit) {
		return read(limit, null, 0);
	}

	//	Thứ tự lượt nếu actor dùng chiêu có actionSpeed ở lượt này (xem trước, chưa thay đổi gì trong trận)
	public List<Row> rowsAfter(BattleUnit actor, double actionSpeed, int limit) {
		return read(limit, actor, actionSpeed);
	}

	//	Tối đa limit dòng. Runner đổi hàng đợi ở luồng khác: nếu đọc trúng lúc đang đổi thì dùng lại lần đọc trước, vẽ lần sau sẽ đúng
	private List<Row> read(int limit, BattleUnit actor, double actionSpeed) {
		try {
			List<Row> rows = new ArrayList<>();
			BattleActionQueue queue = field.getBattleActionQueue();
			List<BattleActionQueue.Slot> slots = (actor == null) ? queue.getUpcoming() : queue.getUpcomingAfter(actor, actionSpeed);
			for (BattleActionQueue.Slot slot : slots) {
				BattleUnit unit = slot.unit();
				if (unit != null && !slot.isExpiry()) {
					rows.add(new Row(unit, slot.actionClock()));
				}
			}
			lastRows = List.copyOf(rows);
		} catch (RuntimeException e) {
			//	Giữ lastRows
		}

		List<Row> current = lastRows;
		return current.subList(0, Math.min(limit, current.size()));
	}
}