package com.example.qrattendanceapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.AsyncDifferConfig;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.qrattendanceapp.R;
import com.example.qrattendanceapp.attendance.AttendanceReport;
import com.example.qrattendanceapp.management.ManagementData;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.Objects;

public final class StatisticAdapter extends ListAdapter<AttendanceReport, StatisticAdapter.Holder> {
    public interface Listener { void open(AttendanceReport report); }
    private final Listener listener;
    private static final DiffUtil.ItemCallback<AttendanceReport> DIFF = new DiffUtil.ItemCallback<AttendanceReport>() {
        @Override public boolean areItemsTheSame(@NonNull AttendanceReport a, @NonNull AttendanceReport b) {
            return a.sessionCode.equals(b.sessionCode);
        }
        @Override public boolean areContentsTheSame(@NonNull AttendanceReport a, @NonNull AttendanceReport b) {
            return Objects.equals(a.date, b.date) && a.present == b.present && a.absent == b.absent;
        }
    };
    public StatisticAdapter(Listener listener) {
        super(new AsyncDifferConfig.Builder<>(DIFF).setBackgroundThreadExecutor(ManagementData.backgroundExecutor()).build());
        this.listener = listener;
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }
    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_statistic, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        AttendanceReport report = getItem(position);
        int rate = AttendanceReport.percent(report.present, report.rows.size());
        holder.name.setText(holder.itemView.getContext().getString(R.string.attendance_session_label,
                report.sessionCode, report.date));
        holder.summary.setText(holder.itemView.getContext().getString(R.string.attendance_session_summary,
                report.present, report.absent));
        holder.rate.setText(report.rows.isEmpty() ? holder.itemView.getContext().getString(R.string.ui_)
                : holder.itemView.getContext().getString(R.string.attendance_percent, rate));
        holder.progress.setProgressCompat(rate, false);
        holder.itemView.setOnClickListener(v -> listener.open(report));
    }
    static final class Holder extends RecyclerView.ViewHolder {
        final TextView name, summary, rate;
        final LinearProgressIndicator progress;
        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.tv_session_name);
            summary = view.findViewById(R.id.tv_session_summary);
            rate = view.findViewById(R.id.tv_session_rate);
            progress = view.findViewById(R.id.progress_session_rate);
        }
    }
}
