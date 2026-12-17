package com.example.qrattendanceapp.management;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.StringRes;

import com.example.qrattendanceapp.R;
import com.example.qrattendanceapp.database.DatabaseHelper;
import com.example.qrattendanceapp.model.ClassModel;
import com.example.qrattendanceapp.model.Student;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Serial background access through the existing DatabaseHelper; no schema changes. */
public final class ManagementData {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final Executor TRACKED_IO = command -> {
        PENDING.incrementAndGet();
        IO.execute(() -> {
            try { command.run(); }
            finally { MAIN.post(PENDING::decrementAndGet); }
        });
    };

    private ManagementData() { }

    public interface Work<T> { T run(DatabaseHelper db) throws Exception; }
    public interface Result<T> {
        void onSuccess(T value);
        void onError(Exception error);
    }

    public static Executor backgroundExecutor() { return TRACKED_IO; }
    public static boolean isIdle() { return PENDING.get() == 0; }

    public static <T> void run(Context context, Work<T> work, Result<T> result) {
        Context application = context.getApplicationContext();
        TRACKED_IO.execute(() -> {
            DatabaseHelper db = new DatabaseHelper(application);
            try {
                T value = work.run(db);
                MAIN.post(() -> result.onSuccess(value));
            } catch (Exception error) {
                MAIN.post(() -> result.onError(error));
            } finally {
                db.close();
            }
        });
    }

    public static final class Failure extends Exception {
        @StringRes public final int message;
        public Failure(@StringRes int message) { this.message = message; }
    }

    public static final class ClassRow {
        public final ClassModel value;
        public final int studentCount;
        public ClassRow(ClassModel value, int count) {
            this.value = value;
            this.studentCount = count;
        }
    }

    public static final class ClassSnapshot {
        public final List<ClassRow> rows;
        public final int totalStudents;
        private ClassSnapshot(List<ClassRow> rows, int totalStudents) {
            this.rows = rows;
            this.totalStudents = totalStudents;
        }
    }

    public static final class StudentSnapshot {
        public final ClassModel classroom;
        public final List<Student> students;
        private StudentSnapshot(ClassModel classroom, List<Student> students) {
            this.classroom = classroom;
            this.students = students;
        }
    }

    public static ClassSnapshot loadClasses(DatabaseHelper db) {
        List<ClassRow> rows = new ArrayList<>();
        int total = 0;
        for (ClassModel item : db.getAllClasses()) {
            int count = db.getStudentsByClass(item.getClassCode()).size();
            rows.add(new ClassRow(item, count));
            total += count;
        }
        return new ClassSnapshot(rows, total);
    }

    public static ClassModel findClass(DatabaseHelper db, String code) {
        for (ClassModel item : db.getAllClasses()) {
            if (item.getClassCode().equals(code)) return item;
        }
        return null;
    }

    public static StudentSnapshot loadStudents(DatabaseHelper db, String classCode) {
        return new StudentSnapshot(findClass(db, classCode), db.getStudentsByClass(classCode));
    }

    public static void saveClass(DatabaseHelper db, ClassModel item, boolean editing)
            throws Failure {
        if (editing) {
            if (!db.updateClass(item)) throw new Failure(R.string.management_class_missing);
        } else {
            for (ClassModel existing : db.getAllClasses()) {
                if (ManagementText.code(existing.getClassCode()).equals(item.getClassCode())) {
                    throw new Failure(R.string.management_duplicate_class);
                }
            }
            if (!db.addClass(item)) throw new Failure(R.string.management_save_failed);
        }
    }

    public static void saveStudent(DatabaseHelper db, Student item, boolean editing)
            throws Failure {
        if (findClass(db, item.getClassCode()) == null) {
            throw new Failure(R.string.management_class_missing);
        }
        if (editing) {
            Student existing = db.getStudentByCode(item.getStudentCode());
            if (existing == null || !existing.getClassCode().equals(item.getClassCode())
                    || !db.updateStudent(item)) {
                throw new Failure(R.string.management_student_missing);
            }
        } else {
            // MSSV is a global primary key, including students in another class.
            for (ClassModel classroom : db.getAllClasses()) {
                for (Student existing : db.getStudentsByClass(classroom.getClassCode())) {
                    if (ManagementText.code(existing.getStudentCode()).equals(item.getStudentCode())) {
                        throw new Failure(R.string.management_duplicate_student);
                    }
                }
            }
            if (!db.addStudent(item)) throw new Failure(R.string.management_save_failed);
        }
    }
}
