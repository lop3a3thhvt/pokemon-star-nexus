package com.gameplay.uiux.audio;

import javax.sound.sampled.*;

/**
 * Phát một đoạn PCM có điểm lặp mà không hở: tự đẩy dữ liệu liên tục vào SourceDataLine và quay vòng ngay
 * trong bộ đệm của mình, thay cho Clip.loop (nhiều backend Java Sound hở hoặc click khi Clip quay vòng).
 */
public final class LoopPlayer {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	//	Bộ đệm của line (giây): đủ lớn để GC hay luồng khác chiếm CPU một chút cũng không bị đứt tiếng
	private static final double BUFFER_SECONDS = 0.25;

	//	Số frame ghi mỗi lần
	private static final int CHUNK_FRAMES = 2048;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final SourceDataLine line;
	private final byte[] body;
	private final int frameSize;
	private final int loopStart;									//	Frame đầu vòng lặp
	private final int loopEnd;										//	Frame cuối vòng lặp (tính cả frame đó)

	private volatile boolean closed;
	private Thread thread;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	LoopPlayer(AudioFormat format, byte[] body, int loopStart, int loopEnd) throws LineUnavailableException {
		this.body = body;
		this.frameSize = format.getFrameSize();
		this.loopStart = loopStart;
		this.loopEnd = loopEnd;

		line = AudioSystem.getSourceDataLine(format);
		line.open(format, (int) (format.getFrameRate() * BUFFER_SECONDS) * frameSize);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Playback																										*/

	//	Bắt đầu phát từ đầu bài; hết bài nhảy về loopStart và lặp mãi cho tới khi close()
	public synchronized void start() {
		if (closed || thread != null) {
			return;
		}

		line.start();
		thread = new Thread(this::pump, "music-pump");
		thread.setDaemon(true);
		thread.setPriority(Thread.MAX_PRIORITY);
		thread.start();
	}

	public boolean isRunning() {
		return !closed && thread != null && line.isRunning();
	}

	//	Dừng và giải phóng line; gọi xong không dùng lại được
	public synchronized void close() {
		if (closed) {
			return;
		}

		closed = true;
		line.flush();
		line.close();												//	Cũng làm line.write đang chờ trả về
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Controls																										*/

	public boolean isControlSupported(Control.Type type) {
		return line.isControlSupported(type);
	}

	public Control getControl(Control.Type type) {
		return line.getControl(type);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Pump																											*/

	private void pump() {
		int pos = 0;
		try {
			while (!closed) {
				int frames = Math.min(CHUNK_FRAMES, loopEnd + 1 - pos);
				int written = line.write(body, pos * frameSize, frames * frameSize) / frameSize;
				if (written <= 0) {
					Thread.sleep(5);								//	Line đang dừng hoặc đóng: không quay vòng chay CPU
					continue;
				}

				pos += written;
				if (pos > loopEnd) {
					pos = loopStart;
				}
			}
		} catch (InterruptedException | RuntimeException e) {
			//	Line bị đóng giữa chừng: kết thúc luồng
		}
	}
}