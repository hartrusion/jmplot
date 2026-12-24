/*
 * The MIT License
 *
 * Copyright 2026 Viktor Alexander Hartung.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package com.hartrusion.plot;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Manages multiple ChartRecorder objects arranged to a uniform grid.
 * <p>
 * It is the counterpart of SubPlot, which does the same for Axes objects, and
 * is used in the same way. Both classes exist side by side, because the
 * methods of a ChartRecorder for its x axes are not available on an Axes
 * object, so that each manager returns the type it contains. The recorders
 * are displayed by adding the matrix to a FigureJPane, which also creates a
 * matrix by itself with its property chartMatrixLayout.
 *
 * <p>
 * LLM code generated with Claude Opus 5.6
 *
 * @author Viktor Alexander Hartung
 */
public class ChartMatrix {

    /**
     * Position of each recorder relative to its grid cell, given as x, y,
     * width and height between 0 and 1, where x and y describe the lower left
     * corner. The default leaves more space above the frame than below it,
     * because the x axes of a ChartRecorder are placed at the top.
     */
    private float[] axesPositions = new float[]{0.22F, 0.06F, 0.67F, 0.78F};

    /**
     * Number of recorders side by side and on top of each other.
     */
    private int sizeX, sizeY;

    /**
     * All recorders row by row, beginning with the upper left one.
     */
    private final List<ChartRecorder> axes = new ArrayList<>();

    public float[] getAxesPositions() {
        return axesPositions;
    }

    /**
     * Sets the position of the recorders relative to their grid cells and
     * applies it to all of them.
     *
     * @param axesPositions array with x, y, width and height between 0 and 1
     */
    public void setAxesPositions(float[] axesPositions) {
        this.axesPositions = axesPositions;
        updateAxesPositions();
    }

    /**
     * To access and work through the contained recorders, an iterator can be
     * used.
     *
     * @return iterator of the recorder list.
     */
    public Iterator<ChartRecorder> getAxesIterator() {
        return axes.iterator();
    }

    /**
     * Creates the recorders of the grid and places them.
     *
     * @param sizeX number of recorders side by side
     * @param sizeY number of recorders on top of each other
     */
    public void initAxes(int sizeX, int sizeY) {
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        axes.clear();
        for (int idx = 0; idx < sizeX * sizeY; idx++) {
            axes.add(new ChartRecorder());
        }
        updateAxesPositions();
    }

    /**
     * Places all recorders in their grid cells according to axesPositions.
     */
    private void updateAxesPositions() {
        float cellWidth = 1F / (float) sizeX;
        float cellHeight = 1F / (float) sizeY;
        for (int idx = 0; idx < axes.size(); idx++) {
            int column = idx % sizeX;
            // The rows are counted from the bottom, because the positions
            // refer to the lower left corner of the figure.
            int row = sizeY - 1 - idx / sizeX;
            axes.get(idx).setPosition(
                    cellWidth * ((float) column + axesPositions[0]),
                    cellHeight * ((float) row + axesPositions[1]),
                    cellWidth * axesPositions[2],
                    cellHeight * axesPositions[3]);
        }
    }

    /**
     * Returns the nth recorder given by a number starting from one, while 1
     * represents the upper left recorder.
     *
     * @param number 1..number of recorders
     * @return ChartRecorder object
     */
    public ChartRecorder getAxes(int number) {
        return axes.get(number - 1);
    }
}
