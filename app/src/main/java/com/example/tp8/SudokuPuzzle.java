package com.example.tp8;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class SudokuPuzzle {

    public enum Level {
        EASY_4X4(4, 2, 2, 120, "4x4 (Easy)"),
        MEDIUM_6X6(6, 2, 3, 240, "6x6 (Medium)"),
        HARD_9X9(9, 3, 3, 420, "9x9 (Hard)");

        private final int size;
        private final int blockRows;
        private final int blockCols;
        private final int timeLimitSeconds;
        private final String displayName;

        Level(int size, int blockRows, int blockCols, int timeLimitSeconds, String displayName) {
            this.size = size;
            this.blockRows = blockRows;
            this.blockCols = blockCols;
            this.timeLimitSeconds = timeLimitSeconds;
            this.displayName = displayName;
        }

        public int getSize() {
            return size;
        }

        public int getBlockRows() {
            return blockRows;
        }

        public int getBlockCols() {
            return blockCols;
        }

        public int getTimeLimitSeconds() {
            return timeLimitSeconds;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private final Level level;
    private final int size;
    private final int[][] initialBoard;
    private final int[][] solutionBoard;

    public SudokuPuzzle(Level level) {
        this.level = level;
        this.size = level.getSize();
        this.initialBoard = new int[size][size];
        this.solutionBoard = new int[size][size];
        generatePuzzle();
    }

    private void generatePuzzle() {
        int[][] baseInitial;
        int[][] baseSolution;

        Random rand = new Random();

        if (level == Level.EASY_4X4) {
            int templateIndex = rand.nextInt(3);
            if (templateIndex == 0) {
                baseInitial = new int[][]{
                        {1, 0, 0, 4},
                        {0, 4, 1, 0},
                        {0, 1, 4, 0},
                        {4, 0, 0, 1}
                };
                baseSolution = new int[][]{
                        {1, 3, 2, 4},
                        {2, 4, 1, 3},
                        {3, 1, 4, 2},
                        {4, 2, 3, 1}
                };
            } else if (templateIndex == 1) {
                baseInitial = new int[][]{
                        {0, 2, 4, 0},
                        {1, 0, 0, 3},
                        {4, 0, 0, 2},
                        {0, 1, 3, 0}
                };
                baseSolution = new int[][]{
                        {3, 2, 4, 1},
                        {1, 4, 2, 3},
                        {4, 3, 1, 2},
                        {2, 1, 3, 4}
                };
            } else {
                baseInitial = new int[][]{
                        {0, 0, 1, 0},
                        {4, 0, 0, 0},
                        {0, 0, 0, 2},
                        {0, 3, 0, 0}
                };
                baseSolution = new int[][]{
                        {3, 2, 1, 4},
                        {4, 1, 2, 3},
                        {1, 4, 3, 2},
                        {2, 3, 4, 1}
                };
            }
        } else if (level == Level.MEDIUM_6X6) {
            baseInitial = new int[][]{
                    {1, 0, 3, 0, 5, 0},
                    {0, 5, 0, 1, 0, 3},
                    {0, 3, 0, 5, 0, 4},
                    {5, 0, 4, 0, 3, 0},
                    {3, 0, 2, 0, 4, 0},
                    {0, 4, 0, 3, 0, 2}
            };
            baseSolution = new int[][]{
                    {1, 2, 3, 4, 5, 6},
                    {4, 5, 6, 1, 2, 3},
                    {2, 3, 1, 5, 6, 4},
                    {5, 6, 4, 2, 3, 1},
                    {3, 1, 2, 6, 4, 5},
                    {6, 4, 5, 3, 1, 2}
            };
        } else {
            // 9x9 Hard
            baseInitial = new int[][]{
                    {5, 3, 0, 0, 7, 0, 0, 0, 0},
                    {6, 0, 0, 1, 9, 5, 0, 0, 0},
                    {0, 9, 8, 0, 0, 0, 0, 6, 0},
                    {8, 0, 0, 0, 6, 0, 0, 0, 3},
                    {4, 0, 0, 8, 0, 3, 0, 0, 1},
                    {7, 0, 0, 0, 2, 0, 0, 0, 6},
                    {0, 6, 0, 0, 0, 0, 2, 8, 0},
                    {0, 0, 0, 4, 1, 9, 0, 0, 5},
                    {0, 0, 0, 0, 8, 0, 0, 7, 9}
            };
            baseSolution = new int[][]{
                    {5, 3, 4, 6, 7, 8, 9, 1, 2},
                    {6, 7, 2, 1, 9, 5, 3, 4, 8},
                    {1, 9, 8, 3, 4, 2, 5, 6, 7},
                    {8, 5, 9, 7, 6, 1, 4, 2, 3},
                    {4, 2, 6, 8, 5, 3, 7, 9, 1},
                    {7, 1, 3, 9, 2, 4, 8, 5, 6},
                    {9, 6, 1, 5, 3, 7, 2, 8, 4},
                    {2, 8, 7, 4, 1, 9, 6, 3, 5},
                    {3, 4, 5, 2, 8, 6, 1, 7, 9}
            };
        }

        // Permute digits randomly to produce unique puzzles while maintaining validity
        List<Integer> perm = new ArrayList<>();
        for (int i = 1; i <= size; i++) {
            perm.add(i);
        }
        Collections.shuffle(perm);

        int[] map = new int[size + 1];
        for (int i = 1; i <= size; i++) {
            map[i] = perm.get(i - 1);
        }

        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                int initVal = baseInitial[r][c];
                initialBoard[r][c] = (initVal == 0) ? 0 : map[initVal];
                solutionBoard[r][c] = map[baseSolution[r][c]];
            }
        }
    }

    public Level getLevel() {
        return level;
    }

    public int getSize() {
        return size;
    }

    public int getInitialValue(int r, int c) {
        return initialBoard[r][c];
    }

    public int getSolutionValue(int r, int c) {
        return solutionBoard[r][c];
    }

    public boolean isFixed(int r, int c) {
        return initialBoard[r][c] != 0;
    }

    public boolean isCorrectValue(int r, int c, int val) {
        return val == solutionBoard[r][c];
    }

    public boolean isCompleted(int[][] userBoard) {
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (userBoard[r][c] != solutionBoard[r][c]) {
                    return false;
                }
            }
        }
        return true;
    }
}
