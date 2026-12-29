/*
 * The MIT License
 *
 * Copyright 2025 Viktor Alexander Hartung.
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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;

/**
 * 2D line object to be drawn on a axes object. The line has references to the
 * axis ruler object from the axes where it is supposed to be drawn into (or
 * onto) and uses the ruler object to calulate the proper positions of the
 * coordinates where the line will be placed.
 * <p>
 * The line also holds an array of x and y data, while this array is only a
 * reference at first, it can either be created here and filled with data or set
 * to an external data source.
 *
 * @author Viktor Alexander Hartung
 */
public class Line extends CoordinateObject {

    private float[] xdata;
    private float[] ydata;

    private boolean noXData;
    private boolean noYData;

    /**
     * Color which was set with setLineColor, or null if the line gets its color
     * from the theme.
     */
    private Color lineColor = null;

    /**
     * Number of the line color in the color order of the theme, beginning with
     * 1. The value 0 means that no axes has assigned a number yet.
     */
    private int seriesIndex = 0;

    /**
     * Theme which provides the color for the series index.
     */
    private Theme theme = Theme.LIGHT;

    /**
     * Stroke of the line. The corners are cut off, because the default stroke
     * extends the sharp corners of a noisy signal to spikes, which are several
     * pixels longer than the values of the data.
     */
    private Stroke lineStroke = new BasicStroke(1F,
            BasicStroke.CAP_SQUARE, BasicStroke.JOIN_BEVEL);

    private float xMin, xMax, yMin, yMax;

    private boolean drawingDeprecated;

    /**
     * To determine whether the class holds the data to plot or if a reference
     * to external data is used. If setData is used, the data will be copied to
     * this line object and min and max values will be only calculated once. If
     * external data is used, min and max will be calculated each time the
     * values are requested.
     */
    private boolean externalDataSource = false;

    /**
     * True if the x data is finite and sorted in ascending order, which is
     * the usual case of a time series. It allows findNearestIndexByX to use a
     * binary search, which keeps a dragged x cursor fast on large data. The
     * value is determined by setData only and is false for an external data
     * source, because its values can change at any time.
     */
    private boolean xAscending = false;

    /**
     * The marker character, e.g. 'o', 'x', '*'. '\0' means no marker.
     */
    private char marker = '\0';
    private float markerSize = 12.0F;
    private int markerInterval = 1;

    private String label = null;

    // 1: Line ends excatly before it overwrites the box lines.
    // 0: Line can be drawn exactly on the box border line
    // -1: Line will be drawn 1 px over the box border line.
    private static int BOX_PADDING = 0;

    /**
     * Path builder of each thread that paints lines. The buffers of the
     * builder are reused for all lines, and they are kept for each thread,
     * because the render thread and the EDT can paint the same line at the
     * same time while the user zooms.
     */
    private static final ThreadLocal<LinePathBuilder> PATH_BUILDER
            = ThreadLocal.withInitial(LinePathBuilder::new);

    /**
     * True if the time of the signal runs along the y axis, which is the case
     * in a ChartRecorder. It only decides about the direction in which dense
     * points are combined, so that the line is also correct if it does not
     * match the data.
     */
    private boolean timeOnYAxis = false;

    /**
     * Copies data to plot into the line object. Note that this will not set a
     * reference to the data. This is mainly done to keep compatibility with the
     * matlab usage.
     *
     * @param x
     * @param y
     */
    public void setData(float[] x, float[] y) {
        if (x.length != y.length) {
            throw new IllegalArgumentException("Length mismatch");
        }
        externalDataSource = false;
        if (xdata == null || ydata == null) {
            xdata = new float[x.length];
            ydata = new float[y.length];
        } else if (xdata.length != x.length) {
            xdata = new float[x.length];
            ydata = new float[y.length];
        }

        System.arraycopy(x, 0, xdata, 0, x.length);
        System.arraycopy(y, 0, ydata, 0, y.length);

        updateNoXDataProperty();
        if (!noXData) {
            updateXMinProperty();
            updateXMaxProperty();
        } else {
            xMin = 0;
            xMax = 0;
        }

        updateNoYDataProperty();
        if (!noYData) {
            updateYMinProperty();
            updateYMaxProperty();
        } else {
            yMin = 0;
            yMax = 0;
        }
        updateXAscendingProperty();
    }

    /**
     * The line will be generated from the given arrays. This method sets the
     * line data to an external reference, the line plot will display what is
     * stored inside those arrays.
     *
     * @param x Reference to array of float
     * @param y Reference to array of float
     */
    public void setDataSource(float[] x, float[] y) {
        if (x.length != y.length) {
            throw new IllegalArgumentException("Length mismatch");
        }
        externalDataSource = true;
        xAscending = false;
        xdata = x;
        ydata = y;
    }

    /**
     * Sets the direction in which the time of the signal runs. Called from
     * the axes when the line is added.
     *
     * @param timeOnYAxis true if the time runs along the y axis
     */
    void setTimeOnYAxis(boolean timeOnYAxis) {
        this.timeOnYAxis = timeOnYAxis;
    }

    private void updateXAscendingProperty() {
        xAscending = true;
        float previous = Float.NEGATIVE_INFINITY;
        for (int idx = 0; idx < xdata.length; idx++) {
            if (!Float.isFinite(xdata[idx]) || xdata[idx] < previous) {
                xAscending = false;
                return;
            }
            previous = xdata[idx];
        }
    }

    public void setDrawingDeprecated() {
        drawingDeprecated = true;
    }

    public boolean isDrawingDeprecated() {
        return drawingDeprecated;
    }

    public float getXValue(int index) {
        return xdata[index];
    }

    public float getYValue(int index) {
        return ydata[index];
    }

    /**
     * Finds the data point whose x value lies closest to a given x value,
     * without interpolating between the points. Used by the x cursor to mark
     * the data point that really exists next to the cursor line. If the x
     * data is sorted in ascending order, a binary search is used, which may
     * return a point with a non-finite y value that the caller has to skip.
     * Otherwise all points are compared, and points with a non-finite x or y
     * value are skipped.
     *
     * @param x value on the x axis
     * @return index of the closest point, or -1 if there is none
     */
    public int findNearestIndexByX(float x) {
        if (xdata == null || xdata.length == 0 || !Float.isFinite(x)) {
            return -1;
        }
        if (xAscending) {
            int found = java.util.Arrays.binarySearch(xdata, x);
            if (found >= 0) {
                return found;
            }
            int insertion = -found - 1;
            if (insertion == 0) {
                return 0;
            }
            if (insertion == xdata.length) {
                return xdata.length - 1;
            }
            if (x - xdata[insertion - 1] <= xdata[insertion] - x) {
                return insertion - 1;
            }
            return insertion;
        }
        int nearestIndex = -1;
        float nearestDistance = Float.POSITIVE_INFINITY;
        for (int idx = 0; idx < xdata.length; idx++) {
            if (!Float.isFinite(xdata[idx]) || !Float.isFinite(ydata[idx])) {
                continue;
            }
            float distance = Math.abs(xdata[idx] - x);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearestIndex = idx;
            }
        }
        return nearestIndex;
    }

    /**
     * Finds the visible data point which lies closest to a pixel on the
     * screen. The distance is measured in pixels, because x and y values
     * have different units, and both values are converted with the rulers of
     * this line, so that lines of additional y axes are handled correctly.
     * Used by the axes to place the point cursor on a click.
     *
     * @param px horizontal pixel position, for example of a mouse click
     * @param py vertical pixel position
     * @return index of the closest point inside the axes box, or -1 if no
     * point of this line is visible
     */
    public int findNearestVisibleIndex(int px, int py) {
        if (xdata == null) {
            return -1;
        }
        int nearestIndex = -1;
        long nearestDistance = Long.MAX_VALUE;
        for (int idx = 0; idx < xdata.length; idx++) {
            if (!Float.isFinite(xdata[idx]) || !Float.isFinite(ydata[idx])
                    || xdata[idx] < xaxis.lim[0] || xdata[idx] > xaxis.lim[1]
                    || ydata[idx] < yaxis.lim[0]
                    || ydata[idx] > yaxis.lim[1]) {
                continue;
            }
            long distance = getSquaredPixelDistance(idx, px, py);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearestIndex = idx;
            }
        }
        return nearestIndex;
    }

    /**
     * Returns the squared distance in pixels between a data point and a
     * pixel on the screen. The square is sufficient to compare distances and
     * avoids the square root.
     *
     * @param index index of the data point
     * @param px horizontal pixel position
     * @param py vertical pixel position
     * @return squared distance in pixels
     */
    public long getSquaredPixelDistance(int index, int px, int py) {
        long dx = xaxis.getCoordinateValue(xdata[index]) - px;
        long dy = yaxis.getCoordinateValue(ydata[index]) - py;
        return dx * dx + dy * dy;
    }

    /**
     * Paint the line onto an awt panel object. Intended to be called from the
     * axes awtPaintComponents method.
     *
     * @param g Graphics object for drawing.
     */
    public void paintContent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        Color previousColor = g.getColor();
        g.setColor(getLineColor());
        g2.setStroke(lineStroke);

        // Set clipping area to only draw inside the axes box area
        Shape previousClip = g.getClip(); // remember current setting

        // x line start and end is something like 50 and 450, while the y line
        // is reversed so we have end-start for x with start-end for y height.
        // + and - 1 is to not draw over the box and ruler lines.
        Rectangle boxArea = new Rectangle(
                xaxis.getCoordinateLineStart() + BOX_PADDING,
                yaxis.getCoordinateLineEnd() + BOX_PADDING,
                xaxis.getCoordinateLineEnd()
                - xaxis.getCoordinateLineStart() - 2 * BOX_PADDING + 1,
                yaxis.getCoordinateLineStart()
                - yaxis.getCoordinateLineEnd() - 2 * BOX_PADDING + 1);
        g.setClip(boxArea);
        // The exact positions between the pixels are only used by the pure
        // stroke control, whereas the default moves them to whole pixels.
        Object previousStrokeControl
                = g2.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                RenderingHints.VALUE_STROKE_PURE);
        g2.draw(PATH_BUILDER.get().build(
                xdata, ydata, xaxis, yaxis, timeOnYAxis));
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                previousStrokeControl);

        if (marker != '\0') {
            Font previousFont = g.getFont();
            MarkerGlyph glyph = new MarkerGlyph(marker, markerSize,
                    g2.getFontRenderContext());
            for (int idx = 0; idx < xdata.length; idx += markerInterval) {
                if (!Float.isFinite(xdata[idx]) || !Float.isFinite(ydata[idx])) {
                    continue;
                }
                glyph.draw(g, xaxis.getCoordinateValue(xdata[idx]),
                        yaxis.getCoordinateValue(ydata[idx]));
            }
            g.setFont(previousFont);
        }

        g.setColor(previousColor);
        g.setClip(previousClip); // restore previous clipping area
        
        drawingDeprecated = false;
    }

    /**
     * Gets the minimum X number of the data that is stored in this line object.
     * Note that the variable is initialized with Float.MAX_VALUE so if there is
     * nothing in the data array than NaN, it will return MAX_VALUE.
     *
     * @return least number
     */
    public float getXMin() {
        if (externalDataSource) {
            updateXMinProperty();
        }
        return xMin;
    }

    /**
     * Gets the largest X number of the data that is stored in this line object.
     * Note that the variable is initialized with Float.NEGATIVE_INFINITY so if
     * there is nothing in the data array than NaN, it will return
     * NEGATIVE_INFINITY.
     *
     * @return largest number
     */
    public float getXMax() {
        if (externalDataSource) {
            updateXMaxProperty();
        }
        return xMax;
    }

    /**
     * Gets the minimum Y number of the data that is stored in this line object.
     * Note that the variable is initialized with Float.MAX_VALUE so if there is
     * nothing in the data array than NaN, it will return MAX_VALUE.
     *
     * @return least number
     */
    public float getYMin() {
        if (externalDataSource) {
            updateYMinProperty();
        }
        return yMin;
    }

    /**
     * Gets the largest Y number of the data that is stored in this line object.
     * Note that the variable is initialized with Float.NEGATIVE_INFINITY so if
     * there is nothing in the data array than NaN, it will return
     * NEGATIVE_INFINITY.
     *
     * @return largest number
     */
    public float getYMax() {
        if (externalDataSource) {
            updateYMaxProperty();
        }
        return yMax;
    }

    /**
     * To determine if the whole line data is NaN.
     *
     * @return false if any finite values are present.
     */
    public boolean hasXValues() {
        if (externalDataSource) {
            updateNoXDataProperty();
        }
        return !noXData;
    }

    /**
     * To determine if the whole line data is NaN.
     *
     * @return false if any finite values are present.
     */
    public boolean hasYValues() {
        if (externalDataSource) {
            updateNoYDataProperty();
        }
        return !noYData;
    }

    /**
     * Returns the color with which this line is drawn. This is the color which
     * was set with setLineColor, or otherwise the color of the theme for the
     * series index. A line without series index is drawn in the first color.
     *
     * @return color of the line, never null
     */
    public Color getLineColor() {
        if (lineColor != null) {
            return lineColor;
        }
        return theme.getLineColor(Math.max(1, seriesIndex));
    }

    /**
     * Sets a fixed color, which is kept when the theme is changed.
     *
     * @param lineColor color of the line, or null to use the theme again
     */
    public void setLineColor(Color lineColor) {
        this.lineColor = lineColor;
    }

    public int getSeriesIndex() {
        return seriesIndex;
    }

    /**
     * Selects the color of this line by its number in the color order of the
     * theme, so that the line changes its color together with the theme. An
     * axes assigns the number by itself when a line without number is added. A
     * color which was set with setLineColor has priority.
     *
     * @param seriesIndex number of the color, beginning with 1
     */
    public void setSeriesIndex(int seriesIndex) {
        if (seriesIndex < 1) {
            throw new IllegalArgumentException("Series index must be >= 1");
        }
        this.seriesIndex = seriesIndex;
    }

    /**
     * Sets the theme of this line. Called from the axes, which passes its own
     * theme on to all of its lines.
     */
    void setTheme(Theme theme) {
        this.theme = theme;
    }

    /**
     * Sets the marker character.
     *
     * @param marker Exactly one character, e.g. 'o', 'x', '*', '+'
     */
    public void setMarker(char marker) {
        this.marker = marker;
    }

    public void setMarkerDisable() {
        marker = '\0';
    }

    public char getMarker() {
        return marker;
    }

    /**
     * Sets the font size (in points) used to draw the marker character.
     *
     * @param size Font size, e.g. 12.0F
     */
    public void setMarkerSize(float size) {
        this.markerSize = size;
    }

    public float getMarkerSize() {
        return markerSize;
    }

    /**
     * Sets the interval at which markers are drawn. 1 = every point, 10 = every
     * 10th point.
     *
     * @param interval Must be >= 1
     */
    public void setMarkerInterval(int interval) {
        if (interval < 1) {
            throw new IllegalArgumentException("Marker interval must be >= 1");
        }
        this.markerInterval = interval;
    }

    public int getMarkerInterval() {
        return markerInterval;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Sets a label that describes how this line object is named. Used for
     * legend objects.
     *
     * @param label String to describe the Line
     */
    public void setLabel(String label) {
        this.label = label;
    }

    private synchronized void updateXMinProperty() {
        boolean xDataFinite;
        xMin = Float.MAX_VALUE;
        for (int idx = 0; idx < xdata.length; idx++) {
            xDataFinite = Double.isFinite(xdata[idx]);
            if (xdata[idx] < xMin && xDataFinite) {
                xMin = xdata[idx];
            }
        }
    }

    private synchronized void updateXMaxProperty() {
        boolean xDataFinite;
        xMax = Float.NEGATIVE_INFINITY;
        for (int idx = 0; idx < xdata.length; idx++) {
            xDataFinite = Double.isFinite(xdata[idx]);
            if (xdata[idx] > xMax && xDataFinite) {
                xMax = xdata[idx];
            }
        }
    }

    private synchronized void updateYMinProperty() {
        boolean yDataFinite;
        yMin = Float.MAX_VALUE;
        for (int idx = 0; idx < ydata.length; idx++) {
            yDataFinite = Double.isFinite(ydata[idx]);
            if (ydata[idx] < yMin && yDataFinite) {
                yMin = ydata[idx];
            }
        }
    }

    private synchronized void updateYMaxProperty() {
        boolean yDataFinite;
        yMax = Float.NEGATIVE_INFINITY;
        for (int idx = 0; idx < ydata.length; idx++) {
            yDataFinite = Double.isFinite(ydata[idx]);
            if (ydata[idx] > yMax && yDataFinite) {
                yMax = ydata[idx];
            }
        }
    }

    private synchronized void updateNoXDataProperty() {
        noXData = true;
        for (int idx = 0; idx < xdata.length; idx++) {
            if (Double.isFinite(xdata[idx])) {
                noXData = false;
                return;
            }
        }
    }

    private synchronized void updateNoYDataProperty() {
        noYData = true;
        for (int idx = 0; idx < ydata.length; idx++) {
            if (Double.isFinite(ydata[idx])) {
                noYData = false;
                return;
            }
        }
    }

    /**
     * Draws a legend entry for this line at the given coordinates. This draws a
     * short exemplary line (with marker in the middle if set) and the label
     * text next to it.
     *
     * @param g Graphics object for drawing
     * @param xCoord X coordinate where the legend sample line starts
     * @param yCoord Y coordinate (vertical center of the entry)
     * @param sampleLineLength Length of the exemplary line in pixels
     * @param labelColor Color of the label text, provided by the legend
     * because it depends on the theme of the legend.
     */
    public void drawToLegend(Graphics g,
            int xCoord, int yCoord,
            int sampleLineLength, Color labelColor) {
        Graphics2D g2 = (Graphics2D) g;
        Color previousColor = g.getColor();
        Stroke previousStroke = g2.getStroke();

        Font previousFont = g.getFont();

        g.setColor(getLineColor());
        g2.setStroke(lineStroke);

        // Draw the exemplary line from left to right
        g.drawLine(xCoord, yCoord, xCoord + sampleLineLength, yCoord);

        // Draw marker in the center of the sample line if a marker is set
        if (marker != '\0') {
            new MarkerGlyph(marker, markerSize, g2.getFontRenderContext())
                    .draw(g, xCoord + sampleLineLength / 2, yCoord);
            g.setFont(previousFont);
        }

        // Draw the label text to the right of the sample line
        if (label != null && !label.isEmpty()) {
            // g.setFont(Legend.LEGEND_FONT);
            g.setColor(labelColor);
            FontMetrics fm = g.getFontMetrics();
            int textX = xCoord + sampleLineLength + Legend.TEXT_OFFSET;
            // Vertically center the text on the yCoord line
            int textY = yCoord + (fm.getAscent() - fm.getDescent()) / 2;
            g.drawString(label, textX, textY);
        }

        // Restore previous state
        g2.setStroke(previousStroke);
        g.setColor(previousColor);
    }
}
