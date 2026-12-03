package com.gameplay.uiux.audio;

import javax.sound.sampled.*;
import javax.swing.*;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MusicPlayer {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final String FOLDER = "assets";

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	//	Một luồng nền duy nhất để nạp nhạc; daemon nên không giữ game sống khi đóng cửa sổ
	private final ExecutorService loader = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "music-loader");
		thread.setDaemon(true);
		return thread;
	});

	private Clip clip;												//	Bản đang phát (null = im lặng)
	private String currentTrack;									//	Bản đang phát hoặc đang nạp
	private long request;											//	Tăng mỗi lần play / stop; bản nạp xong mà khác số này thì bỏ
	private float volume = 0.8f;									//	0 = tắt tiếng, 1 = to nhất

	/*------------------------------------------------------------------------------------------------------------------
	.	Playback																										*/

	//	Phát bản nhạc ở path (vd. "audio/title.mp3"), lặp liên tục; đang phát / đang nạp đúng bản này thì giữ nguyên
	public void play(String path) {
		if (path == null) {
			stop();
			return;
		}
		if (path.equals(currentTrack)) {
			return;
		}

		stopClip();
		currentTrack = path;
		long ticket = ++request;

		loader.submit(() -> {
			Clip loaded = load(path);								//	Chạy ở luồng nền
			SwingUtilities.invokeLater(() -> start(loaded, ticket));
		});
	}

	public void stop() {
		request++;													//	Bỏ cả bản đang nạp dở
		stopClip();
		currentTrack = null;
	}

	public boolean isPlaying() {
		return clip != null && clip.isRunning();
	}

	public String getCurrentTrack() {
		return currentTrack;
	}

	//	Trên EDT: nạp xong thì phát, trừ khi trong lúc nạp đã có yêu cầu mới hơn
	private void start(Clip loaded, long ticket) {
		if (loaded == null) {
			if (ticket == request) {
				currentTrack = null;								//	Nạp lỗi: cho phép thử lại lần sau
			}
			return;
		}

		if (ticket != request) {
			loaded.close();											//	Đã có yêu cầu khác: bỏ bản này
			return;
		}

		clip = loaded;
		applyVolume();
		clip.loop(Clip.LOOP_CONTINUOUSLY);
	}

	private void stopClip() {
		if (clip != null) {
			clip.stop();
			clip.close();											//	Giải phóng bộ nhớ của bản nhạc
			clip = null;
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Volume																											*/

	public float getVolume() {
		return volume;
	}

	public void setVolume(float volume) {
		this.volume = Math.max(0f, Math.min(1f, volume));
		applyVolume();
	}

	//	Âm lượng 0..1 đổi sang decibel cho MASTER_GAIN
	private void applyVolume() {
		if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
			return;
		}

		FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
		float db = (volume <= 0f) ? gain.getMinimum() : (float) (20 * Math.log10(volume));
		gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Loading (luồng nền)																								*/

	private static Clip load(String path) {
		try (InputStream raw = open(path)) {
			if (raw == null) {
				System.err.println("[MusicPlayer] Không thấy " + path + " (classpath:/" + FOLDER + "/" + path
						+ " hoặc " + new File(FOLDER, path).getAbsolutePath() + ")");
				return null;
			}

			//	BufferedInputStream: AudioSystem cần đọc thử đầu file rồi quay lại
			AudioInputStream source = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
			Clip clip = AudioSystem.getClip();
			clip.open(toPcm(source));								//	Giải mã cả bài ở đây
			return clip;
		} catch (Exception e) {
			System.err.println("[MusicPlayer] Không phát được " + path + ": " + e.getMessage()
					+ (path.toLowerCase().endsWith(".mp3") ? " (MP3 cần thư viện mp3spi)" : ""));
			return null;
		}
	}

	private static InputStream open(String path) throws Exception {
		InputStream in = MusicPlayer.class.getResourceAsStream("/" + FOLDER + "/" + path);
		if (in != null) {
			return in;
		}

		File file = new File(FOLDER, path);
		return file.isFile() ? new FileInputStream(file) : null;
	}

	//	MP3 (qua mp3spi) hay WAV lạ (24-bit, nén...) đều đổi sang PCM 16-bit trước khi đưa vào Clip
	private static AudioInputStream toPcm(AudioInputStream source) {
		AudioFormat format = source.getFormat();
		if (format.getEncoding() == AudioFormat.Encoding.PCM_SIGNED && format.getSampleSizeInBits() == 16) {
			return source;
		}

		AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, format.getSampleRate(), 16,
				format.getChannels(), format.getChannels() * 2, format.getSampleRate(), false);
		return AudioSystem.getAudioInputStream(pcm, source);
	}
}
