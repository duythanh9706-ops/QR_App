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
import com.example.qrattendanceapp.management.ManagementData;
import com.example.qrattendanceapp.management.ManagementText;
import com.example.qrattendanceapp.model.ClassModel;

import java.util.Objects;

public final class ClassAdapter extends ListAdapter<ManagementData.ClassRow, ClassAdapter.Holder> {
    public interface Listener {
        void onClassClicked(ClassModel classroom);
        void onClassMenu(View anchor, ClassModel classroom);
    }

    private static final DiffUtil.ItemCallback<ManagementData.ClassRow> DIFF =
            new DiffUtil.ItemCallback<ManagementData.ClassRow>() {
                @Override public boolean areItemsTheSame(@NonNull ManagementData.ClassRow a,
                                                         @NonNull ManagementData.ClassRow b) {
                    return a.value.getClassCode().equals(b.value.getClassCode());
                }
                @Override public boolean areContentsTheSame(@NonNull ManagementData.ClassRow a,
                                                            @NonNull ManagementData.ClassRow b) {
                    return Objects.equals(a.value.getClassName(), b.value.getClassName())
                            && Objects.equals(a.value.getSemester(), b.value.getSemester())
                            && a.studentCount == b.studentCount;
                }
            };

    private final Listener listener;

    public ClassAdapter(Listener listener) {
        super(new AsyncDifferConfig.Builder<>(DIFF)
                .setBackgroundThreadExecutor(ManagementData.backgroundExecutor()).build());
        this.listener = listener;
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_class, parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        ManagementData.ClassRow row = getItem(position);
        ClassModel item = row.value;
        holder.code.setText(item.getClassCode());
        holder.name.setText(item.getClassName());
        holder.count.setText(holder.itemView.getContext().getString(
                R.string.management_students_count, row.studentCount));
        String semester = ManagementText.clean(item.getSemester());
        holder.semester.setText(semester.isEmpty()
                ? holder.itemView.getContext().getString(R.string.management_no_semester) : semester);
        holder.menu.setContentDescription(holder.itemView.getContext().getString(
                R.string.management_class_actions, item.getClassName()));
        holder.itemView.setOnClickListener(v -> listener.onClassClicked(item));
        holder.menu.setOnClickListener(v -> listener.onClassMenu(v, item));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView code, name, count, semester;
        final View menu;
        Holder(View view) {
            super(view);
            code = view.findViewById(R.id.tv_class_code);
            name = view.findViewById(R.id.tv_class_name);
            count = view.findViewById(R.id.tv_student_count);
            semester = view.findViewById(R.id.tv_semester);
            menu = view.findViewById(R.id.btn_class_menu);
        }
    }
}
