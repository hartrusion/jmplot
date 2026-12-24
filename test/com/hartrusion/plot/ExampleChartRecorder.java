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

/**
 * Shows a ChartRecorder with three x axes, which displays three signals with
 * different units over a common time on the y axis. The program argument "dark"
 * applies the dark theme.
 *
 * <p>
 * LLM code generated with Claude Opus 5.6
 *
 * @author Viktor Alexander Hartung
 */
public class ExampleChartRecorder {

    public static void main(String[] args) {
        float[] time = new float[300];
        float[] temperature = new float[time.length];
        float[] pressure = new float[time.length];
        float[] flow = new float[time.length];
        for (int idx = 0; idx < time.length; idx++) {
            time[idx] = 0.2F * (float) idx;
            temperature[idx] = 180F
                    + 60F * (float) Math.sin(0.15 * (double) time[idx]);
            pressure[idx] = 65F
                    + 4F * (float) Math.cos(0.4 * (double) time[idx]);
            flow[idx] = 1200F
                    * (1F - (float) Math.exp(-0.08 * (double) time[idx]));
        }

        ChartRecorder recorder = new ChartRecorder();
        recorder.setHold(true);
        recorder.addLine(1, createLine(temperature, time, "Temperature"));
        recorder.addLine(2, createLine(pressure, time, "Pressure"));
        recorder.addLine(3, createLine(flow, time, "Flow"));
        recorder.xlabel(1, "Temperature (°C)");
        recorder.xlabel(2, "Pressure (bar)");
        recorder.xlabel(3, "Flow (kg/s)");
        recorder.ylabel("Time (s)");
        recorder.autoX();
        recorder.autoY();
        // Limits can also be set for each x axis individually.
        recorder.xLim(3, 0F, 1500F);
        recorder.setGrid(true);
        recorder.setCursorMode(CursorMode.POINT_CURSOR);

        Legend legend = new Legend();
        for (int number = 1; number <= 3; number++) {
            legend.addLine(recorder.getLine(number));
        }
        legend.setLocationInsideAxes(recorder);
        legend.setPlacement(Placement.South);
        legend.setColumns(3);

        // The new figure contains no axes besides the recorder, because the
        // default axes is removed by clear.
        Figure figure = VisualizeData.figure();
        figure.clear();
        figure.addAxes(recorder);
        figure.addLegend(legend);

        if (args.length > 0 && args[0].equals("dark")) {
            recorder.setThemeDark();
            legend.setThemeDark();
            figure.setThemeDark();
        }
    }

    /**
     * Creates a line whose signal values are drawn in x direction, while the
     * time runs along the y axis.
     */
    private static Line createLine(float[] signal, float[] time,
            String label) {
        Line line = new Line();
        line.setData(signal, time);
        line.setLabel(label);
        return line;
    }
}
