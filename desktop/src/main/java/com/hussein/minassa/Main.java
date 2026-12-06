package com.hussein.minassa;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;

public final class Main {
  private Main() {}
  public static void main(String[] args) {
    FlatLightLaf.setup();
    UIManager.put("Component.arc", 14);
    UIManager.put("Button.arc", 12);
    UIManager.put("TextComponent.arc", 12);
    SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
  }
}