package com.gameplay.uiux.audio;

import javax.sound.sampled.*;
import java.io.IOException;
import java.util.Arrays;

public final class SeamlessLoop {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	//	Mẫu nhỏ hơn mức này (khoảng -40 dB) coi là im lặng
	private static final int SILENCE_THRESHOLD = 300;

	//	Crossfade ngắn để xóa tiếng click ở mối nối (điểm nối đã khớp nhạc nên không cần dài)
	private static final double DEFAULT_CROSSFADE_SECONDS = 0.1;

	//	Độ dài đoạn nhạc dùng để so khớp (giây). Dài hơn = khớp nhịp/hòa âm chắc hơn
	private static final double MATCH_SECONDS = 1.5;

	//	Chỉ tìm điểm cuối trong khoảng này tính từ cuối bài (giây)
	private static final double SEARCH_SECONDS = 20.0;

	//	Vòng lặp ngắn nhất cho phép (giây)
	private static final double MIN_LOOP_SECONDS = 4.0;

	//	Tần số lấy mẫu dùng khi phân tích (Hz), thấp để tìm nhanh
	private static final double ANALYSIS_RATE = 2000.0;

	//	Số frame dùng khi tinh chỉnh vị trí ở tần số gốc
	private static final int REFINE_FRAMES = 4096;

	//	Ưu tiên nhẹ vòng lặp dài hơn khi điểm khớp gần bằng nhau
	private static final double LENGTH_BIAS = 0.05;

	/** Truyền làm introSeconds để tự dò điểm đầu vòng lặp (xem findLoopStart). */
	public static final double AUTO = -1;

	//	Tự dò điểm đầu: đoạn cuối bài (giây) dùng làm mẫu, độ khớp tối thiểu để tin, ưu tiên nhẹ điểm đầu sớm hơn
	private static final double START_MATCH_SECONDS = 2.0;
	private static final double MIN_START_SCORE = 0.85;
	private static final double START_BIAS = 0.03;

	/*------------------------------------------------------------------------------------------------------------------
	.	Prepare																											*/

	private SeamlessLoop() {}

	/** Kết quả tính toán: dữ liệu đã cắt/trộn và điểm lặp (frame, loopEnd tính cả frame đó). */
	static final class Plan {
		final byte[] body;
		final int loopStart;
		final int loopEnd;

		Plan(byte[] body, int loopStart, int loopEnd) {
			this.body = body;
			this.loopStart = loopStart;
			this.loopEnd = loopEnd;
		}
	}

	public static LoopPlayer prepare(AudioInputStream pcm, double introSeconds)
			throws IOException, LineUnavailableException {
		return prepare(pcm, introSeconds, DEFAULT_CROSSFADE_SECONDS);
	}

	/**
	 * pcm là PCM_SIGNED 16-bit little-endian (đầu ra của toPcm). Stream sẽ được đóng sau khi đọc.
	 * introSeconds: thời điểm bắt đầu vòng lặp theo file gốc (đoạn dạo chỉ phát một lần). Với file có tag
	 * loop_start thì đó chính là giá trị này. 0 = lặp cả bài. AUTO (số âm) = tự dò: tìm chỗ mà nhạc phía trước
	 * giống đoạn cuối bài nhất (bài đã cắt sẵn đúng điểm lặp); không đủ tin cậy thì lặp cả bài.
	 * crossfadeSeconds: crossfade ngắn ở mối nối để chống click, 0 = tắt.
	 * Trả về LoopPlayer đã mở line nhưng CHƯA chạy: người gọi gọi player.start().
	 */
	public static LoopPlayer prepare(AudioInputStream pcm, double introSeconds, double crossfadeSeconds)
			throws IOException, LineUnavailableException {
		AudioFormat format = pcm.getFormat();
		byte[] data;
		try (pcm) {
			data = pcm.readAllBytes();
		}

		Plan plan = plan(data, format, introSeconds, crossfadeSeconds);
		return new LoopPlayer(format, plan.body, plan.loopStart, plan.loopEnd);
	}

	static Plan plan(byte[] data, AudioFormat format, double introSeconds, double crossfadeSeconds)
			throws IOException {
		if (format.getEncoding() != AudioFormat.Encoding.PCM_SIGNED
				|| format.getSampleSizeInBits() != 16 || format.isBigEndian()) {
			throw new IllegalArgumentException("Cần PCM_SIGNED 16-bit little-endian");
		}

		int frameSize = format.getFrameSize();
		int channels = format.getChannels();
		double rate = format.getFrameRate();
		int frames = data.length / frameSize;
		if (frames == 0) {
			throw new IOException("Empty audio stream");
		}

		//	Cắt im lặng ở hai đầu
		int first = firstLoudFrame(data, frameSize, frames);
		int last = lastLoudFrame(data, frameSize, frames);
		if (last <= first) {									//	Cả bài im lặng hoặc quá ngắn: không cắt
			first = 0;
			last = frames - 1;
		}
		int end = last + 1;										//	Cuối bài (không tính), theo tọa độ file gốc

		//	Điểm đầu vòng lặp S (tọa độ file gốc): sau đoạn dạo, nếu đoạn dạo ăn hết bài thì lặp cả bài
		int s;
		if (introSeconds < 0) {
			s = findLoopStart(data, frameSize, channels, rate, first, end);
		} else {
			long introFrames = Math.round(introSeconds * rate);
			s = (introFrames > first && introFrames < end - 1) ? (int) introFrames : first;
		}

		//	Điểm cuối vòng lặp E: chỗ nhảy về S nghe liền mạch nhất
		int e = findLoopEnd(data, frameSize, channels, rate, s, end);
		boolean before = s >= matchFrames(rate);				//	Có đủ nhạc trước S để so khớp thì so đoạn trước

		int cf = (int) Math.round(Math.max(0, crossfadeSeconds) * rate);
		int fade = before ? Math.min(cf, Math.min(s, (e - s) / 4))
						  : Math.min(cf, Math.min(end - e, (e - s) / 4));

		byte[] body = Arrays.copyOfRange(data, first * frameSize, e * frameSize);
		if (fade > 0) {
			if (before) {
				blendTail(data, body, frameSize, channels, first, s, e, fade);
			} else {
				blendHead(data, body, frameSize, channels, first, s, e, fade);
			}
		}
		return new Plan(body, s - first, e - first - 1);
	}

	private static int matchFrames(double rate) {
		return (int) Math.round(MATCH_SECONDS * rate);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Loop point search																								*/

	/**
	 * Tự dò điểm đầu vòng lặp S (tọa độ file gốc): tìm S sao cho đoạn [S - match, S) giống đoạn cuối bài
	 * [end - match, end) nhất, tức hết bài nhảy về S nghe như bài chạy tiếp. Độ khớp dưới MIN_START_SCORE
	 * (bài không được cắt sẵn đúng điểm lặp) thì trả về first, tức lặp cả bài.
	 */
	private static int findLoopStart(byte[] data, int frameSize, int channels, double rate, int first, int end) {
		int match = (int) Math.round(START_MATCH_SECONDS * rate);
		int minLoop = (int) Math.min(Math.round(MIN_LOOP_SECONDS * rate), (end - first) / 2);
		int lo = first + match;									//	Trước S phải có đủ nhạc để so
		int hi = end - minLoop;
		int factor = Math.max(1, (int) Math.round(rate / ANALYSIS_RATE));
		int w = match / factor;
		if (hi <= lo || w < 16) {
			return first;
		}

		float[] ds = downmix(data, frameSize, channels, end, factor);
		double[] energy = new double[ds.length + 1];
		for (int i = 0; i < ds.length; i++) {
			energy[i + 1] = energy[i] + (double) ds[i] * ds[i];
		}

		int refD = ds.length - w;								//	Đoạn mẫu: w mẫu cuối bài
		double refEnergy = energy[ds.length] - energy[refD];
		if (refEnergy <= 0) {
			return first;
		}

		int loD = (lo + factor - 1) / factor;
		int hiD = Math.min(hi / factor, ds.length);
		int bestD = -1;
		double bestScore = Double.NEGATIVE_INFINITY;
		double bestRaw = 0;
		for (int sd = loD; sd <= hiD; sd += 2) {				//	Bước thô 2 mẫu, tinh chỉnh ở dưới
			int cd = sd - w;									//	Cửa sổ [sd - w, sd)
			double candEnergy = energy[sd] - energy[cd];
			if (candEnergy <= 0) {
				continue;
			}
			double dot = 0;
			for (int k = 0; k < w; k++) {
				dot += ds[refD + k] * ds[cd + k];
			}
			double raw = dot / Math.sqrt(refEnergy * candEnergy);
			double score = raw + START_BIAS * (hiD - sd) / (double) (hiD - loD + 1);
			if (score > bestScore) {
				bestScore = score;
				bestRaw = raw;
				bestD = sd;
			}
		}
		if (bestD < 0 || bestRaw < MIN_START_SCORE) {
			return first;
		}

		//	Bước tinh ở tần số gốc quanh kết quả thô
		int r = Math.min(match, REFINE_FRAMES);
		float[] ref = new float[r];
		double refE = 0;
		for (int k = 0; k < r; k++) {
			ref[k] = monoAt(data, (end - r + k) * frameSize, channels);
			refE += ref[k] * ref[k];
		}
		int center = bestD * factor;
		int best = center;
		double bestFine = Double.NEGATIVE_INFINITY;
		for (int sCand = Math.max(lo, center - 2 * factor); sCand <= Math.min(hi, center + 2 * factor); sCand++) {
			double dot = 0;
			double candE = 0;
			for (int k = 0; k < r; k++) {
				float b = monoAt(data, (sCand - r + k) * frameSize, channels);
				dot += ref[k] * b;
				candE += b * b;
			}
			if (refE <= 0 || candE <= 0) {
				continue;
			}
			double score = dot / Math.sqrt(refE * candE);
			if (score > bestFine) {
				bestFine = score;
				best = sCand;
			}
		}
		return best;
	}

	/**
	 * Tìm E (frame, tọa độ file gốc, không tính) để nhảy từ E - 1 về S nghe liền mạch.
	 * - Có đủ nhạc trước S (S >= MATCH_SECONDS, thường là bài có đoạn dạo): so đoạn [E - match, E) với
	 *   [S - match, S). E được phép bằng đúng cuối bài (bài đã được cắt sẵn đúng điểm lặp).
	 * - Không có đoạn dạo: so đoạn [E, E + match) với [S, S + match), tức nhạc phát tiếp sau E giống nhạc sau S.
	 * Không tìm được thì trả về end.
	 */
	private static int findLoopEnd(byte[] data, int frameSize, int channels, double rate, int s, int end) {
		int match = matchFrames(rate);
		boolean before = s >= match;
		int shift = before ? match : 0;							//	Đoạn so khớp bắt đầu tại E - shift
		int minLoop = (int) Math.min(Math.round(MIN_LOOP_SECONDS * rate), (end - s) / 2);
		int hi = before ? end : end - match;					//	E lớn nhất
		int lo = Math.max(s + minLoop, hi - (int) Math.round(SEARCH_SECONDS * rate));
		int factor = Math.max(1, (int) Math.round(rate / ANALYSIS_RATE));
		int w = match / factor;
		if (hi <= lo || w < 16) {
			return end;
		}

		float[] ds = downmix(data, frameSize, channels, end, factor);
		double[] energy = new double[ds.length + 1];
		for (int i = 0; i < ds.length; i++) {
			energy[i + 1] = energy[i] + (double) ds[i] * ds[i];
		}

		int refD = (s - shift) / factor;
		int loD = (lo - shift + factor - 1) / factor;
		int hiD = Math.min((hi - shift) / factor, ds.length - w);
		double refEnergy = energy[refD + w] - energy[refD];
		if (refEnergy <= 0 || hiD < loD) {
			return end;
		}

		//	Bước thô: tương quan chuẩn hóa trên tín hiệu mono đã giảm tần số
		int bestD = -1;
		double bestScore = Double.NEGATIVE_INFINITY;
		for (int cd = loD; cd <= hiD; cd++) {
			double candEnergy = energy[cd + w] - energy[cd];
			if (candEnergy <= 0) {
				continue;
			}
			double dot = 0;
			for (int k = 0; k < w; k++) {
				dot += ds[refD + k] * ds[cd + k];
			}
			double score = dot / Math.sqrt(refEnergy * candEnergy);
			score -= LENGTH_BIAS * (hiD - cd) / (double) (hiD - loD + 1);
			if (score > bestScore) {
				bestScore = score;
				bestD = cd;
			}
		}
		if (bestD < 0) {
			return end;
		}

		//	Bước tinh: dò từng frame ở tần số gốc quanh kết quả thô
		int r = Math.min(match, REFINE_FRAMES);
		float[] ref = new float[r];
		double refE = 0;
		for (int k = 0; k < r; k++) {
			ref[k] = monoAt(data, (s - shift + k) * frameSize, channels);
			refE += ref[k] * ref[k];
		}
		int center = bestD * factor;
		int bestStart = Math.max(lo - shift, Math.min(hi - shift, center));
		double bestFine = Double.NEGATIVE_INFINITY;
		for (int start = Math.max(lo - shift, center - factor); start <= Math.min(hi - shift, center + factor); start++) {
			double dot = 0;
			double candE = 0;
			for (int k = 0; k < r; k++) {
				float b = monoAt(data, (start + k) * frameSize, channels);
				dot += ref[k] * b;
				candE += b * b;
			}
			if (refE <= 0 || candE <= 0) {
				continue;
			}
			double score = dot / Math.sqrt(refE * candE);
			if (score > bestFine) {
				bestFine = score;
				bestStart = start;
			}
		}
		return bestStart + shift;
	}

	//	Gộp các kênh thành mono và lấy trung bình mỗi `factor` frame (giảm tần số để tìm nhanh)
	private static float[] downmix(byte[] data, int frameSize, int channels, int frames, int factor) {
		int n = frames / factor;
		float[] out = new float[n];
		for (int j = 0; j < n; j++) {
			double sum = 0;
			int base = j * factor;
			for (int k = 0; k < factor; k++) {
				sum += monoAt(data, (base + k) * frameSize, channels);
			}
			out[j] = (float) (sum / factor);
		}
		return out;
	}

	private static float monoAt(byte[] data, int offset, int channels) {
		int sum = 0;
		for (int c = 0; c < channels; c++) {
			sum += readSample(data, offset + c * 2);
		}
		return (float) sum / channels;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Crossfade																										*/

	/**
	 * Chế độ "trước S": thay `fade` frame cuối bằng: đuôi nhỏ dần + đoạn ngay trước S (to dần).
	 * Frame cuối sau khi trộn ≈ frame S - 1 nên nhảy về S là liền mạch.
	 */
	private static void blendTail(byte[] data, byte[] body, int frameSize, int channels,
								  int first, int s, int e, int fade) {
		for (int i = 0; i < fade; i++) {
			double t = (i + 0.5) / fade;
			double gainOut = Math.cos(t * Math.PI / 2);
			double gainIn = Math.sin(t * Math.PI / 2);
			for (int c = 0; c < channels; c++) {
				int tail = (e - fade + i) * frameSize + c * 2;
				int pre = (s - fade + i) * frameSize + c * 2;
				int dst = (e - fade + i - first) * frameSize + c * 2;
				double mixed = readSample(data, tail) * gainOut + readSample(data, pre) * gainIn;
				writeSample(body, dst, clamp(mixed));
			}
		}
	}

	/**
	 * Chế độ "sau E": thay `fade` frame đầu vòng lặp bằng: nhạc đáng lẽ phát tiếp sau E (nhỏ dần) + chính đoạn
	 * đầu (to dần). Frame đầu vòng lặp ≈ frame E nên nối từ E - 1 là liền mạch.
	 */
	private static void blendHead(byte[] data, byte[] body, int frameSize, int channels,
								  int first, int s, int e, int fade) {
		for (int i = 0; i < fade; i++) {
			double t = (i + 0.5) / fade;
			double gainOut = Math.cos(t * Math.PI / 2);
			double gainIn = Math.sin(t * Math.PI / 2);
			for (int c = 0; c < channels; c++) {
				int continued = (e + i) * frameSize + c * 2;
				int head = (s + i) * frameSize + c * 2;
				int dst = (s - first + i) * frameSize + c * 2;
				double mixed = readSample(data, continued) * gainOut + readSample(data, head) * gainIn;
				writeSample(body, dst, clamp(mixed));
			}
		}
	}

	private static int clamp(double v) {
		return (int) Math.max(-32768, Math.min(32767, Math.round(v)));
	}

	private static short readSample(byte[] d, int pos) {
		return (short) ((d[pos + 1] << 8) | (d[pos] & 0xFF));
	}

	private static void writeSample(byte[] d, int pos, int value) {
		d[pos] = (byte) value;
		d[pos + 1] = (byte) (value >> 8);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Silence detection																								*/

	private static int firstLoudFrame(byte[] data, int frameSize, int frames) {
		for (int frame = 0; frame < frames; frame++) {
			if (isLoud(data, frame * frameSize, frameSize)) {
				return frame;
			}
		}
		return frames - 1;
	}

	private static int lastLoudFrame(byte[] data, int frameSize, int frames) {
		for (int frame = frames - 1; frame >= 0; frame--) {
			if (isLoud(data, frame * frameSize, frameSize)) {
				return frame;
			}
		}
		return 0;
	}

	//	Một frame gồm mỗi kênh một mẫu 16-bit: chỉ cần một kênh to hơn ngưỡng là có tiếng
	private static boolean isLoud(byte[] data, int offset, int frameSize) {
		for (int i = 0; i + 1 < frameSize; i += 2) {
			if (Math.abs(readSample(data, offset + i)) > SILENCE_THRESHOLD) {
				return true;
			}
		}
		return false;
	}
}