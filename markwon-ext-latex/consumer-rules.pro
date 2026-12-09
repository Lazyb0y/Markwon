# The LaTeX library reads the names of its commands, environments and the classes that hold
# them from its settings, and finds them by reflection. Without these rules a minified app
# can't parse a formula that uses one of them, as a matrix.
-keep class org.scilab.forge.jlatexmath.** { *; }
