package com.example.tp8;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "SudokuPrefs";
    private static final String KEY_COMPLETED_GAMES = "completed_games";
    private static final String KEY_BEST_TIME_PREFIX = "best_time_";
    private static final int MAX_LIVES = 3;

    private GridLayout gridLayout;
    private TextView tvTimer;
    private TextView tvLives;
    private TextView tvCompletedGames;
    private TextView tvBestTime;
    private TextView tvGameStatus;
    private MaterialButton btnStart;
    private MaterialButton btnCancel;
    private MaterialButton btnLevel;

    private SudokuPuzzle.Level currentLevel = SudokuPuzzle.Level.EASY_4X4;
    private SudokuPuzzle currentPuzzle;
    private View[][] cellViews;
    private boolean[][] cellErrorState;
    private int remainingLives = MAX_LIVES;

    private CountDownTimer countDownTimer;
    private long totalTimeMillis;
    private long timeRemainingMillis;
    private boolean isGameRunning = false;

    private int completedGamesCount = 0;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        completedGamesCount = prefs.getInt(KEY_COMPLETED_GAMES, 0);

        initViews();
        setupListeners();
        updateStatsDisplay();

        // Initialize default puzzle & grid (in disabled state until Start is pressed)
        currentPuzzle = new SudokuPuzzle(currentLevel);
        buildGrid();
        setGridEnabled(false);
        tvGameStatus.setText(R.string.status_ready);
    }

    private void initViews() {
        gridLayout = findViewById(R.id.sudokuGridLayout);
        tvTimer = findViewById(R.id.tvTimer);
        tvLives = findViewById(R.id.tvLives);
        tvCompletedGames = findViewById(R.id.tvCompletedGames);
        tvBestTime = findViewById(R.id.tvBestTime);
        tvGameStatus = findViewById(R.id.tvGameStatus);
        btnStart = findViewById(R.id.btnStart);
        btnCancel = findViewById(R.id.btnCancel);
        btnLevel = findViewById(R.id.btnLevel);
    }

    private void setupListeners() {
        btnStart.setOnClickListener(v -> startGame());
        btnCancel.setOnClickListener(v -> cancelGame());
        btnLevel.setOnClickListener(v -> showLevelDialog());
    }

    private void buildGrid() {
        gridLayout.removeAllViews();

        int size = currentPuzzle.getSize();
        int blockRows = currentPuzzle.getLevel().getBlockRows();
        int blockCols = currentPuzzle.getLevel().getBlockCols();

        gridLayout.setRowCount(size);
        gridLayout.setColumnCount(size);

        cellViews = new View[size][size];
        cellErrorState = new boolean[size][size];

        int cellSizeDp = getCellSizeDp(size);
        int cellSizePx = dpToPx(cellSizeDp);
        int textSizeSp = getTextSizeSp(size);

        InputFilter lengthFilter = new InputFilter.LengthFilter(1);
        InputFilter digitFilter = (source, start, end, dest, dstart, dend) -> {
            for (int i = start; i < end; i++) {
                char c = source.charAt(i);
                if (c < '1' || c > (char) ('0' + size)) {
                    return "";
                }
            }
            return null;
        };

        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                final int row = r;
                final int col = c;

                GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                        GridLayout.spec(r),
                        GridLayout.spec(c)
                );
                params.width = cellSizePx;
                params.height = cellSizePx;

                // Add sub-grid / block borders by adding extra margin at block boundaries
                int marginTop = (r % blockRows == 0 && r > 0) ? dpToPx(5) : dpToPx(1);
                int marginLeft = (c % blockCols == 0 && c > 0) ? dpToPx(5) : dpToPx(1);
                int marginBottom = dpToPx(1);
                int marginRight = dpToPx(1);
                params.setMargins(marginLeft, marginTop, marginRight, marginBottom);

                if (currentPuzzle.isFixed(r, c)) {
                    // Part A: TextView for fixed numbers
                    TextView tv = new TextView(this);
                    tv.setLayoutParams(params);
                    tv.setGravity(Gravity.CENTER);
                    tv.setText(String.valueOf(currentPuzzle.getInitialValue(r, c)));
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp);
                    tv.setTypeface(null, Typeface.BOLD);
                    tv.setTextColor(getResources().getColor(R.color.fixed_text_color, getTheme()));
                    tv.setBackgroundResource(R.drawable.cell_fixed_bg);

                    cellViews[r][c] = tv;
                    gridLayout.addView(tv);
                } else {
                    // Part A: EditText for empty cells
                    EditText et = new EditText(this);
                    et.setLayoutParams(params);
                    et.setGravity(Gravity.CENTER);
                    et.setInputType(InputType.TYPE_CLASS_NUMBER);
                    et.setFilters(new InputFilter[]{lengthFilter, digitFilter});
                    et.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp);
                    et.setTextColor(getResources().getColor(R.color.editable_text_color, getTheme()));
                    et.setBackgroundResource(R.drawable.cell_editable_bg);
                    et.setPadding(0, 0, 0, 0);

                    // Part C: Highlight in red any incorrect number entered by the player
                    et.addTextChangedListener(new TextWatcher() {
                        @Override
                        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                        }

                        @Override
                        public void onTextChanged(CharSequence s, int start, int before, int count) {
                        }

                        @Override
                        public void afterTextChanged(Editable s) {
                            if (!isGameRunning) {
                                return;
                            }
                            String valStr = s.toString().trim();
                            if (valStr.isEmpty()) {
                                et.setBackgroundResource(R.drawable.cell_editable_bg);
                                et.setTextColor(getResources().getColor(R.color.editable_text_color, getTheme()));
                                cellErrorState[row][col] = false;
                            } else {
                                int val = Integer.parseInt(valStr);
                                if (currentPuzzle.isCorrectValue(row, col, val)) {
                                    et.setBackgroundResource(R.drawable.cell_correct_bg);
                                    et.setTextColor(getResources().getColor(R.color.correct_text_color, getTheme()));
                                    cellErrorState[row][col] = false;
                                } else {
                                    // Highlight incorrect digit in red
                                    et.setBackgroundResource(R.drawable.cell_error_bg);
                                    et.setTextColor(getResources().getColor(R.color.error_text_color, getTheme()));
                                    
                                    // If cell wasn't previously in error state, break 1 heart
                                    if (!cellErrorState[row][col]) {
                                        cellErrorState[row][col] = true;
                                        onMistakeMade();
                                    }
                                }
                            }
                            checkWinCondition();
                        }
                    });

                    cellViews[r][c] = et;
                    gridLayout.addView(et);
                }
            }
        }
    }

    private void startGame() {
        stopTimer();

        remainingLives = MAX_LIVES;
        updateLivesDisplay();

        // Generate a new puzzle instance for current level
        currentPuzzle = new SudokuPuzzle(currentLevel);
        buildGrid();
        setGridEnabled(true);
        isGameRunning = true;

        String statusMsg = getString(R.string.status_playing, currentLevel.getSize());
        tvGameStatus.setText(statusMsg);
        tvGameStatus.setTextColor(getResources().getColor(R.color.primary_indigo, getTheme()));

        // Start countdown timer
        totalTimeMillis = currentLevel.getTimeLimitSeconds() * 1000L;
        timeRemainingMillis = totalTimeMillis;
        startTimer(totalTimeMillis);

        Toast.makeText(this, "Game started! Good luck!", Toast.LENGTH_SHORT).show();
    }

    private void cancelGame() {
        if (!isGameRunning) {
            Toast.makeText(this, "No active game to cancel.", Toast.LENGTH_SHORT).show();
            return;
        }

        stopTimer();
        isGameRunning = false;
        setGridEnabled(false);

        remainingLives = MAX_LIVES;
        updateLivesDisplay();

        tvGameStatus.setText(R.string.status_cancelled);
        tvGameStatus.setTextColor(Color.GRAY);

        updateTimerDisplay(currentLevel.getTimeLimitSeconds() * 1000L);
        Toast.makeText(this, "Game cancelled.", Toast.LENGTH_SHORT).show();
    }

    private void updateLivesDisplay() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < MAX_LIVES; i++) {
            if (i < remainingLives) {
                sb.append("❤️ ");
            } else {
                sb.append("🖤 ");
            }
        }
        tvLives.setText(sb.toString().trim());
    }

    private void onMistakeMade() {
        if (!isGameRunning) {
            return;
        }
        remainingLives--;
        updateLivesDisplay();

        if (remainingLives <= 0) {
            onGameOverLivesLost();
        } else {
            Toast.makeText(this, "Mistake! " + remainingLives + " heart(s) remaining.", Toast.LENGTH_SHORT).show();
        }
    }

    private void onGameOverLivesLost() {
        stopTimer();
        isGameRunning = false;
        setGridEnabled(false);

        tvGameStatus.setText(R.string.status_out_of_lives);
        tvGameStatus.setTextColor(getResources().getColor(R.color.error_text_color, getTheme()));

        new AlertDialog.Builder(this)
                .setTitle("💔 Game Over!")
                .setMessage("You made 3 mistakes and ran out of hearts! Try again.")
                .setPositiveButton("Try Again", (dialog, which) -> startGame())
                .setNegativeButton("OK", null)
                .show();
    }

    private void startTimer(long millis) {
        countDownTimer = new CountDownTimer(millis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeRemainingMillis = millisUntilFinished;
                updateTimerDisplay(millisUntilFinished);
            }

            @Override
            public void onFinish() {
                timeRemainingMillis = 0;
                updateTimerDisplay(0);
                onTimeUp();
            }
        }.start();
    }

    private void stopTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }

    private void updateTimerDisplay(long millis) {
        long seconds = millis / 1000;
        long mins = seconds / 60;
        long secs = seconds % 60;
        tvTimer.setText(getString(R.string.timer_format, mins, secs));
    }

    private void checkWinCondition() {
        int size = currentPuzzle.getSize();
        int[][] userBoard = new int[size][size];

        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (currentPuzzle.isFixed(r, c)) {
                    userBoard[r][c] = currentPuzzle.getInitialValue(r, c);
                } else {
                    EditText et = (EditText) cellViews[r][c];
                    String text = et.getText().toString().trim();
                    if (text.isEmpty()) {
                        return; // Cell not filled yet
                    }
                    userBoard[r][c] = Integer.parseInt(text);
                }
            }
        }

        // Check if full user board matches solution
        if (currentPuzzle.isCompleted(userBoard)) {
            onGameWon();
        }
    }

    private void onGameWon() {
        stopTimer();
        isGameRunning = false;
        setGridEnabled(false);

        long timeTakenSeconds = (totalTimeMillis - timeRemainingMillis) / 1000;

        completedGamesCount++;

        // Save completed games count in SharedPreferences
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(KEY_COMPLETED_GAMES, completedGamesCount);

        // Check and save best completion time for current level
        String bestTimeKey = KEY_BEST_TIME_PREFIX + currentLevel.name();
        long previousBest = prefs.getLong(bestTimeKey, -1);
        if (previousBest == -1 || timeTakenSeconds < previousBest) {
            editor.putLong(bestTimeKey, timeTakenSeconds);
        }
        editor.apply();

        updateStatsDisplay();

        tvGameStatus.setText(R.string.status_won);
        tvGameStatus.setTextColor(getResources().getColor(R.color.correct_text_color, getTheme()));

        long mins = timeTakenSeconds / 60;
        long secs = timeTakenSeconds % 60;
        String timeStr = String.format(Locale.getDefault(), "%02d:%02d", mins, secs);

        new AlertDialog.Builder(this)
                .setTitle("🎉 You Won!")
                .setMessage("Congratulations! You completed the " + currentLevel.getDisplayName() + " Sudoku puzzle in " + timeStr + "!")
                .setPositiveButton("Play Again", (dialog, which) -> startGame())
                .setNegativeButton("OK", null)
                .show();
    }

    private void onTimeUp() {
        isGameRunning = false;
        setGridEnabled(false);

        tvGameStatus.setText(R.string.status_time_up);
        tvGameStatus.setTextColor(getResources().getColor(R.color.error_text_color, getTheme()));

        new AlertDialog.Builder(this)
                .setTitle("⏰ Time's Up!")
                .setMessage("Maximum time allowed for " + currentLevel.getDisplayName() + " has elapsed. Better luck next time!")
                .setPositiveButton("Try Again", (dialog, which) -> startGame())
                .setNegativeButton("OK", null)
                .show();
    }

    private void showLevelDialog() {
        String[] levels = {
                SudokuPuzzle.Level.EASY_4X4.getDisplayName(),
                SudokuPuzzle.Level.MEDIUM_6X6.getDisplayName(),
                SudokuPuzzle.Level.HARD_9X9.getDisplayName()
        };

        int checkedItem = 0;
        if (currentLevel == SudokuPuzzle.Level.MEDIUM_6X6) {
            checkedItem = 1;
        } else if (currentLevel == SudokuPuzzle.Level.HARD_9X9) {
            checkedItem = 2;
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.level_selector)
                .setSingleChoiceItems(levels, checkedItem, (dialog, which) -> {
                    SudokuPuzzle.Level selectedLevel;
                    if (which == 1) {
                        selectedLevel = SudokuPuzzle.Level.MEDIUM_6X6;
                    } else if (which == 2) {
                        selectedLevel = SudokuPuzzle.Level.HARD_9X9;
                    } else {
                        selectedLevel = SudokuPuzzle.Level.EASY_4X4;
                    }

                    if (selectedLevel != currentLevel) {
                        currentLevel = selectedLevel;
                        btnLevel.setText("Level: " + currentLevel.getSize() + "x" + currentLevel.getSize());

                        if (isGameRunning) {
                            stopTimer();
                            isGameRunning = false;
                        }

                        currentPuzzle = new SudokuPuzzle(currentLevel);
                        buildGrid();
                        setGridEnabled(false);
                        updateStatsDisplay();
                        updateTimerDisplay(currentLevel.getTimeLimitSeconds() * 1000L);
                        tvGameStatus.setText(R.string.status_ready);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void setGridEnabled(boolean enabled) {
        int size = currentPuzzle.getSize();
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (!currentPuzzle.isFixed(r, c)) {
                    View cell = cellViews[r][c];
                    if (cell instanceof EditText) {
                        cell.setEnabled(enabled);
                        cell.setFocusable(enabled);
                        cell.setFocusableInTouchMode(enabled);
                    }
                }
            }
        }
    }

    private void updateStatsDisplay() {
        tvCompletedGames.setText(getString(R.string.completed_games_format, completedGamesCount));

        String bestTimeKey = KEY_BEST_TIME_PREFIX + currentLevel.name();
        long bestTimeSecs = prefs.getLong(bestTimeKey, -1);
        if (bestTimeSecs == -1) {
            tvBestTime.setText(getString(R.string.best_time_format, "--:--"));
        } else {
            long mins = bestTimeSecs / 60;
            long secs = bestTimeSecs % 60;
            String timeStr = String.format(Locale.getDefault(), "%02d:%02d", mins, secs);
            tvBestTime.setText(getString(R.string.best_time_format, timeStr));
        }

        updateTimerDisplay(currentLevel.getTimeLimitSeconds() * 1000L);
    }

    private int getCellSizeDp(int size) {
        if (size <= 4) {
            return 56;
        } else if (size <= 6) {
            return 44;
        } else {
            return 34;
        }
    }

    private int getTextSizeSp(int size) {
        if (size <= 4) {
            return 20;
        } else if (size <= 6) {
            return 16;
        } else {
            return 14;
        }
    }

    private int dpToPx(int dp) {
        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        return Math.round(dp * (displayMetrics.densityDpi / (float) DisplayMetrics.DENSITY_DEFAULT));
    }
}
