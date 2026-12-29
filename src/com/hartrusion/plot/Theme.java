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

/**
 * Collects all colors with which a figure is drawn, so that the appearance can
 * be exchanged as a whole.
 * <p>
 * A theme is applied with setTheme to a figure, which passes it on to its axes
 * and legends, or to a single axes or legend. All of them only keep a reference
 * to the theme and ask it for the colors when they are painted, so that one
 * instance can be shared by any number of figures.
 * <p>
 * An own theme is created by extending this class and assigning the protected
 * color fields in the constructor. Fields which are not assigned keep the
 * colors of the light theme. The colors must not be changed after the theme was
 * applied, because the figures do not notice such a change.
 *
 * @author Viktor Alexander Hartung
 */
public class Theme {

    /**
     * Default theme with black axes on a white box, as known from Matlab.
     */
    public static final Theme LIGHT = new Theme();

    /**
     * Theme with light gray axes on a black box.
     */
    public static final Theme DARK = createDark();

    /**
     * Background of the figure around the axes boxes. The value null lets the
     * figure show the background of its parent component, which usually comes
     * from the look and feel.
     */
    protected Color figureBackgroundColor = null;

    protected Color boxBackgroundColor = Color.WHITE;

    /**
     * Color of the frame around the box.
     */
    protected Color boxLineColor = Color.LIGHT_GRAY;

    protected Color gridColor = Color.LIGHT_GRAY;

    /**
     * Color of the axis rulers with their ticks, tick labels and axis labels,
     * as long as a ruler is not colored to identify its lines.
     */
    protected Color rulerColor = Color.BLACK;

    /**
     * Color of the text objects which are placed in the box.
     */
    protected Color textColor = Color.BLACK;

    /**
     * Color of the crosshair and of the x cursors.
     */
    protected Color cursorColor = Color.BLACK;

    /**
     * Background of the legend and of the value boxes of the cursors.
     */
    protected Color legendBackgroundColor = Color.WHITE;

    protected Color legendBorderColor = Color.BLACK;

    protected Color legendTextColor = Color.BLACK;

    /**
     * Colors of the lines in the order of their series index, which is the
     * ColorOrder of Matlab. Axes systems with several axes of the same
     * direction also color these axes with it. At least one color is required.
     */
    protected Color[] colorOrder = {
        Color.BLUE,
        new Color(0, 127, 0), // dark green
        Color.RED,
        new Color(128, 128, 0), // dark yellow
        new Color(128, 0, 128) // violet
    };

    private static Theme createDark() {
        Color lightGray = new Color(192, 192, 192);
        Theme dark = new Theme();
        dark.figureBackgroundColor = new Color(0x44, 0x44, 0x44);
        dark.boxBackgroundColor = Color.BLACK;
        dark.boxLineColor = new Color(128, 128, 128);
        dark.gridColor = new Color(64, 64, 64);
        dark.rulerColor = lightGray;
        dark.textColor = lightGray;
        dark.cursorColor = Color.WHITE;
        dark.legendBackgroundColor = Color.BLACK;
        dark.legendBorderColor = lightGray;
        dark.legendTextColor = lightGray;
        return dark;
    }

    public Color getFigureBackgroundColor() {
        return figureBackgroundColor;
    }

    public Color getBoxBackgroundColor() {
        return boxBackgroundColor;
    }

    public Color getBoxLineColor() {
        return boxLineColor;
    }

    public Color getGridColor() {
        return gridColor;
    }

    public Color getRulerColor() {
        return rulerColor;
    }

    public Color getTextColor() {
        return textColor;
    }

    public Color getCursorColor() {
        return cursorColor;
    }

    public Color getLegendBackgroundColor() {
        return legendBackgroundColor;
    }

    public Color getLegendBorderColor() {
        return legendBorderColor;
    }

    public Color getLegendTextColor() {
        return legendTextColor;
    }

    /**
     * Returns the color of a line. The colors are used again from the
     * beginning if there are more lines than colors.
     *
     * @param seriesIndex series index of the line, beginning with 1
     * @return color of the line
     */
    public Color getLineColor(int seriesIndex) {
        return colorOrder[(seriesIndex - 1) % colorOrder.length];
    }

    /**
     * Returns the color of an axis ruler which identifies its lines by color.
     * Rulers beyond the number of line colors get the regular ruler color,
     * because a repeated color would not identify them.
     *
     * @param number number of the axis, beginning with 1
     * @return color of the axis ruler
     */
    public Color getAxisColor(int number) {
        if (number > colorOrder.length) {
            return rulerColor;
        }
        return colorOrder[number - 1];
    }
}
