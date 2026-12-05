package com.gameplay.data.play.save.data.codec;

import com.gameplay.data.play.PlayProfile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public interface PlayProfileCodec {

	void write(PlayProfile playProfile, OutputStream outputStream) throws IOException;

	PlayProfile read(InputStream inputStream) throws IOException;
}
