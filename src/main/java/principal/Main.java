package principal;

import com.formdev.flatlaf.FlatLightLaf;
import controlador.ControladorContactos;
import vista.VistaContactos;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        // Inicializar tema visual moderno FlatLaf antes de crear componentes Swing
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception ex) {
            System.err.println("No se pudo inicializar FlatLaf: " + ex.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            VistaContactos vista = new VistaContactos();
            new ControladorContactos(vista);
            vista.setVisible(true);
        });
    }
}