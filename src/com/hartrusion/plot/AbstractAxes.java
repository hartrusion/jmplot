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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Common base of all axes systems, which consist of a box, at least one x axis
 * ruler, one y axis ruler on the left side and the lines, cursors and texts
 * that are drawn into the box.
 * <p>
 * The figures only know this class, so that they can display every kind of
 * axes system and pass the mouse interaction on to it. The two direct
 * extensions differ in the rulers they add to the common x and y axis:
 * <ul>
 * <li>Axes is the classic line plot with the x axis at the bottom, whose
 * extensions YYAxes and MYAxes add further y axes, so that several signals
 * share one x axis.</li>
 * <li>ChartRecorder is the opposite, as it has its x axis at the top and
 * places further x axes above it, so that several signals share one y
 * axis.</li>
 * </ul>
 * Everything that works regardless of the direction in which rulers are added
 * is implemented here, which includes the themes, the grid, autoscaling,
 * zooming, panning and the point cursor. The methods without an axes number
 * always refer to the primary x axis and the primary y axis, which exist in
 * every axes system.
 *
 * @author Viktor Alexander Hartung
 */
public abstract class AbstractAxes {

    /**
     * Background color of the box in the light theme, which is also the
     * default background color of the box.
     */
    public static final Color THEME_LIGHT_BOX_BACKGROUND_COLOR = Color.WHITE;

    /**
     * Frame line color of the box in the light theme, which is also the
     * default frame line color of the box.
     */
    public static final Color THEME_LIGHT_BOX_LINE_COLOR = Color.LIGHT_GRAY;

    /**
     * Color of the axis rulers, which includes the ruler lines, ticks, tick
     * labels and axis labels, in the light theme. This is also the default
     * color of the axis rulers.
     */
    public static final Color THEME_LIGHT_AXIS_RULER_COLOR = Color.BLACK;

    /**
     * Background color of the box in the dark theme.
     */
    public static final Color THEME_DARK_BOX_BACKGROUND_COLOR = Color.BLACK;

    /**
     * Frame line color of the box in the dark theme, which is the dark gray
     * (128, 128, 128) of the classic 16 color palette so that the frame stays
     * visible but less prominent than the axis rulers.
     */
    public static final Color THEME_DARK_BOX_LINE_COLOR
            = new Color(128, 128, 128);

    /**
     * Color of the grid lines in the light theme, which is also the default
     * color of the grid lines.
     */
    public static final Color THEME_LIGHT_GRID_COLOR = Color.LIGHT_GRAY;

    /**
     * Color of the grid lines in the dark theme, which is a dark gray that is
     * less prominent than the frame line of the box.
     */
    public static final Color THEME_DARK_GRID_COLOR = new Color(64, 64, 64);

    /**
     * Color of the axis rulers in the dark theme, which is the light gray
     * (192, 192, 192) of the classic 16 color palette to keep the retro look.
     */
    public static final Color THEME_DARK_AXIS_RULER_COLOR
            = new Color(192, 192, 192);

    /**
     * Contains double values between 0 and 1 which describe the lower left
     * position of the axis system (first two elements), the width and the
     * height of the axes object.
     */
    protected final float[] position
            = new float[]{0.13F, 0.11F, 0.775F, 0.815F};

    /**
     * Contains calculated int values where the box and axes will be placed in
     * the parent awt object.
     *
     * <p>
     * [upper left X, upper left Y, lower right X, lower right Y]
     */
    protected final int[] boxCoordinates = new int[4];

    /**
     * Stores the box coordinates that were used the last time the axes content
     * was drawn. Used to compare with the current box coordinates so it can be
     * decided if a redraw is needed, mostly due to resizing the container.
     */
    protected final int[] oldBoxCoordinates = new int[4];

    private final Box box = new Box(); // there is only ONE box per axes.

    protected final XAxisRuler xaxis = new XAxisRuler();
    protected final YAxisRuler yaxis = new YAxisRuler();

    /**
     * Holds references to all lines which will be drawn into this axes
     */
    protected final List<Line> lines = new ArrayList<>();

    /**
     * Holds references to all cursor objects which will be drawn into this axes
     */
    protected final List<Cursor> cursors = new ArrayList<>();
    
    /**
     * Holds references to all text objects that are drawn into this axes.
     */
    protected final List<Text> texts = new ArrayList<>();

    /**
     * When hold is off, adding a new line will replace the old line plot.
     */
    protected boolean hold = false;

    /**
     * When grid is on, grid lines are drawn in the box on the ticks of the
     * primary x axis and of the primary y axis. Additional axes of extensions
     * of this class have no grid lines.
     */
    protected boolean grid = false;

    /**
     * Color of the grid lines, which is changed by the themes.
     */
    private Color gridColor = THEME_LIGHT_GRID_COLOR;

    /**
     * True if the dark theme was applied to this axes. It is used to apply the
     * same theme to cursors and texts which are added after the theme was set,
     * since cursors are usually created on demand by setCursor and texts can
     * be added at any time.
     */
    protected boolean themeDark = false;

    /**
     * The subplot this axes is assigned to, if it is existing. Can be null if
     * the axes is not being managed by a subplot.
     */
    private SubPlot parentSubPlot;

    /**
     * Behaviour of this axes on a click with the left mouse button, which is
     * NONE by default so that clicks do not create cursors.
     */
    private CursorMode cursorMode = CursorMode.NONE;

    /**
     * Crosshair cursor of the cursor mode POINT_CURSOR with a value box, or
     * null until the first click. It is kept apart from the cursors list,
     * because it is painted as an overlay on top of the rendered figure and
     * because its axis rulers change to the rulers of the line that was
     * clicked.
     */
    private Cursor pointCursor;

    /**
     * Colors which are assigned to lines without a defined color, in the
     * order in which the lines are added. Extensions with several axes of the
     * same direction also use them as identity colors of these axes.
     */
    private static final Color[] DEFAULT_LINE_COLORS = {
        Color.BLUE,
        new Color(0, 127, 0), // dark green
        Color.RED,
        new Color(128, 128, 0), // dark yellow
        new Color(128, 0, 128) // violet
    };

    /**
     * Adds a line object to the primary x and y axis. Depending if hold is on
     * or off, the previous line or lines might be replaced.
     *
     * @param l Line object that will be drawn within this axis.
     */
    public void addLine(Line l) {
        addLine(l, xaxis);
    }

    /**
     * Adds a line object to the given x axis ruler and to the primary y axis.
     * If hold is off, the line replaces everything that is drawn in this axes
     * and triggers autoscaling.
     *
     * @param l line to add
     * @param xRuler x axis ruler which scales the x values of the line
     */
    protected void addLine(Line l, XAxisRuler xRuler) {
        if (!hold) {
            lines.clear();
            cursors.clear();
            texts.clear();
            clearInteractiveCursors();
        }
        lines.add(l);
        // Auto-Assign line colors when adding if no line color is defined yet
        if (l.getLineColor() == null) {
            l.setLineColor(getNewLineColor(xRuler));
        }
        l.initComponent(xRuler, yaxis);
        // Adding a line will set this axes to the last current axes.
        VisualizeData.setCurrentAxes(this);
        if (!hold) { // trigger autoscale
            // The ticks are set to round values by xLim and yLim, which
            // are called by the autoscaling.
            autoX();
            autoY();
        }
    }

    /**
     * Returns the color for a line that was just added to the lines list and
     * has no color yet. This class tells the lines apart by assigning the
     * default colors in the order of adding.
     *
     * @param xRuler x axis ruler to which the line is assigned
     * @return color, or null to leave the color undefined
     */
    protected Color getNewLineColor(XAxisRuler xRuler) {
        return getDefaultLineColor(lines.size() - 1);
    }

    /**
     * Returns the default color of a line or of an axis that identifies its
     * lines by color.
     *
     * @param index index of the line or the axis, beginning with 0
     * @return color, or null if no default color is defined for the index
     */
    protected static Color getDefaultLineColor(int index) {
        if (index >= DEFAULT_LINE_COLORS.length) {
            return null;
        }
        return DEFAULT_LINE_COLORS[index];
    }

    /**
     * Adds a text object to be drawn on this axes.
     * 
     * @param t Text object to draw
     */
    public void addText(Text t) {
        if (texts.contains(t)) {
            return;
        }
        texts.add(t);
        t.initComponent(xaxis, yaxis);
        if (themeDark) {
            t.setThemeDark();
        } else {
            t.setThemeLight();
        }
    }

    /**
     * Returns the line object with a given line number.
     *
     * @param number Line Number (1..n)
     * @return Line Object
     */
    public Line getLine(int number) {
        return lines.get(number - 1);
    }

    /**
     * Returns the line object that is drawn. If there is more than one line
     * object, use getLine(number) to access lines.
     *
     * @return Line Object
     */
    public Line getLine() {
        return lines.get(0);
    }

    /**
     * Adds a new cursor object to the axes. Used to add more than one cursor
     *
     * @param c Cursor object
     */
    public void addCursor(Cursor c) {
        cursors.add(c);
        c.initComponent(xaxis, yaxis);
        if (themeDark) {
            c.setThemeDark();
        } else {
            c.setThemeLight();
        }
    }

    /**
     * Sets a cursor to the specified coordinates. Internally, this either uses
     * the one existing cursor or generates a new cursor if no cursor is
     * present. Requires only one or no cursor to be present.
     *
     * @param x
     * @param y
     */
    public void setCursor(float x, float y) {
        if (cursors.size() >= 2) {
            throw new UnsupportedOperationException("Setting the cursor with "
                    + "this method does not support more than 1 cursor.");
        }
        if (cursors.size() == 0) { // if none is present, generate one.
            addCursor(new Cursor());
        }
        Cursor c = cursors.get(0);
        c.setPoint(x, y);
    }

    /**
     * Removes all cursors from the axes.
     */
    public void clearCursors() {
        cursors.clear();
    }

    /**
     * Sets how this axes reacts to a click with the left mouse button into
     * its box. A click is a press and release at nearly the same position,
     * so that zooming with a dragged rectangle and panning with the right
     * mouse button keep working in every mode.
     * <ul>
     * <li>NONE: Clicks are ignored, which is the default.</li>
     * <li>POINT_CURSOR: Each click moves a crosshair cursor to the visible
     * data point of all lines that lies closest to the click on the screen,
     * and a value box shows its x and y value.</li>
     * <li>X_CURSOR: The first click inserts a vertical cursor, which marks the
     * data point closest to its x value on each line without
     * interpolation.</li>
     * <li>X_CURSOR_DUAL: Like X_CURSOR, but the second click inserts a second
     * cursor, and the distance of both is shown.</li>
     * </ul>
     * The modes X_CURSOR and X_CURSOR_DUAL are only supported by Axes and its
     * extensions, because they require that all lines share one x axis. The x
     * cursors are moved by dragging their triangle handle, whereas further
     * clicks do not remove or move them. All cursors store their position as
     * axis values, so that they keep their place on the data when the axes
     * are zoomed or panned. A change of the mode removes the cursors of the
     * previous mode. XCursorListener describes how the x cursors of several
     * axes are kept in sync.
     *
     * <p>
     * LLM code generated with Claude Opus 5.5
     *
     * @param mode new cursor mode
     * @throws UnsupportedOperationException if this kind of axes does not
     * support the mode, which applies to Y_CURSOR for all axes, because it is
     * not implemented yet
     */
    public void setCursorMode(CursorMode mode) {
        if (!isCursorModeSupported(mode)) {
            throw new UnsupportedOperationException("The cursor mode " + mode
                    + " is not implemented for this kind of axes.");
        }
        if (mode == cursorMode) {
            return;
        }
        clearInteractiveCursors();
        cursorMode = mode;
    }

    /**
     * Tells whether this kind of axes implements a cursor mode. Extensions
     * with further modes override this method together with
     * handleCursorClick.
     *
     * @param mode cursor mode to check
     * @return true if setCursorMode accepts the mode
     */
    protected boolean isCursorModeSupported(CursorMode mode) {
        return mode == CursorMode.NONE || mode == CursorMode.POINT_CURSOR;
    }

    public CursorMode getCursorMode() {
        return cursorMode;
    }

    /**
     * Removes the cursors which were created by clicks in the current cursor
     * mode, while the mode itself stays active. Cursors added with addCursor
     * or setCursor are not affected.
     */
    public void clearInteractiveCursors() {
        pointCursor = null;
    }

    /**
     * Handles a click into the box according to the cursor mode. Called from
     * the figure pane when the left mouse button was released at nearly the
     * position where it was pressed.
     *
     * @param px horizontal pixel position of the click
     * @param py vertical pixel position of the click
     * @return true if a cursor was created or moved, so that the figure has
     * to be painted again
     */
    boolean handleCursorClick(int px, int py) {
        if (cursorMode == CursorMode.POINT_CURSOR) {
            return movePointCursor(px, py);
        }
        return false;
    }

    /**
     * Returns the x cursor whose triangle handle lies at a pixel. Called from
     * the figure pane on a mouse press and on mouse movements to find a
     * cursor that can be dragged. This class has no x cursors, so that there
     * is never a handle to be found.
     *
     * @param px horizontal pixel position of the mouse
     * @param py vertical pixel position of the mouse
     * @return x cursor, or null if no handle is hit
     */
    XCursor findXCursorHandle(int px, int py) {
        return null;
    }

    /**
     * Moves an x cursor to the x value of a pixel. Called from the figure
     * pane while the handle of a cursor is dragged that was returned by
     * findXCursorHandle, so that nothing has to be done by an axes without x
     * cursors.
     *
     * @param c x cursor to move
     * @param px horizontal pixel position of the mouse
     */
    void moveXCursor(XCursor c, int px) {
    }

    /**
     * Moves the point cursor to the visible data point of all lines which
     * lies closest to a pixel. The cursor is attached to the axis rulers of
     * the line that owns the point, so that it is also placed correctly on
     * lines of additional axes.
     */
    private boolean movePointCursor(int px, int py) {
        Line nearestLine = null;
        int nearestIndex = -1;
        long nearestDistance = Long.MAX_VALUE;
        for (Line l : lines) {
            int index = l.findNearestVisibleIndex(px, py);
            if (index < 0) {
                continue;
            }
            long distance = l.getSquaredPixelDistance(index, px, py);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearestIndex = index;
                nearestLine = l;
            }
        }
        if (nearestLine == null) {
            return false;
        }
        if (pointCursor == null) {
            pointCursor = new Cursor();
            pointCursor.setValueLabelVisible(true);
            if (themeDark) {
                pointCursor.setThemeDark();
            } else {
                pointCursor.setThemeLight();
            }
        }
        pointCursor.initComponent(nearestLine.getXAxis(),
                nearestLine.getYAxis());
        pointCursor.setPoint(nearestLine.getXValue(nearestIndex),
                nearestLine.getYValue(nearestIndex));
        return true;
    }

    /**
     * Paints the cursors of the cursor mode. Called from the figure pane
     * after the rendered figure was drawn, so that the cursors lie on top of
     * the lines and the axis rulers, and so that moving a cursor does not
     * require the lines to be rendered again. The pixel positions are
     * calculated with the rulers as they were set by the last painting of
     * this axes.
     *
     * @param g graphics object of the figure pane
     */
    void paintInteractiveCursors(Graphics g) {
        if (pointCursor != null) {
            pointCursor.paintContent(g);
        }
    }

    /**
     * Checks if the drawing of this axes or any of its contained elements
     * (lines, cursors) is deprecated and needs to be redrawn. This can be: Box
     * coordinates changed (component resized) or any line reports
     * isDrawingDeprecated().
     *
     * @return true if a redraw is needed
     */
    public boolean isDrawingDeprecated() {
        // Check if box coordinates changed (resize)
        if (!java.util.Arrays.equals(boxCoordinates, oldBoxCoordinates)) {
            return true;
        }
        // Check if limits or ticks changed, for example by zooming, by
        // autoscaling or by a linked axes
        if (isRulerModifiedSincePaint()) {
            return true;
        }
        // Check all lines
        for (Line l : lines) {
            if (l.isDrawingDeprecated()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Paints this axes class and all contained elements into a FigurePanel
     * container. Intended to be called in the paint method from the awt panel
     * object where the axes system is drawn into.
     *
     * @param g Graphics object from paint method
     * @param parentWidth pixels, as float value, (float) getWidth() - 1
     * @param parentHeight pixels, as float value, (float) getHeight() - 1
     */
    public void paintContent(Graphics g,
            float parentWidth, float parentHeight) {
        // Remember the state of the rulers before any of them is read, so
        // that a change during this painting requests the next one.
        markRulersPainted();
        // Recalculate the coordinates where the box and lines shall be drawn.
        // This is done like this to prevent rounding issues and keep the pixel
        // values consistent.
        boxCoordinates[0] // upper left X
                = (int) (parentWidth * position[0]);
        boxCoordinates[1] // upper left Y
                = (int) (parentHeight * (1F - position[1] - position[3]))
                + getAdditionalXAxesHeight(parentHeight);
        boxCoordinates[2]
                = // lower right X
                (int) (parentWidth * (position[0] + position[2]));
        boxCoordinates[3]
                = // lower right Y
                (int) (parentHeight * (1F - position[1]));
        if (box.isVisible()) { // Draw the box
            if (boxCoordinates[3] - boxCoordinates[1] > 2
                    && boxCoordinates[2] - boxCoordinates[0] > 2) {
                // fill will only be painted if height and width is there
                box.setGraphicsBackground((Graphics2D) g);
                g.fillRect(boxCoordinates[0] + 1,
                        boxCoordinates[1] + 2,
                        boxCoordinates[2] - boxCoordinates[0] - 2,
                        boxCoordinates[3] - boxCoordinates[1] - 2);
            }
            box.setGraphics((Graphics2D) g);
            g.drawRect(boxCoordinates[0],
                    boxCoordinates[1],
                    boxCoordinates[2] - boxCoordinates[0],
                    boxCoordinates[3] - boxCoordinates[1]);
        }
        updateRulerCoordinates(parentHeight);

        // The grid is drawn before the rulers, so that the tick marks cover
        // it, and it stays within the frame of the box.
        if (grid) {
            xaxis.updateTickCoordinates();
            yaxis.updateTickCoordinates();
            g.setColor(gridColor);
            ((Graphics2D) g).setStroke(new BasicStroke(1F));
            for (int tickX : xaxis.tickCoordinates) {
                if (tickX <= boxCoordinates[0] || tickX >= boxCoordinates[2]) {
                    continue; // on or outside of the frame
                }
                g.drawLine(tickX, boxCoordinates[1] + 1,
                        tickX, boxCoordinates[3] - 1);
            }
            for (int tickY : yaxis.tickCoordinates) {
                if (tickY <= boxCoordinates[1] || tickY >= boxCoordinates[3]) {
                    continue; // on or outside of the frame
                }
                g.drawLine(boxCoordinates[0] + 1, tickY,
                        boxCoordinates[2] - 1, tickY);
            }
        }

        if (xaxis.isVisible()) {
            xaxis.paintContent(g);
        }
        if (yaxis.isVisible()) {
            yaxis.paintContent(g);
        }

        // Plot all known lines
        for (Line l : lines) {
            if (l.getYAxis() != yaxis) {
                continue; // skip lines of additional y axes
            }
            l.paintContent(g);
        }

        // Draw all cursors
        for (Cursor c : cursors) {
            if (c.getYAxis() != yaxis) {
                continue; // skip cursors not assigned to the y axis of this
            }
            c.paintContent(g);
        }
        
        // Draw all text objects
        for (Text t : texts) {
            if (t.getYAxis() != yaxis) {
                continue; // skip cursors not assigned to the y axis of this
            }
            t.paintContent(g);
        }

        // Save the used box coordinates for comparison.
        System.arraycopy(boxCoordinates, 0, oldBoxCoordinates, 0, 4);
    }

    /**
     * Returns the height above the box which is occupied by additional x axes.
     * The position describes the outer frame including these axes, so that the
     * upper edge of the box is moved down by this height. This class has no
     * additional x axes and returns 0.
     *
     * @param parentHeight height of the parent in pixels
     * @return height in pixels
     */
    protected int getAdditionalXAxesHeight(float parentHeight) {
        return 0;
    }

    /**
     * Passes the box coordinates of the current painting to the rulers, which
     * have to be known before any line is drawn, because the lines use the
     * rulers to calculate their pixel positions. Extensions with additional x
     * axes override this method to include them, because the lines of these
     * axes are drawn by this class.
     *
     * @param parentHeight height of the parent in pixels
     */
    protected void updateRulerCoordinates(float parentHeight) {
        // tell both rulers where they shall start and end
        xaxis.setCoordinates(boxCoordinates[0], boxCoordinates[2]);
        yaxis.setCoordinates(boxCoordinates[3], boxCoordinates[1]);
        // Read those coordinates from each others axes to get the position
        // where to draw the ruler.
        xaxis.updatePlacement(yaxis);
        yaxis.updatePlacement(xaxis);
    }

    public void xLim(float x1, float x2) {
        xaxis.setLim(x1, x2);
        xaxis.setTicks(AxisRuler.DEFAULT_TICK_NUMBER);
    }

    /**
     * Marks the limits and ticks of all rulers as painted. Extensions of this
     * class with additional rulers override this method to include them.
     */
    protected void markRulersPainted() {
        xaxis.markPainted();
        yaxis.markPainted();
    }

    /**
     * Tells whether the limits or ticks of any ruler were changed after the
     * last painting began. Extensions of this class with additional rulers
     * override this method to include them.
     *
     * @return true if a ruler changed since its last painting
     */
    protected boolean isRulerModifiedSincePaint() {
        return xaxis.isModifiedSincePaint() || yaxis.isModifiedSincePaint();
    }

    public void yLim(float y1, float y2) {
        yaxis.setLim(y1, y2);
        yaxis.setTicks(AxisRuler.DEFAULT_TICK_NUMBER);
    }

    public void xlabel(String s) {
        xaxis.setLabel(s);
    }

    public void ylabel(String s) {
        yaxis.setLabel(s);
    }

    /**
     * Autoscale the x-Axes
     */
    public void autoX() {
        float[] limits = calculateAutoXLimits(xaxis);
        if (limits != null) {
            xLim(limits[0], limits[1]);
        }
    }

    /**
     * Autoscale the y-Axes
     */
    public void autoY() {
        float[] limits = calculateAutoYLimits(yaxis);
        if (limits != null) {
            yLim(limits[0], limits[1]);
        }
    }

    /**
     * Calculates the limits which autoscaling applies to an x axis ruler in
     * the same way as calculateAutoYLimits does it for a y axis ruler.
     * Extensions of this class with more than one x axis call this method for
     * each of their rulers.
     *
     * @param ruler x axis ruler for which the lines are evaluated
     * @return {lower, upper}, or null if no line of the ruler has a finite
     * value. Identical values are padded by 1 in both directions.
     */
    protected float[] calculateAutoXLimits(XAxisRuler ruler) {
        boolean valueFound = false;
        // Float.MIN_VALUE is the smallest positive number and not the most
        // negative one, so the maximum has to start at negative infinity to
        // be found for data that lies completely below zero.
        float xMax = Float.NEGATIVE_INFINITY;
        float xMin = Float.MAX_VALUE;
        for (Line l : lines) {
            if (l.getXAxis() != ruler) {
                continue; // This line is assigned to a different ruler.
            }
            if (!l.hasXValues()) {
                continue; // Only NaN values, which have no range.
            }
            xMin = Math.min(xMin, l.getXMin());
            xMax = Math.max(xMax, l.getXMax());
            valueFound = true;
        }
        if (!valueFound) {
            return null;
        }
        return padIdenticalLimits(xMin, xMax);
    }

    /**
     * Calculates the limits which autoscaling applies to a y axis ruler. The
     * limits enclose the finite values of all lines that are assigned to this
     * ruler, whereas lines with only NaN values are skipped because they
     * have no range. Extensions of this class with more than one y axis call
     * this method for each of their rulers, so that all rulers are scaled in
     * the same way.
     *
     * @param ruler y axis ruler for which the lines are evaluated
     * @return {lower, upper}, or null if no line of the ruler has a finite
     * value. Identical values are padded by 1 in both directions, so that
     * the line is placed in the middle of the axis.
     */
    protected float[] calculateAutoYLimits(YAxisRuler ruler) {
        boolean valueFound = false;
        // Negative infinity as start value, see calculateAutoXLimits.
        float yMax = Float.NEGATIVE_INFINITY;
        float yMin = Float.MAX_VALUE;
        for (Line l : lines) {
            if (l.getYAxis() != ruler) {
                continue; // This line is assigned to a different ruler.
            }
            if (!l.hasYValues()) {
                continue; // Only NaN values, which have no range.
            }
            yMin = Math.min(yMin, l.getYMin());
            yMax = Math.max(yMax, l.getYMax());
            valueFound = true;
        }
        if (!valueFound) {
            return null;
        }
        return padIdenticalLimits(yMin, yMax);
    }

    /**
     * Widens a range without extent by 1 in both directions, because a line
     * with a constant value has no range that could be scaled and is placed in
     * the middle of the axis instead.
     */
    private static float[] padIdenticalLimits(float lower, float upper) {
        if (lower == upper) {
            return new float[]{lower - 1.0F, upper + 1.0F};
        }
        return new float[]{lower, upper};
    }

    /**
     * Set the hold state. If hold is on, addLine will add the line as an
     * additional line and no autoscaling is used. . If hold is off, each line
     * add will be the only line that's in the plot and trigger autoscale.
     *
     * @param value true - on, false - off
     */
    public void setHold(boolean value) {
        hold = value;
    }

    public boolean getHold() {
        return hold;
    }

    /**
     * Switches the grid on or off. The grid consists of gray lines on the
     * ticks of the primary x axis and of the primary y axis, which reach from
     * the tick marks to the frame of the box. Additional axes of extensions of
     * this class are not considered. The change becomes visible with the next
     * rendering of the figure.
     *
     * @param value true - on, false - off
     */
    public void setGrid(boolean value) {
        grid = value;
    }

    public boolean getGrid() {
        return grid;
    }

    /**
     * Sets the position of the axes box relative to the containing figure.
     * Position is described with float values between 0 and 1 which describe
     * the lower left position of the axis system (first two values), the width
     * and the height of the axes object.
     *
     * <p>
     * Defaults: 0.13F, 0.11F, 0.775F, 0.815F, unless an extension of this class
     * defines its own default position.
     *
     * @param position 0..3 array with x, y, width, height
     */
    public void setPosition(float[] position) {
        System.arraycopy(position, 0, this.position, 0, position.length);
    }

    /**
     * Sets the position of the axes box relative to the containing figure.
     * Position is described with float values between 0 and 1 which describe
     * the lower left position of the axis system (first two values), the width
     * and the height of the axes object.
     *
     * <p>
     * Defaults: 0.13F, 0.11F, 0.775F, 0.815F, unless an extension of this class
     * defines its own default position.
     *
     * @param x
     * @param y
     * @param width
     * @param height
     */
    public void setPosition(float x, float y, float width, float height) {
        position[0] = x;
        position[1] = y;
        position[2] = width;
        position[3] = height;
    }

    /**
     * Applies the dark theme to this axes by setting a black box background
     * and light gray axis rulers. The cursors of this axes are drawn in white
     * and the texts in the light gray of the axis rulers, which also applies
     * to cursors and texts that are added later. Lines and the surrounding
     * figure keep their colors. The change becomes visible with the next
     * rendering of the figure.
     *
     * <p>
     * LLM code generated with Claude Opus 5.5
     */
    public void setThemeDark() {
        box.setColor(THEME_DARK_BOX_BACKGROUND_COLOR);
        box.setLineColor(THEME_DARK_BOX_LINE_COLOR);
        xaxis.setColor(THEME_DARK_AXIS_RULER_COLOR);
        yaxis.setColor(THEME_DARK_AXIS_RULER_COLOR);
        gridColor = THEME_DARK_GRID_COLOR;
        themeDark = true;
        for (Cursor c : cursors) {
            c.setThemeDark();
        }
        if (pointCursor != null) {
            pointCursor.setThemeDark();
        }
        for (Text t : texts) {
            t.setThemeDark();
        }
    }

    /**
     * Applies the light theme to this axes, which restores the default colors
     * of the box, the axis rulers, the cursors and the texts. This is used to
     * revert a previously applied dark theme.
     *
     * <p>
     * LLM code generated with Claude Opus 5.5
     */
    public void setThemeLight() {
        box.setColor(THEME_LIGHT_BOX_BACKGROUND_COLOR);
        box.setLineColor(THEME_LIGHT_BOX_LINE_COLOR);
        xaxis.setColor(THEME_LIGHT_AXIS_RULER_COLOR);
        yaxis.setColor(THEME_LIGHT_AXIS_RULER_COLOR);
        gridColor = THEME_LIGHT_GRID_COLOR;
        themeDark = false;
        for (Cursor c : cursors) {
            c.setThemeLight();
        }
        if (pointCursor != null) {
            pointCursor.setThemeLight();
        }
        for (Text t : texts) {
            t.setThemeLight();
        }
    }

    public SubPlot getSubPlot() {
        return parentSubPlot;
    }

    public void setSubPlot(SubPlot parent) {
        this.parentSubPlot = parent;
    }

    /**
     * To identify if an axes object is part of the
     *
     * @param x
     * @param y
     * @return
     */
    public boolean containsPoint(int x, int y) {
        return x >= boxCoordinates[0] && x <= boxCoordinates[2]
                && y >= boxCoordinates[1] && y <= boxCoordinates[3];
    }

    /**
     * Zooms the axes by setting the limits to a box that is described by two
     * points, used for zooming when selecting a box rectangle.
     *
     * @param startX Screen coordinate (pixels)
     * @param startY Screen coordinate (pixels)
     * @param endX Screen coordinate (pixels)
     * @param endY Screen coordinate (pixels)
     */
    public void applyZoomBox(int startX, int startY, int endX, int endY) {
        float x1 = xaxis.getValueForCoordinate(startX);
        float x2 = xaxis.getValueForCoordinate(endX);
        float minX = Math.min(x1, x2);
        float maxX = Math.max(x1, x2);
        if (minX < maxX) {
            xLim(minX, maxX);
        }

        float y1 = yaxis.getValueForCoordinate(startY);
        float y2 = yaxis.getValueForCoordinate(endY);
        float minY = Math.min(y1, y2);
        float maxY = Math.max(y1, y2);
        if (minY < maxY) {
            yLim(minY, maxY);
        }
    }

    /**
     * Zooms the axes in around a given point.
     *
     * @param x Screen coordinate (pixels)
     * @param y Screen coordinate (pixels)
     * @param factor Zoom factor
     */
    public void applyZoomPoint(int x, int y, float factor) {
        float valX = xaxis.getValueForCoordinate(x);
        float valY = yaxis.getValueForCoordinate(y);
        float rangeX = (xaxis.lim[1] - xaxis.lim[0]) * factor;
        float rangeY = (yaxis.lim[1] - yaxis.lim[0]) * factor;

        float ratioX = (valX - xaxis.lim[0]) / (xaxis.lim[1] - xaxis.lim[0]);
        float ratioY = (valY - yaxis.lim[0]) / (yaxis.lim[1] - yaxis.lim[0]);

        float minX = valX - rangeX * ratioX;
        float maxX = valX + rangeX * (1 - ratioX);
        float minY = valY - rangeY * ratioY;
        float maxY = valY + rangeY * (1 - ratioY);

        if (minX < maxX) {
            xLim(minX, maxX);
        }
        if (minY < maxY) {
            yLim(minY, maxY);
        }
    }

    /**
     * Moves the drawn line plot by the given delta values by manipulating x and
     * y limits.
     *
     * @param dx
     * @param dy
     */
    public void applyPan(int dx, int dy) {
        float valDx = (float) dx * (xaxis.lim[1] - xaxis.lim[0])
                / (float) (xaxis.coordinates[1] - xaxis.coordinates[0]);
        float valY1 = yaxis.getValueForCoordinate(boxCoordinates[1]);
        float valY2 = yaxis.getValueForCoordinate(boxCoordinates[1] + dy);
        float valDy = valY2 - valY1;

        float minX = xaxis.lim[0] - valDx;
        float maxX = xaxis.lim[1] - valDx;
        float minY = yaxis.lim[0] - valDy;
        float maxY = yaxis.lim[1] - valDy;

        if (minX < maxX) {
            xLim(minX, maxX);
        }
        if (minY < maxY) {
            yLim(minY, maxY);
        }
    }
}
