package com.example.mynotes.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import com.example.mynotes.data.local.dao.EventDao;
import com.example.mynotes.data.local.dao.NoteDao;
import com.example.mynotes.data.local.dao.PlanDao;
import com.example.mynotes.data.local.dao.ReminderDao;
import com.example.mynotes.data.local.dao.SubjectDao;
import com.example.mynotes.data.local.dao.TaskDao;
import com.example.mynotes.data.local.entity.EventEntity;
import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.data.local.entity.PlanEntity;
import com.example.mynotes.data.local.entity.ReminderEntity;
import com.example.mynotes.data.local.entity.SubjectEntity;
import com.example.mynotes.data.local.entity.TaskEntity;

@Database(entities = {
        SubjectEntity.class,
        NoteEntity.class,
        PlanEntity.class,
        TaskEntity.class,
        EventEntity.class,
        ReminderEntity.class
}, version = AppDatabase.VERSION, exportSchema = false)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {
    public static final String NAME = "mynotes.db";
    /**
     * Phải lớn hơn 5 vì bản Kotlin trước đây dùng cùng tên file ở version 5 (xem {@link Migrations}).
     */
    public static final int VERSION = 6;

    public abstract SubjectDao subjectDao();

    public abstract NoteDao noteDao();

    public abstract PlanDao planDao();

    public abstract TaskDao taskDao();

    public abstract EventDao eventDao();

    public abstract ReminderDao reminderDao();

    public static AppDatabase create(Context context) {
        return builder(context, NAME).build();
    }

    /**
     * Cấu hình dùng chung (cả cho test migration):
     * <ul>
     *   <li>v1 (bản Java đầu) và v5 (bản Kotlin) có migration giữ dữ liệu;</li>
     *   <li>v2–v4 (bản Kotlin rất cũ, không còn schema để chuyển) được tạo lại CSDL rỗng thay vì crash;</li>
     *   <li>hạ phiên bản (cài bản cũ hơn đè lên) cũng tạo lại thay vì crash.</li>
     * </ul>
     */
    public static RoomDatabase.Builder<AppDatabase> builder(Context context, String name) {
        return Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, name)
                .addMigrations(Migrations.MIGRATION_1_6, Migrations.MIGRATION_5_6)
                .fallbackToDestructiveMigrationFrom(true, 2, 3, 4)
                .fallbackToDestructiveMigrationOnDowngrade(true);
    }
}
