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

import java.awt.Color;
import java.awt.Graphics;
import java.util.ArrayList;
import java.util.List;

/**
 * Axes system in the style of a strip chart recorder, which draws several
 * signals side by side over one common y axis.
 * <p>
 * The y axis is placed on the left side of the box and the first x axis on
 * top of it, whereas the bottom of the box has no axis. Any number of further
 * x axes can be added, which are stacked above the first one. It is therefore
 * the counterpart of MYAxes, which adds further y axes to one common x axis,
 * but it does not start with a minimum number of additional axes, so that it
 * can be used with one x axis only.
 * <p>
 * The x axes are addressed by a number in the same way as the y axes of
 * MYAxes, with 1 being the axis directly on the box and each following number
 * being the next axis above. An axis is created together with all axes below
 * it as soon as its number is used for the first time to add a line, to set
 * limits or to set a label. The methods without a number, which are inherited
 * from AbstractAxes, refer to the first x axis.
 * <p>
 * As soon as there is more than one x axis, the first five of them have an
 * identity color which is also the default color of their lines, so that a
 * line can be related to its axis. A single x axis is drawn in the ruler color
 * of the theme like the one of Axes, and its lines are told apart by the
 * default line colors instead.
 * <p>
 * The position describes the outer frame including all x axis lines, so that
 * the box gets smaller with each additional x axis.
 *
 * <p>
 * LLM code generated with Claude Opus 5.6
 *
 * @author Viktor Alexander Hartung
 */
public class ChartRecorder extends AbstractAxes {

    /**
     * Default position, which leaves more space above the frame than the one
     * of AbstractAxes, because the tick labels and the label of the uppermost
     * x axis are drawn there, and less space below, where there is no axis.
     */
    private static final float[] DEFAULT_POSITION
            = new float[]{0.13F, 0.05F, 0.775F, 0.85F};

    /**
     * Distance in pixels between two x axis lines, which provides the space
     * for the tick labels and the label of the lower axis and for the tick
     * marks of the upper one. It is independent of the figure size, because
     * the height of the texts is, too.
     */
    private static final int X_AXIS_SPACING = 40;

    /**
     * Maximum share of the frame height which the additional x axes occupy.
     * They are moved together in a figure which is too small for the regular
     * spacing, so that there is always some space left for the box.
     */
    private static final float MAX_ADDITIONAL_AXES_SHARE = 0.5F;

    /**
     * All x axes above the first one, beginning with the second x axis on
     * index 0. The list is empty until an axis number greater than 1 is used.
     */
    private final List<XAxisRuler> additionalXAxes = new ArrayList<>();

    public ChartRecorder() {
        System.arraycopy(DEFAULT_POSITION, 0, position, 0, position.length);
        xaxis.setLocation("top");
    }

    /**
     * Returns the ruler of an x axis and creates it together with all missing
     * axes below it if it does not exist yet.
     *
     * @param target axis number, beginning with 1
     */
    private XAxisRuler getOrCreateXAxis(int target) {
        if (target < 1) {
            throw new IllegalArgumentException("Invalid axes number.");
        }
        if (target == 1) {
            return xaxis;
        }
        if (target - 2 >= additionalXAxes.size()) {
            while (target - 2 >= additionalXAxes.size()) {
                XAxisRuler ruler = new XAxisRuler();
                ruler.setLocation("top");
                additionalXAxes.add(ruler);
            }
            updateXAxesColors();
        }
        return additionalXAxes.get(target - 2);
    }

    /**
     * Colors all x axes with their identity color, whereas a single x axis
     * and the axes beyond the available identity colors get the ruler color of
     * the theme. The y axis is used as the reference for that color, because
     * it never has an identity color in this class.
     */
    private void updateXAxesColors() {
        if (additionalXAxes.isEmpty()) {
            xaxis.setColor(yaxis.getColor());
            return;
        }
        xaxis.setColor(getDefaultLineColor(0));
        for (int idx = 0; idx < additionalXAxes.size(); idx++) {
            Color color = getDefaultLineColor(idx + 1);
            if (color == null) {
                color = yaxis.getColor();
            }
            additionalXAxes.get(idx).setColor(color);
        }
    }

    /**
     * Adds a line object to the specified x axis. As with the other axes
     * systems, the line replaces all lines of all axes if hold is off, so that
     * hold has to be switched on to display more than one line. A line for the
     * sixth or a further x axis should have a color set, because no identity
     * color exists for these axes and the line is drawn in blue otherwise.
     *
     * @param target axis number, with 1 being the x axis directly on the box
     * and 2 and more being the x axes above it
     * @param l line to add
     */
    public void addLine(int target, Line l) {
        addLine(l, getOrCreateXAxis(target));
    }

    /**
     * Adds the line like the parent class does and tells it that its time runs
     * along the y axis, which the line has to know to combine dense points.
     */
    @Override
    protected void addLine(Line l, XAxisRuler xRuler) {
        super.addLine(l, xRuler);
        l.setTimeOnYAxis(true);
    }

    /**
     * Returns the identity color of the x axis if there are several x axes,
     * and the color by the order of adding otherwise.
     */
    @Override
    protected Color getNewLineColor(XAxisRuler xRuler) {
        if (additionalXAxes.isEmpty()) {
            return super.getNewLineColor(xRuler);
        }
        // The index is -1 for the first x axis, which is not in the list.
        return getDefaultLineColor(additionalXAxes.indexOf(xRuler) + 1);
    }

    /**
     * Sets the limits of the specified x axis.
     *
     * @param target axis number, see addLine
     * @param x1 lower limit
     * @param x2 upper limit
     */
    public void xLim(int target, float x1, float x2) {
        XAxisRuler ruler = getOrCreateXAxis(target);
        ruler.setLim(x1, x2);
        ruler.setTicks(AxisRuler.DEFAULT_TICK_NUMBER);
    }

    /**
     * Sets the label of the specified x axis, which is drawn above its tick
     * labels.
     *
     * @param target axis number, see addLine
     * @param s label, or null to remove it
     */
    public void xlabel(int target, String s) {
        getOrCreateXAxis(target).setLabel(s);
    }

    /**
     * Autoscales all x axes, each of them to its own lines.
     */
    @Override
    public void autoX() {
        super.autoX();
        for (int idx = 0; idx < additionalXAxes.size(); idx++) {
            autoX(idx + 2);
        }
    }

    /**
     * Autoscales the given x axis. An axis which does not exist yet is not
     * created by this call.
     *
     * @param target axis number, see addLine
     */
    public void autoX(int target) {
        if (target > additionalXAxes.size() + 1) {
            return;
        }
        float[] limits = calculateAutoXLimits(getOrCreateXAxis(target));
        if (limits != null) {
            xLim(target, limits[0], limits[1]);
        }
    }

    /**
     * Applies the dark theme like the parent class does, but restores the
     * identity colors of the x axes afterwards.
     */
    @Override
    public void setThemeDark() {
        super.setThemeDark();
        updateXAxesColors();
    }

    /**
     * Applies the light theme like the parent class does, but restores the
     * identity colors of the x axes afterwards.
     */
    @Override
    public void setThemeLight() {
        super.setThemeLight();
        updateXAxesColors();
    }

    /**
     * Returns the distance between two x axis lines, which is the regular
     * spacing unless the additional axes would exceed their maximum share of
     * the frame height.
     *
     * @param parentHeight height of the parent in pixels
     * @return distance in pixels
     */
    private int getXAxisSpacing(float parentHeight) {
        if (additionalXAxes.isEmpty()) {
            return X_AXIS_SPACING;
        }
        float available = parentHeight * position[3]
                * MAX_ADDITIONAL_AXES_SHARE / (float) additionalXAxes.size();
        return (int) Math.min((float) X_AXIS_SPACING, available);
    }

    @Override
    protected int getAdditionalXAxesHeight(float parentHeight) {
        return getXAxisSpacing(parentHeight) * additionalXAxes.size();
    }

    @Override
    protected void updateRulerCoordinates(float parentHeight) {
        super.updateRulerCoordinates(parentHeight);
        int spacing = getXAxisSpacing(parentHeight);
        for (int idx = 0; idx < additionalXAxes.size(); idx++) {
            XAxisRuler ruler = additionalXAxes.get(idx);
            ruler.setCoordinates(boxCoordinates[0], boxCoordinates[2]);
            ruler.setPlacement(boxCoordinates[1] - spacing * (idx + 1));
        }
    }

    @Override
    public void paintContent(Graphics g,
            float parentWidth, float parentHeight) {
        // The lines of all x axes are drawn by the parent class, because all
        // of them use the primary y axis.
        super.paintContent(g, parentWidth, parentHeight);
        for (XAxisRuler ruler : additionalXAxes) {
            ruler.paintContent(g);
        }
    }

    @Override
    protected void markRulersPainted() {
        super.markRulersPainted();
        for (XAxisRuler ruler : additionalXAxes) {
            ruler.markPainted();
        }
    }

    @Override
    protected boolean isRulerModifiedSincePaint() {
        if (super.isRulerModifiedSincePaint()) {
            return true;
        }
        for (XAxisRuler ruler : additionalXAxes) {
            if (ruler.isModifiedSincePaint()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void applyZoomBox(int startX, int startY, int endX, int endY) {
        super.applyZoomBox(startX, startY, endX, endY);
        for (int idx = 0; idx < additionalXAxes.size(); idx++) {
            XAxisRuler ruler = additionalXAxes.get(idx);
            float x1 = ruler.getValueForCoordinate(startX);
            float x2 = ruler.getValueForCoordinate(endX);
            float minX = Math.min(x1, x2);
            float maxX = Math.max(x1, x2);
            if (minX < maxX) {
                xLim(idx + 2, minX, maxX);
            }
        }
    }

    @Override
    public void applyZoomPoint(int x, int y, float factor) {
        super.applyZoomPoint(x, y, factor);
        for (int idx = 0; idx < additionalXAxes.size(); idx++) {
            XAxisRuler ruler = additionalXAxes.get(idx);
            float valX = ruler.getValueForCoordinate(x);
            float minX = valX - (valX - ruler.lim[0]) * factor;
            float maxX = valX + (ruler.lim[1] - valX) * factor;
            if (minX < maxX) {
                xLim(idx + 2, minX, maxX);
            }
        }
    }

    @Override
    public void applyPan(int dx, int dy) {
        super.applyPan(dx, dy);
        for (int idx = 0; idx < additionalXAxes.size(); idx++) {
            XAxisRuler ruler = additionalXAxes.get(idx);
            float valDx = ruler.getValueForCoordinate(boxCoordinates[0] + dx)
                    - ruler.getValueForCoordinate(boxCoordinates[0]);
            float minX = ruler.lim[0] - valDx;
            float maxX = ruler.lim[1] - valDx;
            if (minX < maxX) {
                xLim(idx + 2, minX, maxX);
            }
        }
    }
}
