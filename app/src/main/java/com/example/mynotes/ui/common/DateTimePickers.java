package com.example.mynotes.ui.common;

import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.function.Consumer;

/** Material date/time picker. MaterialDatePicker dùng mốc UTC 00:00 nên quy đổi qua ZoneOffset.UTC. */
public final class DateTimePickers {
    private static final String TAG_DATE = "date_picker";
    private static final String TAG_TIME = "time_picker";

    private DateTimePickers() {
    }

    public static void pickDate(Fragment fragment, String title, LocalDate initial, Consumer<LocalDate> onPicked) {
        long selection = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(title)
                .setSelection(selection)
                .build();
        picker.addOnPositiveButtonClickListener(value ->
                onPicked.accept(Instant.ofEpochMilli(value).atZone(ZoneOffset.UTC).toLocalDate()));
        picker.show(fragment.getChildFragmentManager(), TAG_DATE);
    }

    public static void pickTime(Fragment fragment, String title, LocalTime initial, Consumer<LocalTime> onPicked) {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(initial.getHour())
                .setMinute(initial.getMinute())
                .setTitleText(title)
                .build();
        picker.addOnPositiveButtonClickListener(v ->
                onPicked.accept(LocalTime.of(picker.getHour(), picker.getMinute())));
        picker.show(fragment.getChildFragmentManager(), TAG_TIME);
    }

    /**
     * Picker được hệ thống khôi phục sau khi xoay màn hình không còn listener → đóng lại
     * để không có nút "OK" vô tác dụng. Gọi trong onViewCreated.
     */
    public static void dismissStale(Fragment fragment) {
        FragmentManager fm = fragment.getChildFragmentManager();
        for (String tag : new String[]{TAG_DATE, TAG_TIME}) {
            Fragment f = fm.findFragmentByTag(tag);
            if (f instanceof DialogFragment) {
                ((DialogFragment) f).dismissAllowingStateLoss();
            }
        }
    }
}
