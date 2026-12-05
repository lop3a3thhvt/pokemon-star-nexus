package com.gameplay.data.play.save.data.repository;

import com.gameplay.data.play.PlayProfile;
import com.gameplay.data.play.save.data.SaveData;
import com.gameplay.data.play.save.data.codec.PlayProfileCodec;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.*;
import java.util.stream.Stream;

public class SaveFileRepository implements SaveRepository {

	/*------------------------------------------------------------------------------------------------------------------
	.  Constants																										*/

	private static final String DATA_EXT = ".sav";
	private static final String META_EXT = ".meta";

	/*------------------------------------------------------------------------------------------------------------------
	.  Fields																											*/

	private final Path directory;
	private final PlayProfileCodec codec;

	/*------------------------------------------------------------------------------------------------------------------
	.  Constructor																										*/

	public SaveFileRepository(Path directory, PlayProfileCodec codec) {
		this.directory = directory;
		this.codec = codec;
	}

	public static SaveFileRepository atDefaultLocation(PlayProfileCodec codec) {
		return new SaveFileRepository(Path.of(System.getProperty("user.home"), ".pokemon-star-nexus", "saves"), codec);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Save and Load																									*/

	@Override
	public List<SaveData> saveDataList() {
		if (!Files.isDirectory(directory)) {
			return List.of();
		}

		List<SaveData> saveDataList = new ArrayList<>();

		try (Stream<Path> files = Files.list(directory)) {
			for (Path meta : files.filter(p -> p.getFileName().toString().endsWith(META_EXT)).toList()) {
				readSlot(meta).ifPresent(saveDataList::add);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}

		saveDataList.sort(Comparator.comparing(SaveData::lastSaved).reversed());

		return saveDataList;
	}

	@Override
	public PlayProfile load(SaveData saveData) {
		try (InputStream inputStream = Files.newInputStream(dataPath(saveData.id()))) {
			return codec.read(inputStream);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public SaveData save(PlayProfile playProfile) {
		String id = playProfile.getTrainerId().toString();
		SaveData saveData = new SaveData(id, playProfile.getProfileName(), playProfile.getCreateTime(), Instant.now());
		try {
			Files.createDirectories(directory);
			writeAtomically(dataPath(id), out -> codec.write(playProfile, out));
			writeAtomically(metaPath(id), out -> writeMeta(saveData, out));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return saveData;
	}

	@Override
	public void delete(SaveData saveData) {
		try {
			Files.deleteIfExists(dataPath(saveData.id()));
			Files.deleteIfExists(metaPath(saveData.id()));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Helpers																											*/

	private interface Writer {
		void write(OutputStream outputStream) throws IOException;
	}

	private static void writeAtomically(Path target, Writer writer) throws IOException {
		Path temp = target.resolveSibling(target.getFileName() + ".tmp");
		try (OutputStream out = Files.newOutputStream(temp)) {
			writer.write(out);
		}
		try {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private static void writeMeta(SaveData data, OutputStream out) throws IOException {
		Properties props = new Properties();
		props.setProperty("profile_name", data.profileName());
		props.setProperty("create_time", data.createTime().toString());
		props.setProperty("last_saved", data.lastSaved().toString());
		props.store(new OutputStreamWriter(out, StandardCharsets.UTF_8), null);
	}

	private Optional<SaveData> readSlot(Path meta) {
		String fileName = meta.getFileName().toString();
		String id = fileName.substring(0, fileName.length() - META_EXT.length());
		if (!Files.exists(dataPath(id))) {
			return Optional.empty();
		}

		try (InputStream in = Files.newInputStream(meta)) {
			Properties props = new Properties();
			props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
			return Optional.of(new SaveData(id, props.getProperty("profile_name"),
					Instant.parse(props.getProperty("create_time")), Instant.parse(props.getProperty("last_saved"))));
		} catch (IOException | RuntimeException e) {
			return Optional.empty();
		}
	}

	private Path dataPath(String id) {
		return directory.resolve(id + DATA_EXT);
	}

	private Path metaPath(String id) {
		return directory.resolve(id + META_EXT);
	}
}
