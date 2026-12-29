# JMPlot
A 2D line plot library for AWT/Swing GUI, inspired by GNU Octave and legacy 
MATLAB look and feel and syntax.

This was developed for the use in the RBMK simulator project and adapted to this 
purpose. While aiming to use similar function names for convenience, it lacks 
major in-detail functionalities and has some other functions that are not 
present in the original plot.

![Example](images/ExamplePlotMY.png)

The package can be used in two ways. Either it can be implemented in AWT or 
Swing GUI or, using the VisualizeData static classes, a plot command can be 
placed anywhere and will behave like it does in traditional beginners .m 
script files. This provides some kind of poor man's debugging.

## Themes
All colors of a figure are defined by a `Theme` object. The themes `Theme.LIGHT`
and `Theme.DARK` are provided, and an own theme is created by extending the 
class `Theme` and assigning its color fields in the constructor. A theme is 
applied with `theme("dark")` or `theme(new MyTheme())` to the current figure, or 
with `figure.setTheme(...)` to a figure in a GUI, and can be changed at any 
time. 

Lines get their color from the color order of the theme by their series index,
so that they change it together with the theme. A color which was set with 
`setLineColor` is kept.

The font size of all figures is set with `AbstractAxes.fontSize`.