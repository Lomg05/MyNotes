package com.example.mynotes.ui.common;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.example.mynotes.R;

import java.util.function.IntConsumer;

/** Bộ chọn màu dạng chấm tròn 40dp (vùng chạm 48dp) có mô tả cho trình đọc màn hình. */
public final class ColorSwatches {
    public static final int[] COLORS = {
            0xFF4355B9, 0xFF00897B, 0xFFE53935, 0xFFFB8C00, 0xFF8E24AA,
            0xFF43A047, 0xFF1E88E5, 0xFF6D4C41, 0xFFD81B60, 0xFF546E7A
    };
    public static final int DEFAULT = COLORS[0];

    private ColorSwatches() {
    }

    public static void bind(LinearLayout container, int selected, IntConsumer onSelected) {
        container.removeAllViews();
        Context c = container.getContext();
        String[] names = c.getResources().getStringArray(R.array.color_names);
        int size = dp(c, 40);
        int margin = dp(c, 4);
        int ring = ContextCompat.getColor(c, R.color.md_on_surface);
        for (int i = 0; i < COLORS.length; i++) {
            int color = COLORS[i];
            boolean isSelected = color == selected;
            View swatch = new View(c);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(margin, margin, margin, margin);
            swatch.setLayoutParams(lp);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(color);
            if (isSelected) {
                shape.setStroke(dp(c, 3), ring);
            }
            swatch.setBackground(shape);
            swatch.setSelected(isSelected);
            swatch.setFocusable(true);
            swatch.setClickable(true);
            swatch.setContentDescription(isSelected
                    ? c.getString(R.string.cd_color_selected, names[i])
                    : c.getString(R.string.cd_color, names[i]));
            swatch.setOnClickListener(v -> {
                onSelected.accept(color);
                bind(container, color, onSelected);
            });
            container.addView(swatch);
        }
    }

    public static int dp(Context c, int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                c.getResources().getDisplayMetrics()));
    }
}
