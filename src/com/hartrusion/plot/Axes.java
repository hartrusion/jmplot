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

import java.awt.Graphics;
import java.util.ArrayList;
import java.util.List;

/**
 * Axes system of a classic line plot with the x axis at the bottom and the y
 * axis on the left side of the box.
 * <p>
 * It adds the features to the parent class which require that all lines share
 * the same x axis. These are the x cursors, which mark the values of all lines
 * at one x value, and the limit listeners, which allow XAxisLink to zoom
 * several axes with the same x values together. The extensions YYAxes and
 * MYAxes keep the single x axis and add further y axes.
 *
 * @author Viktor Alexander Hartung
 */
public class Axes extends AbstractAxes {

    /**
     * The subplot this axes is assigned to, if it is existing. Can be null if
     * the axes is not being managed by a subplot.
     */
    private SubPlot parentSubPlot;

    /**
     * Listeners which are notified when the x axis limits are set, mainly
     * used by XAxisLink to zoom several axes together.
     */
    private final List<AxesLimitListener> limitListeners = new ArrayList<>();

    /**
     * Vertical cursors of the cursor modes X_CURSOR and X_CURSOR_DUAL, which
     * hold one or two cursors, in the order in which they were created.
     */
    private final List<XCursor> xCursors = new ArrayList<>();

    /**
     * Value box which shows the distance between two x cursors.
     */
    private final ValueBox xCursorDeltaBox = new ValueBox();

    /**
     * Listeners which are notified when the user inserts or moves an x
     * cursor with the mouse, mainly used by applications to synchronize the
     * x cursors of several axes.
     */
    private final List<XCursorListener> xCursorListeners = new ArrayList<>();

    /**
     * Distance between the upper edge of the box and the value box with the
     * delta x of two x cursors, which places it below the cursor handles.
     */
    private static final int X_CURSOR_DELTA_BOX_OFFSET
            = XCursor.HANDLE_HEIGHT + 3;

    /**
     * Adds a line like the parent class does and makes this axes the current
     * axes of VisualizeData, whose plot commands only work with this kind of
     * axes.
     */
    @Override
    protected void addLine(Line l, XAxisRuler xRuler) {
        super.addLine(l, xRuler);
        VisualizeData.setCurrentAxes(this);
    }

    @Override
    protected boolean isCursorModeSupported(CursorMode mode) {
        return super.isCursorModeSupported(mode)
                || mode == CursorMode.X_CURSOR
                || mode == CursorMode.X_CURSOR_DUAL;
    }

    /**
     * Removes the point cursor and the x cursors which were created by
     * clicks in the current cursor mode, while the mode itself stays active.
     * Cursors added with addCursor or setCursor are not affected.
     */
    @Override
    public void clearInteractiveCursors() {
        super.clearInteractiveCursors();
        xCursors.clear();
    }

    /**
     * Returns the x values of the x cursors in the order in which they were
     * created.
     *
     * @return array with zero, one or two values
     */
    public float[] getXCursorValues() {
        float[] values = new float[xCursors.size()];
        for (int idx = 0; idx < values.length; idx++) {
            values[idx] = xCursors.get(idx).getX();
        }
        return values;
    }

    /**
     * Sets the x cursors to the given values, which is used to synchronize
     * the x cursors of several axes as explained in XCursorListener. If the
     * number of values equals the number of existing x cursors, the cursors
     * are moved, so that no objects are created while a synchronized cursor
     * is dragged. Otherwise the x cursors are replaced, whereby values beyond
     * the number of cursors of the cursor mode are ignored. The x cursor
     * listeners are not notified, and the figure has to be painted again by
     * the caller.
     *
     * @param values x values in the order of getXCursorValues, an empty
     * array removes all x cursors
     */
    public void setXCursorValues(float... values) {
        if (values.length == xCursors.size()) {
            for (int idx = 0; idx < values.length; idx++) {
                xCursors.get(idx).setX(values[idx]);
            }
            return;
        }
        xCursors.clear();
        for (float x : values) {
            addXCursor(x);
        }
    }

    /**
     * Adds a listener which is notified when the user inserts or moves an x
     * cursor with the mouse. XCursorListener explains how such a listener
     * synchronizes the x cursors of several axes.
     *
     * @param listener listener to add, which is added only once
     */
    public void addXCursorListener(XCursorListener listener) {
        if (!xCursorListeners.contains(listener)) {
            xCursorListeners.add(listener);
        }
    }

    public void removeXCursorListener(XCursorListener listener) {
        xCursorListeners.remove(listener);
    }

    private void notifyXCursorListeners() {
        // Iterate over a copy, since a listener may remove itself.
        for (XCursorListener listener : new ArrayList<>(xCursorListeners)) {
            listener.xCursorsChanged(this);
        }
    }

    /**
     * Inserts an x cursor in the x cursor modes and leaves all other modes to
     * the parent class.
     */
    @Override
    boolean handleCursorClick(int px, int py) {
        if (getCursorMode() != CursorMode.X_CURSOR
                && getCursorMode() != CursorMode.X_CURSOR_DUAL) {
            return super.handleCursorClick(px, py);
        }
        if (!addXCursor(xaxis.getValueForCoordinate(px))) {
            return false;
        }
        notifyXCursorListeners();
        return true;
    }

    /**
     * Inserts an x cursor at an x value, just as a click at this value
     * would do it. Applications use it to restore cursors after they created
     * the axes again. The cursor is only inserted if the cursor mode is
     * X_CURSOR or X_CURSOR_DUAL and the number of x cursors of the mode, one
     * or two, is not reached yet.
     *
     * @param x value on the x axis
     * @return true if a cursor was inserted
     */
    public boolean addXCursor(float x) {
        int maxCount = 0;
        if (getCursorMode() == CursorMode.X_CURSOR) {
            maxCount = 1;
        } else if (getCursorMode() == CursorMode.X_CURSOR_DUAL) {
            maxCount = 2;
        }
        if (xCursors.size() >= maxCount) {
            return false;
        }
        XCursor c = new XCursor();
        c.initComponent(xaxis, yaxis);
        if (themeDark) {
            c.setThemeDark();
        } else {
            c.setThemeLight();
        }
        c.setX(x);
        xCursors.add(c);
        return true;
    }

    /**
     * Returns the x cursor whose triangle handle lies at a pixel. Called from
     * the figure pane on a mouse press and on mouse movements to find a
     * cursor that can be dragged.
     *
     * @param px horizontal pixel position of the mouse
     * @param py vertical pixel position of the mouse
     * @return x cursor, or null if no handle is hit
     */
    @Override
    XCursor findXCursorHandle(int px, int py) {
        // The last cursor is painted on top, so it is found first.
        for (int idx = xCursors.size() - 1; idx >= 0; idx--) {
            if (xCursors.get(idx).isHandleHit(px, py)) {
                return xCursors.get(idx);
            }
        }
        return null;
    }

    /**
     * Moves an x cursor to the x value of a pixel, which is limited to the
     * box so that the cursor cannot be dragged out of sight. Called from the
     * figure pane while the handle of the cursor is dragged.
     *
     * @param c x cursor to move
     * @param px horizontal pixel position of the mouse
     */
    @Override
    void moveXCursor(XCursor c, int px) {
        int limited = Math.max(xaxis.getCoordinateLineStart(),
                Math.min(xaxis.getCoordinateLineEnd(), px));
        c.setX(xaxis.getValueForCoordinate(limited));
        notifyXCursorListeners();
    }

    /**
     * Paints the x cursors and the delta x of two x cursors in addition to the
     * point cursor of the parent class.
     *
     * @param g graphics object of the figure pane
     */
    @Override
    void paintInteractiveCursors(Graphics g) {
        for (XCursor c : xCursors) {
            c.paintContent(g, lines);
        }
        if (xCursors.size() == 2) {
            paintXCursorDelta(g);
        }
        super.paintInteractiveCursors(g);
    }

    /**
     * Paints the distance between the two x cursors in a value box at the
     * top of the box, centered between both cursors. The positions are
     * limited to the box, so that the box stays visible while one cursor is
     * outside of the current limits.
     */
    private void paintXCursorDelta(Graphics g) {
        float x1 = xCursors.get(0).getX();
        float x2 = xCursors.get(1).getX();
        int left = xaxis.getCoordinateLineStart();
        int right = xaxis.getCoordinateLineEnd();
        int px1 = Math.max(left, Math.min(right, xaxis.getCoordinateValue(x1)));
        int px2 = Math.max(left, Math.min(right, xaxis.getCoordinateValue(x2)));
        if (px1 == px2 && (px1 == left || px1 == right)) {
            return; // both cursors are outside on the same side
        }
        String text = "ΔX = " + xaxis.formatCursorValue(Math.abs(x2 - x1));
        int width = xCursorDeltaBox.getSize(g, text).width;
        xCursorDeltaBox.paint(g, text, (px1 + px2) / 2 - width / 2,
                yaxis.getCoordinateLineEnd() + X_CURSOR_DELTA_BOX_OFFSET);
    }

    /**
     * Sets the limits of the x axis and notifies the limit listeners, so that
     * linked axes follow every change regardless of its origin.
     */
    @Override
    public void xLim(float x1, float x2) {
        super.xLim(x1, x2);
        // Iterate over a copy, since a listener may remove itself.
        for (AxesLimitListener listener : new ArrayList<>(limitListeners)) {
            listener.xLimChanged(this, x1, x2);
        }
    }

    /**
     * Adds a listener which is notified each time the x axis limits are set.
     *
     * @param listener Listener to add, which is added only once.
     */
    public void addLimitListener(AxesLimitListener listener) {
        if (!limitListeners.contains(listener)) {
            limitListeners.add(listener);
        }
    }

    public void removeLimitListener(AxesLimitListener listener) {
        limitListeners.remove(listener);
    }

    public SubPlot getSubPlot() {
        return parentSubPlot;
    }

    public void setSubPlot(SubPlot parent) {
        this.parentSubPlot = parent;
    }

    /**
     * Returns the share of the parent width which is occupied by additional
     * y axes left of the box. The position of an axes object with such axes
     * describes the outer frame including them, so that the box is narrower
     * and placed further right than the position says. Code which stacks
     * several figures can use this value to place the boxes of axes with a
     * different number of y axes exactly above each other. This class has no
     * additional y axes and returns 0.
     *
     * <p>
     * LLM code generated with Claude Opus 5.5
     *
     * @return share of the parent width between 0 and 1
     */
    public float getAdditionalYAxesShare() {
        return 0F;
    }

    /**
     * Returns the share of the given parent width which is occupied by
     * additional y axes left of the box. Axes with a spacing between these
     * axes that is limited in pixels have a share that depends on the width,
     * which allows code that stacks figures to calculate the share for the
     * width it is about to paint with. This class has no additional y axes and
     * returns 0.
     *
     * @param parentWidth width of the parent in pixels
     * @return share of the parent width between 0 and 1
     */
    public float getAdditionalYAxesShare(float parentWidth) {
        return 0F;
    }

    /**
     * Applies the dark theme like the parent class does and additionally
     * passes it on to the x cursors.
     *
     * <p>
     * LLM code generated with Claude Opus 5.6
     */
    @Override
    public void setThemeDark() {
        super.setThemeDark();
        for (XCursor c : xCursors) {
            c.setThemeDark();
        }
        xCursorDeltaBox.setThemeDark();
    }

    /**
     * Applies the light theme like the parent class does and additionally
     * passes it on to the x cursors.
     *
     * <p>
     * LLM code generated with Claude Opus 5.6
     */
    @Override
    public void setThemeLight() {
        super.setThemeLight();
        for (XCursor c : xCursors) {
            c.setThemeLight();
        }
        xCursorDeltaBox.setThemeLight();
    }
}
