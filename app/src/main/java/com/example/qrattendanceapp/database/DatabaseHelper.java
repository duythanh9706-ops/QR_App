package com.example.qrattendanceapp.database; // <-- Dòng 1 đã sửa

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.qrattendanceapp.auth.PasswordHasher;
import com.example.qrattendanceapp.model.Attendance; // <-- Dòng 2 đã sửa
import com.example.qrattendanceapp.model.ClassModel; // <-- Dòng 3 đã sửa
import com.example.qrattendanceapp.model.Session;    // <-- Dòng 4 đã sửa
import com.example.qrattendanceapp.model.Student;    // <-- Dòng 5 đã sửa

import java.security.MessageDigest;
import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "qr_attendance.db";
    private static final int DATABASE_VERSION = 2;

    public static final String TABLE_CLASSES = "classes";
    public static final String TABLE_STUDENTS = "students";
    public static final String TABLE_SESSIONS = "sessions";
    public static final String TABLE_ATTENDANCE = "attendance";
    private static final String TABLE_USERS = "users";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. Bảng Lớp học
        db.execSQL("CREATE TABLE " + TABLE_CLASSES + " (" +
                "class_code TEXT PRIMARY KEY, " +
                "class_name TEXT NOT NULL, " +
                "semester TEXT)");

        // 2. Bảng Sinh viên
        db.execSQL("CREATE TABLE " + TABLE_STUDENTS + " (" +
                "student_code TEXT PRIMARY KEY, " +
                "full_name TEXT NOT NULL, " +
                "class_code TEXT NOT NULL, " +
                "FOREIGN KEY(class_code) REFERENCES " + TABLE_CLASSES + "(class_code) ON DELETE CASCADE)");

        // 3. Bảng Buổi học
        db.execSQL("CREATE TABLE " + TABLE_SESSIONS + " (" +
                "session_code TEXT PRIMARY KEY, " +
                "class_code TEXT NOT NULL, " +
                "session_date TEXT NOT NULL, " +
                "note TEXT, " +
                "FOREIGN KEY(class_code) REFERENCES " + TABLE_CLASSES + "(class_code) ON DELETE CASCADE)");

        // 4. Bảng Điểm danh (chống trùng 1 SV trong cùng 1 buổi bằng UNIQUE)
        db.execSQL("CREATE TABLE " + TABLE_ATTENDANCE + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "session_code TEXT NOT NULL, " +
                "student_code TEXT NOT NULL, " +
                "student_name TEXT NOT NULL, " +
                "check_in_time TEXT NOT NULL, " +
                "status TEXT NOT NULL, " +
                "UNIQUE(session_code, student_code), " +
                "FOREIGN KEY(session_code) REFERENCES " + TABLE_SESSIONS + "(session_code) ON DELETE CASCADE, " +
                "FOREIGN KEY(student_code) REFERENCES " + TABLE_STUDENTS + "(student_code) ON DELETE CASCADE)");

        createUsersTable(db);
    }

    public long registerUser(String username, byte[] passwordHash, byte[] passwordSalt) {
        ContentValues values = new ContentValues();
        values.put("username", username);
        values.put("password_hash", passwordHash);
        values.put("password_salt", passwordSalt);

        SQLiteDatabase db = getWritableDatabase();
        return db.insertWithOnConflict(
                TABLE_USERS,
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
        );
    }

    public long authenticateUser(String username, String password) {
        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{"id", "password_hash", "password_salt"},
                "username = ?",
                new String[]{username},
                null, null, null
        )) {
            if (!cursor.moveToFirst()) {
                return -1;
            }

            long userId = cursor.getLong(0);
            byte[] savedHash = cursor.getBlob(1);
            byte[] savedSalt = cursor.getBlob(2);
            byte[] enteredHash = PasswordHasher.hash(password, savedSalt);

            return MessageDigest.isEqual(savedHash, enteredHash) ? userId : -1;
        }
    }

    public boolean userExists(long userId) {
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_USERS, new String[]{"id"}, "id = ?",
                new String[]{String.valueOf(userId)},
                null, null, null, "1")) {
            return cursor.moveToFirst();
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            createUsersTable(db);
        }
    }

    private void createUsersTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " (" +
                "id INTEGER PRIMARY KEY, " +
                "username TEXT NOT NULL UNIQUE, " +
                "password_hash BLOB NOT NULL, " +
                "password_salt BLOB NOT NULL)");
    }

    // ==================== 1. CRUD LỚP HỌC ====================

    public boolean addClass(ClassModel c) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("class_code", c.getClassCode());
        cv.put("class_name", c.getClassName());
        cv.put("semester", c.getSemester());
        return db.insert(TABLE_CLASSES, null, cv) != -1;
    }

    public ArrayList<ClassModel> getAllClasses() {
        ArrayList<ClassModel> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_CLASSES + " ORDER BY class_code ASC", null);
        if (cursor.moveToFirst()) {
            do {
                list.add(new ClassModel(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2)));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public boolean updateClass(ClassModel c) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("class_name", c.getClassName());
        cv.put("semester", c.getSemester());
        return db.update(TABLE_CLASSES, cv, "class_code = ?", new String[]{c.getClassCode()}) > 0;
    }

    public boolean deleteClass(String classCode) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_CLASSES, "class_code = ?", new String[]{classCode}) > 0;
    }

    // ==================== 2. CRUD SINH VIÊN ====================

    public boolean addStudent(Student s) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("student_code", s.getStudentCode());
        cv.put("full_name", s.getFullName());
        cv.put("class_code", s.getClassCode());
        return db.insert(TABLE_STUDENTS, null, cv) != -1;
    }

    public ArrayList<Student> getStudentsByClass(String classCode) {
        ArrayList<Student> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_STUDENTS + " WHERE class_code = ? ORDER BY student_code ASC",
                new String[]{classCode});
        if (cursor.moveToFirst()) {
            do {
                list.add(new Student(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2)));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public Student getStudentByCode(String studentCode) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_STUDENTS + " WHERE student_code = ?",
                new String[]{studentCode});
        Student student = null;
        if (cursor.moveToFirst()) {
            student = new Student(cursor.getString(0), cursor.getString(1), cursor.getString(2));
        }
        cursor.close();
        return student;
    }

    public boolean updateStudent(Student s) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("full_name", s.getFullName());
        cv.put("class_code", s.getClassCode());
        return db.update(TABLE_STUDENTS, cv, "student_code = ?", new String[]{s.getStudentCode()}) > 0;
    }

    public boolean deleteStudent(String studentCode) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_STUDENTS, "student_code = ?", new String[]{studentCode}) > 0;
    }

    // ==================== 3. CRUD BUỔI HỌC ====================

    public boolean addSession(Session session) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("session_code", session.getSessionCode());
        cv.put("class_code", session.getClassCode());
        cv.put("session_date", session.getSessionDate());
        cv.put("note", session.getNote());
        return db.insert(TABLE_SESSIONS, null, cv) != -1;
    }

    public ArrayList<Session> getSessionsByClass(String classCode) {
        ArrayList<Session> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_SESSIONS + " WHERE class_code = ? ORDER BY session_date DESC",
                new String[]{classCode});
        if (cursor.moveToFirst()) {
            do {
                list.add(new Session(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3)));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    // ==================== 4. ĐIỂM DANH & THỐNG KÊ ====================

    public boolean hasAttended(String sessionCode, String studentCode) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id FROM " + TABLE_ATTENDANCE + " WHERE session_code = ? AND student_code = ?",
                new String[]{sessionCode, studentCode});
        boolean exists = cursor.moveToFirst();
        cursor.close();
        return exists;
    }

    public boolean markAttendance(Attendance att) {
        if (hasAttended(att.getSessionCode(), att.getStudentCode())) {
            return false;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("session_code", att.getSessionCode());
        cv.put("student_code", att.getStudentCode());
        cv.put("student_name", att.getStudentName());
        cv.put("check_in_time", att.getCheckInTime());
        cv.put("status", att.getStatus());
        return db.insert(TABLE_ATTENDANCE, null, cv) != -1;
    }

    public ArrayList<Attendance> getAttendanceBySession(String sessionCode) {
        ArrayList<Attendance> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_ATTENDANCE + " WHERE session_code = ? ORDER BY check_in_time DESC",
                new String[]{sessionCode});
        if (cursor.moveToFirst()) {
            do {
                list.add(new Attendance(
                        cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getString(5)));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public boolean updateAttendanceStatus(int attendanceId, String newStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", newStatus);
        return db.update(TABLE_ATTENDANCE, cv, "id = ?", new String[]{String.valueOf(attendanceId)}) > 0;
    }

    public int countPresentBySession(String sessionCode) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_ATTENDANCE + " WHERE session_code = ? AND status = ?",
                new String[]{sessionCode, "Có mặt"});
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }
}