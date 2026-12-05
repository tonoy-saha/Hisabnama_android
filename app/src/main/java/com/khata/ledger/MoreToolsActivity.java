package com.khata.ledger;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class MoreToolsActivity extends AppCompatActivity {

    private Button tabNotepad, tabChecklist, tabTimer, tabCalculator;
    private LinearLayout toolNotepad, toolChecklist, toolTimer, toolCalculator;

    // 1. Notepad
    private EditText etNoteTitle, etNoteContent;
    private Button btnAddNote;
    private RecyclerView rvNotes;
    private NotesAdapter notesAdapter;

    // 2. Checklist
    private EditText etTodoText;
    private Button btnAddTodo;
    private RecyclerView rvTodos;
    private TodosAdapter todosAdapter;

    // 3. Timer
    private TextView tvTimerDisplay;
    private EditText etTimerMinutes, etTimerSeconds;
    private Button btnTimerStart, btnTimerPause, btnTimerReset;

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private long timerSeconds = 0;
    private boolean timerRunning = false;
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (timerRunning) {
                if (isCountdown && timerSeconds > 0) {
                    timerSeconds--;
                    if (timerSeconds == 0) {
                        timerRunning = false;
                        Util.toast(MoreToolsActivity.this, "Timer finished!");
                    }
                } else if (!isCountdown) {
                    timerSeconds++;
                }
                updateTimerDisplay();
                if (timerRunning) {
                    timerHandler.postDelayed(this, 1000);
                }
            }
        }
    };
    private boolean isCountdown = false;

    // 4. Calculator
    private TextView tvCalcDisplay, tvCalcExpr;
    private String calcExpression = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_more_tools);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        tabNotepad = findViewById(R.id.tabNotepad);
        tabChecklist = findViewById(R.id.tabChecklist);
        tabTimer = findViewById(R.id.tabTimer);
        tabCalculator = findViewById(R.id.tabCalculator);

        toolNotepad = findViewById(R.id.toolNotepad);
        toolChecklist = findViewById(R.id.toolChecklist);
        toolTimer = findViewById(R.id.toolTimer);
        toolCalculator = findViewById(R.id.toolCalculator);

        tabNotepad.setOnClickListener(v -> selectTool(0));
        tabChecklist.setOnClickListener(v -> selectTool(1));
        tabTimer.setOnClickListener(v -> selectTool(2));
        tabCalculator.setOnClickListener(v -> selectTool(3));

        initNotepad();
        initChecklist();
        initTimer();
        initCalculator();

        selectTool(0);
    }

    private void selectTool(int tool) {
        toolNotepad.setVisibility(tool == 0 ? View.VISIBLE : View.GONE);
        toolChecklist.setVisibility(tool == 1 ? View.VISIBLE : View.GONE);
        toolTimer.setVisibility(tool == 2 ? View.VISIBLE : View.GONE);
        toolCalculator.setVisibility(tool == 3 ? View.VISIBLE : View.GONE);

        styleTab(tabNotepad, tool == 0);
        styleTab(tabChecklist, tool == 1);
        styleTab(tabTimer, tool == 2);
        styleTab(tabCalculator, tool == 3);
    }

    private void styleTab(Button b, boolean active) {
        int brandColor = ContextCompat.getColor(this, R.color.brandBlue);
        int ghostColor = ContextCompat.getColor(this, R.color.surfaceAlt);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(active ? brandColor : ghostColor));
        b.setTextColor(active ? ContextCompat.getColor(this, R.color.white) : ContextCompat.getColor(this, R.color.textPrimary));
    }

    // ---------- NOTEPAD ----------
    private void initNotepad() {
        etNoteTitle = findViewById(R.id.etNoteTitle);
        etNoteContent = findViewById(R.id.etNoteContent);
        btnAddNote = findViewById(R.id.btnAddNote);
        rvNotes = findViewById(R.id.rvNotes);

        notesAdapter = new NotesAdapter(DataStore.get().notes, note -> {
            DataStore.get().notes.remove(note);
            DataStore.get().trackDeleteNote(note.getId());
            DataStore.get().save();
            notesAdapter.notifyDataSetChanged();
        });
        rvNotes.setAdapter(notesAdapter);
        rvNotes.setLayoutManager(new LinearLayoutManager(this));

        btnAddNote.setOnClickListener(v -> {
            String title = etNoteTitle.getText().toString().trim();
            String content = etNoteContent.getText().toString().trim();
            if (title.isEmpty() && content.isEmpty()) {
                Util.toast(this, "Please enter some note text");
                return;
            }
            if (title.isEmpty()) title = "Note (" + Util.today() + ")";
            NoteItem item = new NoteItem(title, content);
            DataStore.get().notes.add(0, item);
            DataStore.get().save();
            notesAdapter.notifyDataSetChanged();
            etNoteTitle.setText("");
            etNoteContent.setText("");
            Util.toast(this, "Note saved!");
        });
    }

    // ---------- CHECKLIST ----------
    private void initChecklist() {
        etTodoText = findViewById(R.id.etTodoText);
        btnAddTodo = findViewById(R.id.btnAddTodo);
        rvTodos = findViewById(R.id.rvTodos);

        todosAdapter = new TodosAdapter(DataStore.get().todos, new TodosAdapter.Listener() {
            @Override
            public void onToggle(TodoItem todo) {
                DataStore.get().save();
            }

            @Override
            public void onDelete(TodoItem todo) {
                DataStore.get().todos.remove(todo);
                DataStore.get().trackDeleteTodo(todo.getId());
                DataStore.get().save();
                todosAdapter.notifyDataSetChanged();
            }
        });
        rvTodos.setAdapter(todosAdapter);
        rvTodos.setLayoutManager(new LinearLayoutManager(this));

        btnAddTodo.setOnClickListener(v -> {
            String text = etTodoText.getText().toString().trim();
            if (text.isEmpty()) {
                Util.toast(this, "Please enter a task item");
                return;
            }
            TodoItem item = new TodoItem(text);
            DataStore.get().todos.add(item);
            DataStore.get().save();
            todosAdapter.notifyDataSetChanged();
            etTodoText.setText("");
        });
    }

    // ---------- TIMER ----------
    private void initTimer() {
        tvTimerDisplay = findViewById(R.id.tvTimerDisplay);
        etTimerMinutes = findViewById(R.id.etTimerMinutes);
        etTimerSeconds = findViewById(R.id.etTimerSeconds);
        btnTimerStart = findViewById(R.id.btnTimerStart);
        btnTimerPause = findViewById(R.id.btnTimerPause);
        btnTimerReset = findViewById(R.id.btnTimerReset);

        btnTimerStart.setOnClickListener(v -> {
            if (!timerRunning) {
                double min = Util.parse(etTimerMinutes);
                double sec = Util.parse(etTimerSeconds);
                if (min > 0 || sec > 0) {
                    if (timerSeconds == 0) {
                        timerSeconds = (long) (min * 60 + sec);
                        isCountdown = true;
                    }
                } else {
                    isCountdown = false;
                }
                timerRunning = true;
                timerHandler.post(timerRunnable);
            }
        });

        btnTimerPause.setOnClickListener(v -> timerRunning = false);

        btnTimerReset.setOnClickListener(v -> {
            timerRunning = false;
            timerSeconds = 0;
            isCountdown = false;
            updateTimerDisplay();
        });

        updateTimerDisplay();
    }

    private void updateTimerDisplay() {
        long hrs = timerSeconds / 3600;
        long mins = (timerSeconds % 3600) / 60;
        long secs = timerSeconds % 60;
        tvTimerDisplay.setText(String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs));
    }

    // ---------- CALCULATOR ----------
    private void initCalculator() {
        tvCalcDisplay = findViewById(R.id.tvCalcDisplay);
        tvCalcExpr = findViewById(R.id.tvCalcExpr);

        int[] numBtns = {
                R.id.btnCalc0, R.id.btnCalc1, R.id.btnCalc2, R.id.btnCalc3, R.id.btnCalc4,
                R.id.btnCalc5, R.id.btnCalc6, R.id.btnCalc7, R.id.btnCalc8, R.id.btnCalc9
        };

        for (int i = 0; i < numBtns.length; i++) {
            final int digit = i;
            findViewById(numBtns[i]).setOnClickListener(v -> appendCalc(String.valueOf(digit)));
        }

        findViewById(R.id.btnCalcDot).setOnClickListener(v -> appendCalc("."));
        findViewById(R.id.btnCalcAdd).setOnClickListener(v -> appendCalc("+"));
        findViewById(R.id.btnCalcSub).setOnClickListener(v -> appendCalc("-"));
        findViewById(R.id.btnCalcMul).setOnClickListener(v -> appendCalc("×"));
        findViewById(R.id.btnCalcDiv).setOnClickListener(v -> appendCalc("÷"));
        findViewById(R.id.btnCalcBracketOpen).setOnClickListener(v -> appendCalc("("));
        findViewById(R.id.btnCalcBracketClose).setOnClickListener(v -> appendCalc(")"));
        findViewById(R.id.btnCalcPercent).setOnClickListener(v -> appendCalc("%"));

        findViewById(R.id.btnCalcC).setOnClickListener(v -> {
            calcExpression = "";
            tvCalcExpr.setText("");
            tvCalcDisplay.setText("0");
        });

        findViewById(R.id.btnCalcEquals).setOnClickListener(v -> evalCalc());
    }

    private void appendCalc(String str) {
        calcExpression += str;
        tvCalcExpr.setText(calcExpression);
    }

    private void evalCalc() {
        if (calcExpression.isEmpty()) return;
        try {
            String expr = calcExpression.replace("×", "*").replace("÷", "/");
            double result = evalSimple(expr);
            tvCalcDisplay.setText(Util.fmt(result));
        } catch (Exception e) {
            tvCalcDisplay.setText("Error");
        }
    }

    private double evalSimple(String str) {
        // Quick arithmetic evaluation helper
        return new Object() {
            int pos = -1, ch;

            void nextChar() {
                ch = (++pos < str.length()) ? str.charAt(pos) : -1;
            }

            boolean eat(int charToEat) {
                while (ch == ' ') nextChar();
                if (ch == charToEat) {
                    nextChar();
                    return true;
                }
                return false;
            }

            double parse() {
                nextChar();
                double x = parseExpression();
                if (pos < str.length()) throw new RuntimeException("Unexpected: " + (char) ch);
                return x;
            }

            double parseExpression() {
                double x = parseTerm();
                for (; ; ) {
                    if (eat('+')) x += parseTerm();
                    else if (eat('-')) x -= parseTerm();
                    else return x;
                }
            }

            double parseTerm() {
                double x = parseFactor();
                for (; ; ) {
                    if (eat('*')) x *= parseFactor();
                    else if (eat('/')) x /= parseFactor();
                    else if (eat('%')) x = x / 100.0;
                    else return x;
                }
            }

            double parseFactor() {
                if (eat('+')) return parseFactor();
                if (eat('-')) return -parseFactor();

                double x;
                int startPos = this.pos;
                if (eat('(')) {
                    x = parseExpression();
                    eat(')');
                } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                    while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                    x = Double.parseDouble(str.substring(startPos, this.pos));
                } else {
                    throw new RuntimeException("Unexpected: " + (char) ch);
                }
                return x;
            }
        }.parse();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        timerHandler.removeCallbacks(timerRunnable);
    }

    // ---------- ADAPTERS ----------

    private static class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {
        interface Listener {
            void onDelete(NoteItem note);
        }

        private final List<NoteItem> list;
        private final Listener listener;

        NotesAdapter(List<NoteItem> list, Listener listener) {
            this.list = list;
            this.listener = listener;
        }

        @NonNull
        @Override
        public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);
            return new NoteViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
            NoteItem item = list.get(position);
            holder.tvTitle.setText(item.getTitle());
            holder.tvDate.setText(item.getDate());
            holder.tvContent.setText(item.getContent());
            holder.btnDelete.setOnClickListener(v -> listener.onDelete(item));
        }

        @Override
        public int getItemCount() {
            return list == null ? 0 : list.size();
        }

        static class NoteViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvDate, tvContent;
            ImageView btnDelete;

            NoteViewHolder(@NonNull View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tvTitle);
                tvDate = itemView.findViewById(R.id.tvDate);
                tvContent = itemView.findViewById(R.id.tvContent);
                btnDelete = itemView.findViewById(R.id.btnDelete);
            }
        }
    }

    private static class TodosAdapter extends RecyclerView.Adapter<TodosAdapter.TodoViewHolder> {
        interface Listener {
            void onToggle(TodoItem todo);

            void onDelete(TodoItem todo);
        }

        private final List<TodoItem> list;
        private final Listener listener;

        TodosAdapter(List<TodoItem> list, Listener listener) {
            this.list = list;
            this.listener = listener;
        }

        @NonNull
        @Override
        public TodoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_todo, parent, false);
            return new TodoViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull TodoViewHolder holder, int position) {
            TodoItem item = list.get(position);
            holder.tvText.setText(item.getText());
            holder.cbDone.setChecked(item.isDone());

            holder.cbDone.setOnCheckedChangeListener((buttonView, isChecked) -> {
                item.setDone(isChecked);
                listener.onToggle(item);
            });
            holder.btnDelete.setOnClickListener(v -> listener.onDelete(item));
        }

        @Override
        public int getItemCount() {
            return list == null ? 0 : list.size();
        }

        static class TodoViewHolder extends RecyclerView.ViewHolder {
            CheckBox cbDone;
            TextView tvText;
            ImageView btnDelete;

            TodoViewHolder(@NonNull View itemView) {
                super(itemView);
                cbDone = itemView.findViewById(R.id.cbDone);
                tvText = itemView.findViewById(R.id.tvText);
                btnDelete = itemView.findViewById(R.id.btnDelete);
            }
        }
    }
}
