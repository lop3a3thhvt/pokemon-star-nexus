package com.gameplay.uiux.core;

import java.util.Objects;

public class ScreenManager {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private Screen current;
	private Runnable repaintRequest = () -> {};				//	Vẽ lại khi đổi màn (để trống nếu chưa có giao diện)

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public Screen getCurrent() {
		return current;
	}

	public void setRepaintRequest(Runnable repaintRequest) {
		this.repaintRequest = (repaintRequest == null) ? () -> {} : repaintRequest;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Navigation																										*/

	//	Chuyển sang screen: màn cũ onExit, màn mới onEnter, rồi vẽ lại
	public void show(Screen screen) {
		Objects.requireNonNull(screen, "screen");
		if (screen == current) {
			return;
		}

		if (current != null) {
			current.onExit();
		}

		current = screen;
		current.onEnter();
		repaintRequest.run();
	}

	//	Màn hình hiện tại cần vẽ lại (vd. dữ liệu đổi, animation)
	public void requestRepaint() {
		repaintRequest.run();
	}
}
