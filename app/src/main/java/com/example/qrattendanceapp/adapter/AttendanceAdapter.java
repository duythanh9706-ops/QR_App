package com.example.qrattendanceapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.AsyncDifferConfig;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.qrattendanceapp.R;
import com.example.qrattendanceapp.attendance.AttendanceReport;
import com.example.qrattendanceapp.management.ManagementData;
import com.example.qrattendanceapp.management.ManagementText;

import java.util.Objects;

public final class AttendanceAdapter extends ListAdapter<AttendanceReport.Row, AttendanceAdapter.Holder> {
    public interface Listener { void edit(AttendanceReport.Row row); }
    private final Listener listener;
    private static final DiffUtil.ItemCallback<AttendanceReport.Row> DIFF = new DiffUtil.ItemCallback<AttendanceReport.Row>() {
        @Override public boolean areItemsTheSame(@NonNull AttendanceReport.Row a, @NonNull AttendanceReport.Row b) {
            return a.studentCode.equals(b.studentCode);
        }
        @Override public boolean areContentsTheSame(@NonNull AttendanceReport.Row a, @NonNull AttendanceReport.Row b) {
            return a.studentName.equals(b.studentName) && a.recordId == b.recordId
                    && Objects.equals(a.recordedStatus, b.recordedStatus) && Objects.equals(a.time, b.time);
        }
    };
    public AttendanceAdapter(Listener listener) {
        super(new AsyncDifferConfig.Builder<>(DIFF).setBackgroundThreadExecutor(ManagementData.backgroundExecutor()).build());
        this.listener = listener;
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }
    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_attendance, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        AttendanceReport.Row row = getItem(position);
        holder.name.setText(row.studentName);
        holder.code.setText(row.studentCode);
        holder.initial.setText(ManagementText.initials(row.studentName));
        holder.status.setText(row.present ? R.string.ui_co_mat
                : row.recordId == 0 ? R.string.attendance_absent_unrecorded : R.string.ui_vang);
        holder.status.setBackgroundResource(row.present ? R.drawable.ui_bg_success : R.drawable.ui_bg_neutral);
        holder.status.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
                row.present ? R.color.ui_success : R.color.ui_danger));
        holder.time.setText(ManagementText.clean(row.time).isEmpty()
                ? holder.itemView.getContext().getString(R.string.attendance_no_time) : row.time);
        holder.itemView.setOnClickListener(v -> listener.edit(row));
    }
    static final class Holder extends RecyclerView.ViewHolder {
        final TextView name, code, initial, status, time;
        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.tv_student_name);
            code = view.findViewById(R.id.tv_student_code);
            initial = view.findViewById(R.id.tv_student_initial);
            status = view.findViewById(R.id.tv_attendance_status);
            time = view.findViewById(R.id.tv_attendance_time);
        }
    }
}
