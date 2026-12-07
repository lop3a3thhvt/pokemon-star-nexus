package com.gameplay.uiux.screen.battle.sprite;

import com.gameplay.data.masterdata.template.move.Move;

import java.util.List;

//	Chiêu nào chạy những anim nào, theo thứ tự (vd. ["Charge", "Shoot"]). Đổi nguồn dữ liệu (JSON của chiêu, bảng trong code) thì chỉ thay lớp cài đặt
public interface MoveAnimationResolver {

	//	Danh sách tên anim chạy lần lượt; rỗng = không có anim ra đòn
	List<String> animsOf(Move move);
}
