package com.example.mynotes.core;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Đồng hồ hệ thống luôn dùng múi giờ hiện tại của thiết bị (kể cả khi người dùng đổi múi giờ
 * lúc app đang chạy). Test thay bằng Clock.fixed(...).
 */
public final class DeviceClock extends Clock {

    @Override
    public ZoneId getZone() {
        return ZoneId.systemDefault();
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.system(zone);
    }

    @Override
    public Instant instant() {
        return Instant.ofEpochMilli(System.currentTimeMillis());
    }

    @Override
    public long millis() {
        return System.currentTimeMillis();
    }
}
