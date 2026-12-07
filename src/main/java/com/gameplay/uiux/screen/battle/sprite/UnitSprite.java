package com.gameplay.uiux.screen.battle.sprite;

import java.awt.*;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

//	Trạng thái hoạt hình của một unit: Idle lặp; Attack / Hurt chạy một lần rồi về Idle; gục thì giữ khung Hurt cuối và mờ đi.
//	Thời gian tính theo tick 1/60 giây như AnimData. Không biết gì về trận: chỉ nhận lệnh play và vẽ
public final class UnitSprite {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final String IDLE = "Idle";
	public static final String ATTACK = "Attack";
	public static final String HURT = "Hurt";
	public static final String FAINT = "Faint";						//	Không có thì dùng Hurt

	private static final double TICKS_PER_SECOND = 60.0;
	private static final double LUNGE_RATIO = 0.7;						//	Lao tới bao nhiêu phần khoảng cách tới mục tiêu
	private static final float FAINTED_ALPHA = 0.5f;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final SpriteSet set;
	private final int direction;

	private String current = IDLE;
	private long startNanos = System.nanoTime();
	private double lungeX;												//	Vector lao tới (pixel màn hình, chưa nhân tỉ lệ)
	private double lungeY;
	private boolean fainted;
	private final Deque<String> queued = new ArrayDeque<>();				//	Các anim chờ chạy tiếp sau anim hiện tại

	public UnitSprite(SpriteSet set, int direction) {
		this.set = set;
		this.direction = direction;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Commands																										*/

	//	Chạy anim một lần rồi về Idle (anim không có trong bộ sprite thì bỏ qua)
	public synchronized void play(String anim) {
		play(anim, 0, 0);
	}

	//	Như trên; (dx, dy) là hướng và khoảng cách tới mục tiêu, anim có Rush / Hit sẽ lao tới rồi lùi lại
	public synchronized void play(String anim, double dx, double dy) {
		if (set.anim(anim) == null || set.sheet(anim) == null) {
			return;
		}
		queued.clear();
		this.current = anim;
		this.startNanos = System.nanoTime();
		this.lungeX = dx;
		this.lungeY = dy;
	}

	//	Chạy lần lượt nhiều anim (vd. Charge rồi Shoot) rồi về Idle; anim không có trong bộ sprite thì bỏ qua. (dx, dy) áp cho mọi anim có Hit
	public synchronized void playSequence(List<String> anims, double dx, double dy) {
		List<String> usable = anims.stream().filter(a -> set.anim(a) != null && set.sheet(a) != null).toList();
		if (usable.isEmpty()) {
			return;
		}

		play(usable.get(0), dx, dy);
		queued.addAll(usable.subList(1, usable.size()));
	}

	//	Gục: chạy anim Faint một lần rồi giữ khung cuối (bộ sprite không có Faint thì dùng khung Hurt); hồi lại thì về Idle
	public synchronized void setFainted(boolean fainted) {
		if (fainted == this.fainted) {
			return;
		}
		this.fainted = fainted;
		this.queued.clear();
		this.current = IDLE;
		this.startNanos = System.nanoTime();								//	Mốc bắt đầu anim gục
	}

	private String faintAnim() {
		return (set.anim(FAINT) != null && set.sheet(FAINT) != null) ? FAINT : HURT;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	//	(groundX, groundY) là chỗ đặt mốc neo của sprite; scale phóng to nguyên (pixel art)
	public synchronized void draw(Graphics2D g, int groundX, int groundY, int scale) {
		String name = fainted ? faintAnim() : current;
		SpriteAnimData.Anim anim = set.anim(name);
		SpriteSheet sheet = set.sheet(name);
		if (anim == null || sheet == null) {
			name = IDLE;
			anim = set.anim(IDLE);
			sheet = set.sheet(IDLE);
			if (anim == null || sheet == null) {
				return;
			}
		}

		double ticks = (System.nanoTime() - startNanos) / 1_000_000_000.0 * TICKS_PER_SECOND;
		int index;
		double lunge = 0;

		if (fainted) {
			index = frameAt(anim, ticks);									//	Quá thời lượng thì giữ khung cuối
		} else if (name.equals(IDLE)) {
			index = frameAt(anim, ticks % Math.max(1, anim.totalTicks()));
		} else if (ticks >= anim.totalTicks()) {
			current = queued.isEmpty() ? IDLE : queued.poll();			//	Hết anim: chạy anim kế trong hàng đợi, không còn thì về Idle
			startNanos = System.nanoTime();
			if (current.equals(IDLE)) {
				lungeX = 0;
				lungeY = 0;
			}
			anim = set.anim(current);
			sheet = set.sheet(current);
			if (anim == null || sheet == null) {
				return;
			}
			index = 0;
			lunge = lungeAmount(anim, 0);
		} else {
			index = frameAt(anim, ticks);
			lunge = lungeAmount(anim, ticks);
		}

		SpriteSheet.Frame frame = sheet.frame(direction, index);
		int x = groundX - frame.anchorX() * scale + (int) Math.round(lungeX * LUNGE_RATIO * lunge);
		int y = groundY - frame.anchorY() * scale + (int) Math.round(lungeY * LUNGE_RATIO * lunge);

		Object oldInterpolation = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
		Composite oldComposite = g.getComposite();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		if (fainted) {
			g.setComposite(AlphaComposite.SrcOver.derive(FAINTED_ALPHA));
		}
		g.drawImage(frame.image(), x, y, frame.image().getWidth() * scale, frame.image().getHeight() * scale, null);
		g.setComposite(oldComposite);
		if (oldInterpolation != null) {
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterpolation);
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Timing																											*/

	private static int frameAt(SpriteAnimData.Anim anim, double ticks) {
		double acc = 0;
		for (int i = 0; i < anim.frameCount(); i++) {
			acc += anim.durations().get(i);
			if (ticks < acc) {
				return i;
			}
		}
		return anim.frameCount() - 1;
	}

	//	0 -> 1 từ khung Rush tới khung Hit, giữ 1 tới khung Return, rồi 1 -> 0 tới hết anim; anim không có Hit thì không lao
	private static double lungeAmount(SpriteAnimData.Anim anim, double ticks) {
		int hit = anim.hitFrame();
		if (hit < 0) {
			return 0;
		}

		int rush = (anim.rushFrame() >= 0) ? anim.rushFrame() : 0;
		int back = (anim.returnFrame() >= 0) ? anim.returnFrame() : hit;

		double rushStart = anim.startTickOf(rush);
		double hitStart = anim.startTickOf(hit);
		double backStart = anim.startTickOf(back);
		double end = anim.totalTicks();

		if (ticks < rushStart) {
			return 0;
		}
		if (ticks < hitStart) {
			return (ticks - rushStart) / Math.max(1, hitStart - rushStart);
		}
		if (ticks < backStart) {
			return 1;
		}
		return 1 - (ticks - backStart) / Math.max(1, end - backStart);
	}
}
