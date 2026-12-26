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

import java.awt.geom.Path2D;

/**
 * Converts the data points of a line to the path that is drawn on the screen,
 * and reduces the number of points if there are more of them than pixels.
 * <p>
 * The path uses the exact positions of the data points instead of whole
 * pixels. Antialiasing can only smooth a line whose points lie between the
 * pixels, whereas points that are rounded to pixels result in visible steps as
 * soon as they are as dense as the pixels.
 * <p>
 * The reduction works on groups of consecutive points which lie in the same
 * pixel column. Only the first point, the lowest point, the highest point and
 * the last point of such a group are passed on to the path, in the order in
 * which they occur in the data. The lowest and the highest point preserve the
 * full amplitude of a noisy signal and every single peak, while the first and
 * the last point preserve the connection to the neighbouring columns. A line
 * with no more than two points in each column is not changed at all. Since the
 * points are not sorted, data whose x values run back and forth is drawn
 * correctly, too.
 * <p>
 * The terms "run" and "value" are used instead of x and y, because a
 * ChartRecorder draws the time along the y axis, so that the groups have to be
 * pixel rows there. The run coordinate is the one in the direction of the
 * time, and the value coordinate is the one of the signal.
 * <p>
 * The path and all other fields are reused for each line, so that a figure
 * which is updated continuously does not generate garbage for its lines. An
 * instance must therefore only be used by one thread. Used by the Line, which
 * keeps one instance for each thread that paints lines.
 * <p>
 * LLM code generated with Claude Opus 5.6
 *
 * @author Viktor Alexander Hartung
 */
final class LinePathBuilder {

    /**
     * Distance from the edge of a pixel to its center. The pixel with the
     * number 5 covers the range from 5.0 to 6.0 in the coordinates of a path,
     * so that a line on this pixel has to be drawn at 5.5.
     */
    private static final float PIXEL_CENTER = 0.5F;

    /**
     * Minimum length in pixels of a section with a constant value to be moved
     * to the center of the pixels. Shorter sections are the steps of a signal
     * with a limited resolution, which would look jagged if each of them was
     * moved.
     */
    private static final float MIN_ALIGNED_LENGTH = 10.0F;

    /**
     * Maximum number of points in a group whose extreme points keep their
     * exact run coordinate. The points of a larger group cover the pixel
     * column completely if the signal is noisy, which the few remaining points
     * only do if the connection between them runs through the column center.
     */
    private static final int MAX_EXACT_GROUP_SIZE = 4;

    private final Path2D.Float path = new Path2D.Float();

    /**
     * True if the run coordinate is the y coordinate of the screen.
     */
    private boolean runAlongY;

    /**
     * True if the next vertex has to begin a new section of the path, because
     * it is the first one or because it follows a point that is not finite.
     */
    private boolean sectionStart;

    /**
     * Pixel column of the current group, or pixel row if the run coordinate is
     * the y coordinate.
     */
    private int groupPixel;

    /**
     * Number of points in the current group, which is 0 if there is no group.
     */
    private int groupSize;

    private float firstRun, firstValue;
    private float lastRun, lastValue;
    private float minRun, minValue;
    private float maxRun, maxValue;

    /**
     * True if the point with the lowest value occurred before the one with the
     * highest value in the current group.
     */
    private boolean minBeforeMax;

    /**
     * True if a constant section is pending, which is not part of the path yet
     * because the following points may extend it. A single vertex is treated
     * as a constant section without length.
     */
    private boolean pending;
    private float pendingValue, pendingRunStart, pendingRunEnd;

    /**
     * Builds the path for the given data. A point which is not finite
     * interrupts the line.
     *
     * @param xdata x values of the data points
     * @param ydata y values of the data points
     * @param xaxis ruler that converts the x values to pixels
     * @param yaxis ruler that converts the y values to pixels
     * @param timeOnYAxis true if the time of the signal runs along the y axis
     * @return path in pixels, which is only valid until the next call
     */
    Path2D build(float[] xdata, float[] ydata,
            AxisRuler xaxis, AxisRuler yaxis, boolean timeOnYAxis) {
        path.reset();
        runAlongY = timeOnYAxis;
        sectionStart = true;
        groupSize = 0;
        pending = false;
        for (int idx = 0; idx < xdata.length; idx++) {
            float px = xaxis.getExactCoordinateValue(xdata[idx]);
            float py = yaxis.getExactCoordinateValue(ydata[idx]);
            if (!Float.isFinite(px) || !Float.isFinite(py)) {
                endSection();
                continue;
            }
            if (runAlongY) {
                addPoint(py + PIXEL_CENTER, px + PIXEL_CENTER);
            } else {
                addPoint(px + PIXEL_CENTER, py + PIXEL_CENTER);
            }
        }
        endSection();
        return path;
    }

    private void addPoint(float run, float value) {
        int pixel = (int) Math.floor(run);
        if (groupSize > 0 && pixel != groupPixel) {
            flushGroup();
        }
        if (groupSize == 0) {
            groupPixel = pixel;
            firstRun = run;
            firstValue = value;
            minRun = run;
            minValue = value;
            maxRun = run;
            maxValue = value;
        } else if (value < minValue) {
            minRun = run;
            minValue = value;
            minBeforeMax = false;
        } else if (value > maxValue) {
            maxRun = run;
            maxValue = value;
            minBeforeMax = true;
        }
        lastRun = run;
        lastValue = value;
        groupSize++;
    }

    /**
     * Passes the relevant points of the current group on and ends the group.
     * The lowest or highest point is left out if it has the same value as the
     * first or the last one, because it would not extend the line any further.
     */
    private void flushGroup() {
        if (groupSize == 0) {
            return;
        }
        addVertex(firstRun, firstValue);
        if (groupSize > MAX_EXACT_GROUP_SIZE) {
            minRun = (float) groupPixel + PIXEL_CENTER;
            maxRun = minRun;
        }
        boolean minRequired = minValue < Math.min(firstValue, lastValue);
        boolean maxRequired = maxValue > Math.max(firstValue, lastValue);
        if (minRequired && minBeforeMax) {
            addVertex(minRun, minValue);
        }
        if (maxRequired) {
            addVertex(maxRun, maxValue);
        }
        if (minRequired && !minBeforeMax) {
            addVertex(minRun, minValue);
        }
        if (groupSize > 1) {
            addVertex(lastRun, lastValue);
        }
        groupSize = 0;
    }

    /**
     * Adds a vertex to the pending constant section if it continues it, or
     * begins a new pending section otherwise.
     */
    private void addVertex(float run, float value) {
        if (pending && value == pendingValue
                && (run - pendingRunEnd) * (pendingRunEnd - pendingRunStart)
                >= 0.0F) {
            pendingRunEnd = run;
            return;
        }
        flushPending();
        pending = true;
        pendingValue = value;
        pendingRunStart = run;
        pendingRunEnd = run;
    }

    /**
     * Writes the pending constant section to the path. A longer section is
     * moved to the center of the nearest pixels, because a horizontal line
     * between two pixel rows would be spread over both of them and appear
     * wider and paler than the same line at a slightly different value.
     */
    private void flushPending() {
        if (!pending) {
            return;
        }
        float value = pendingValue;
        if (Math.abs(pendingRunEnd - pendingRunStart) >= MIN_ALIGNED_LENGTH) {
            value = (float) Math.floor(value) + PIXEL_CENTER;
        }
        appendToPath(pendingRunStart, value);
        if (pendingRunEnd != pendingRunStart) {
            appendToPath(pendingRunEnd, value);
        }
        pending = false;
    }

    private void appendToPath(float run, float value) {
        float px = run;
        float py = value;
        if (runAlongY) {
            px = value;
            py = run;
        }
        if (sectionStart) {
            path.moveTo(px, py);
            sectionStart = false;
        } else {
            path.lineTo(px, py);
        }
    }

    /**
     * Completes the current section of the line, so that the next point is not
     * connected with it.
     */
    private void endSection() {
        flushGroup();
        flushPending();
        sectionStart = true;
    }
}
