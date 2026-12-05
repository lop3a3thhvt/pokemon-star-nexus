package com.gameplay.data.play.save.data;

import java.time.Instant;

public record SaveData(String id, String profileName, Instant createTime, Instant lastSaved) {
}
