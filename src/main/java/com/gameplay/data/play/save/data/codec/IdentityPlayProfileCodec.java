package com.gameplay.data.play.save.data.codec;

import com.gameplay.data.play.PlayProfile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Properties;
import java.util.UUID;

public class IdentityPlayProfileCodec implements PlayProfileCodec {

	private static final String VERSION = "1";

	@Override
	public void write(PlayProfile playProfile, OutputStream outputStream) throws IOException {
		Properties properties = new Properties();
		properties.setProperty("version", VERSION);
		properties.setProperty("trainer_id", playProfile.getTrainerId().toString());
		properties.setProperty("profile_name", playProfile.getProfileName());
		properties.setProperty("create_time", playProfile.getCreateTime().toString());
		properties.store(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8), null);
	}

	@Override
	public PlayProfile read(InputStream inputStream) throws IOException {
		Properties properties = new Properties();
		properties.load(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
		try {
			return new PlayProfile(
					UUID.fromString(properties.getProperty("trainer_id")),
					properties.getProperty("profile_name"),
					Instant.parse(properties.getProperty("create_time")));
		} catch (RuntimeException e) {
			throw new IOException("Broken Save File.", e);
		}
	}
}
