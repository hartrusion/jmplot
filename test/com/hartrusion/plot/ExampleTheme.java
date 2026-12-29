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

import static com.hartrusion.plot.VisualizeData.*;
import java.awt.Color;

/**
 * Creates a simple XY line plot with two lines and a legend and applies the
 * dark theme to it so that the black box background, the light gray axis
 * rulers, the dark legend, the white cursor and the light gray text can be
 * checked visually. The cursor and the text are set after the theme to check
 * that later added objects follow the theme of the axes. A second figure shows
 * the same plot with an own theme, which is defined at the end of this class.
 *
 * <p>
 * LLM code generated with Claude Opus 5.5
 *
 * @author Viktor Alexander Hartung
 */
public class ExampleTheme {

    public static void main(String[] args) {
        float[] xdata = new float[50];
        float[] ydata = new float[50];
        float[] ydata2 = new float[50];
        for (int idx = 0; idx < xdata.length; idx++) {
            xdata[idx] = 0.1F * (float) idx;
            ydata[idx] = (float) Math.sin((double) xdata[idx]);
            ydata2[idx] = (float) Math.cos((double) xdata[idx]);
        }

        plotWithTheme(Theme.DARK, xdata, ydata, ydata2);
        figure();
        plotWithTheme(new BlueprintTheme(), xdata, ydata, ydata2);
    }

    private static void plotWithTheme(Theme theme, float[] xdata,
            float[] ydata, float[] ydata2) {
        plot(xdata, ydata);
        hold("on");
        plot(xdata, ydata2);
        xlabel("X label");
        ylabel("Y label");
        legend("Sine", "Cosine");
        theme(theme);
        gca().setCursor(2.5F, 0.6F);
        text(2.6F, 0.6F, "Cursor");
    }

    /**
     * Example of an own theme, which draws light lines on a blue background
     * like a blueprint. Colors which are not assigned here would be those of
     * the light theme.
     */
    private static class BlueprintTheme extends Theme {

        BlueprintTheme() {
            Color paper = new Color(0x1F, 0x3F, 0x77);
            Color ink = new Color(0xE6, 0xEE, 0xFA);
            figureBackgroundColor = paper;
            boxBackgroundColor = paper;
            boxLineColor = ink;
            gridColor = new Color(0x4A, 0x68, 0x9C);
            rulerColor = ink;
            textColor = ink;
            cursorColor = Color.WHITE;
            legendBackgroundColor = paper;
            legendBorderColor = ink;
            legendTextColor = ink;
            colorOrder = new Color[]{
                Color.WHITE,
                new Color(0xFF, 0xD1, 0x66),
                new Color(0x8F, 0xE3, 0xB0)
            };
        }
    }
}
