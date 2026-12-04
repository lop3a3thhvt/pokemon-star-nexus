package com.gameplay.data.play.save;

import java.time.Instant;

public record SaveData(String id, String profileName, Instant createTime, Instant lastSaved) {
}
