package com.petpal.ui.util;
import java.awt.*;
import java.awt.event.*;
import java.util.function.Consumer;
import static com.petpal.util.Theme.Startup.*;
public final class Breakpoints extends ComponentAdapter {
 public enum Size { COMPACT, MEDIUM, WIDE }
 private final Component panel; private final Consumer<Size> change; private Size current;
 public Breakpoints(Component panel, Consumer<Size> change) { this.panel=panel; this.change=change; panel.addComponentListener(this); javax.swing.SwingUtilities.invokeLater(this::update); }
 public Size current() { return current; }
 public void componentResized(ComponentEvent e) { update(); }
 private void update() { Size next=panel.getWidth()<COMPACT_WIDTH?Size.COMPACT:panel.getWidth()<WIDE_WIDTH?Size.MEDIUM:Size.WIDE; if(next!=current){current=next;change.accept(next);} }
}
