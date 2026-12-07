package com.gameplay.uiux.screen.battle.log;

import java.util.ArrayList;
import java.util.List;

//	Nhật ký trận: các dòng chữ theo thứ tự xảy ra, giữ tối đa MAX_LINES dòng gần nhất. Thêm từ luồng nào cũng được
public class BattleLog {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final int MAX_LINES = 100;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final List<String> lines = new ArrayList<>();

	/*------------------------------------------------------------------------------------------------------------------
	.	Write																											*/

	public void add(String line) {
		synchronized (lines) {
			lines.add(line);
			if (lines.size() > MAX_LINES) {
				lines.remove(0);
			}
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Read																											*/

	//	count dòng gần nhất (cũ -> mới); bản sao nên đọc ở luồng vẽ an toàn
	public List<String> recent(int count) {
		synchronized (lines) {
			return List.copyOf(lines.subList(Math.max(0, lines.size() - count), lines.size()));
		}
	}

	public int size() {
		synchronized (lines) {
			return lines.size();
		}
	}
}