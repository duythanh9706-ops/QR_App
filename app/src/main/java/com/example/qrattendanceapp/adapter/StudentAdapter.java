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
import com.example.qrattendanceapp.model.Student;

import java.util.Objects;

public final class StudentAdapter extends ListAdapter<Student, StudentAdapter.Holder> {
    public interface Listener {
        void onStudentClicked(Student student);
        void onStudentMenu(View anchor, Student student);
    }

    private static final DiffUtil.ItemCallback<Student> DIFF = new DiffUtil.ItemCallback<Student>() {
        @Override public boolean areItemsTheSame(@NonNull Student a, @NonNull Student b) {
            return a.getStudentCode().equals(b.getStudentCode());
        }
        @Override public boolean areContentsTheSame(@NonNull Student a, @NonNull Student b) {
            return Objects.equals(a.getFullName(), b.getFullName())
                    && Objects.equals(a.getClassCode(), b.getClassCode());
        }
    };

    private final Listener listener;

    public StudentAdapter(Listener listener) {
        super(new AsyncDifferConfig.Builder<>(DIFF)
                .setBackgroundThreadExecutor(ManagementData.backgroundExecutor()).build());
        this.listener = listener;
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student, parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        Student item = getItem(position);
        holder.name.setText(item.getFullName());
        holder.code.setText(item.getStudentCode());
        holder.initials.setText(ManagementText.initials(item.getFullName()));
        holder.menu.setContentDescription(holder.itemView.getContext().getString(
                R.string.management_student_actions, item.getFullName()));
        holder.itemView.setOnClickListener(v -> listener.onStudentClicked(item));
        holder.menu.setOnClickListener(v -> listener.onStudentMenu(v, item));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView name, code, initials;
        final View menu;
        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.tv_student_name);
            code = view.findViewById(R.id.tv_student_code);
            initials = view.findViewById(R.id.tv_student_initial);
            menu = view.findViewById(R.id.btn_student_menu);
        }
    }
}
