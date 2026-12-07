package com.gameplay.uiux.screen.battle.sprite;

import com.gameplay.battle.engine.entity.unit.BattleUnit;

import java.util.List;

//	Quyết định thư mục sprite của một unit trong trận. Đổi quy ước đặt tên / chọn form thì chỉ thay lớp này
public interface SpriteLocator {

	//	Các thư mục có thể dùng, ưu tiên từ trên xuống (tính từ assets/); cái đầu tiên có AnimData.xml được dùng. Rỗng = unit không có sprite
	List<String> foldersOf(BattleUnit unit);
}
