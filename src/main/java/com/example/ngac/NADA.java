package com.example.ngac;

import com.example.ngac.gui.MainWindow;

import javax.swing.*;

/** NADA, NGAC Anomaly Detection Analyzer: starts the window. */
public final class NADA {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); } catch (Exception e) { /* default look */ }
            new MainWindow().setVisible(true);
        });
    }
}
