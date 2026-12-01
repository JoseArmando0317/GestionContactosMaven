package controlador;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import modelo.Contacto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vista.VistaContactos;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

public class ControladorContactos {
    // Logger de SLF4J/Logback (Biblioteca externa integrada para auditoría y mantenimiento)
    private static final Logger logger = LoggerFactory.getLogger(ControladorContactos.class);

    private final VistaContactos vista;
    private final ObjectMapper objectMapper;

    // Candados para sincronizar la edición de contactos y la escritura de archivos
    private final Object lockEdicion = new Object();
    private final Object lockArchivo = new Object();
    private final ReentrantLock bloqueoEdicion = new ReentrantLock();

    public ControladorContactos(VistaContactos vista) {
        this.vista = vista;
        // Configuración de Jackson con formato legible (indentación)
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);

        logger.info("Aplicación Gestión de Contactos iniciada correctamente.");
        inicializarEventos();
    }

    private void inicializarEventos() {
        // Búsqueda en segundo plano con SwingWorker para no congelar la interfaz
        vista.txtFiltro.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                String texto = vista.txtFiltro.getText().trim();

                SwingWorker<RowFilter<Object, Object>, Void> worker = new SwingWorker<>() {
                    @Override
                    protected RowFilter<Object, Object> doInBackground() {
                        if (texto.isEmpty()) {
                            return null;
                        }
                        return RowFilter.regexFilter("(?i)" + texto);
                    }

                    @Override
                    protected void done() {
                        try {
                            vista.sorter.setRowFilter(get());
                        } catch (Exception ex) {
                            logger.error("Error al filtrar contactos", ex);
                        }
                    }
                };
                worker.execute();
            }
        });

        // Al seleccionar una fila de la tabla, se cargan sus datos en los campos para editar
        vista.tablaContactos.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int filaVista = vista.tablaContactos.getSelectedRow();
                if (filaVista >= 0) {
                    int filaModelo = vista.tablaContactos.convertRowIndexToModel(filaVista);
                    vista.txtNombre.setText(vista.modeloTabla.getValueAt(filaModelo, 0).toString());
                    vista.txtTelefono.setText(vista.modeloTabla.getValueAt(filaModelo, 1).toString());
                    vista.txtCorreo.setText(vista.modeloTabla.getValueAt(filaModelo, 2).toString());
                }
            }
        });

        vista.btnExportar.addActionListener(e -> exportarCSV());
        vista.btnExportarJson.addActionListener(e -> exportarJSON());
        vista.btnImportarJson.addActionListener(e -> importarJSON());
        vista.btnGuardar.addActionListener(e -> guardarContacto());
        vista.btnEditar.addActionListener(e -> editarContacto());

        vista.menuEliminar.addActionListener(e -> {
            int filaSeleccionada = vista.tablaContactos.getSelectedRow();
            if (filaSeleccionada >= 0) {
                int filaModelo = vista.tablaContactos.convertRowIndexToModel(filaSeleccionada);
                String nombreEliminado = vista.modeloTabla.getValueAt(filaModelo, 0).toString();
                synchronized (lockEdicion) {
                    vista.modeloTabla.removeRow(filaModelo);
                }
                logger.info("Contacto eliminado: {}", nombreEliminado);
                mostrarNotificacion("Contacto eliminado");
            }
        });

        KeyStroke ctrlE = KeyStroke.getKeyStroke(KeyEvent.VK_E, KeyEvent.CTRL_DOWN_MASK);
        vista.getRootPane().registerKeyboardAction(e -> exportarCSV(), ctrlE, JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void guardarContacto() {
        String nombre = vista.txtNombre.getText().trim();
        String telefono = vista.txtTelefono.getText().trim();
        String correo = vista.txtCorreo.getText().trim();

        if (nombre.isEmpty() || telefono.isEmpty()) {
            mostrarNotificacion("Por favor, llena los campos obligatorios");
            return;
        }

        new Thread(() -> {
            boolean existe = false;
            synchronized (lockEdicion) {
                for (int i = 0; i < vista.modeloTabla.getRowCount(); i++) {
                    if (vista.modeloTabla.getValueAt(i, 0).toString().equalsIgnoreCase(nombre)) {
                        existe = true;
                        break;
                    }
                }
            }

            final boolean yaExiste = existe;

            SwingUtilities.invokeLater(() -> {
                if (yaExiste) {
                    logger.warn("Intento de guardar contacto duplicado: {}", nombre);
                    mostrarNotificacion("El contacto ya existe. Intenta con otro.");
                } else {
                    synchronized (lockEdicion) {
                        vista.modeloTabla.addRow(new Object[]{nombre, telefono, correo});
                    }
                    vista.txtNombre.setText("");
                    vista.txtTelefono.setText("");
                    vista.txtCorreo.setText("");
                    logger.info("Nuevo contacto guardado: {} ({})", nombre, telefono);
                    mostrarNotificacion("Contacto guardado con éxito");
                }
            });
        }).start();
    }

    private void editarContacto() {
        int filaVista = vista.tablaContactos.getSelectedRow();
        if (filaVista < 0) {
            mostrarNotificacion("Selecciona un contacto de la tabla para editar");
            return;
        }

        int filaModelo = vista.tablaContactos.convertRowIndexToModel(filaVista);
        String nombre = vista.txtNombre.getText().trim();
        String telefono = vista.txtTelefono.getText().trim();
        String correo = vista.txtCorreo.getText().trim();

        if (nombre.isEmpty() || telefono.isEmpty()) {
            mostrarNotificacion("Nombre y teléfono no pueden estar vacíos");
            return;
        }

        new Thread(() -> {
            if (!bloqueoEdicion.tryLock()) {
                mostrarNotificacion("El contacto está en edición, espera un momento...");
                return;
            }

            try {
                synchronized (lockEdicion) {
                    Thread.sleep(300);
                    SwingUtilities.invokeLater(() -> {
                        vista.modeloTabla.setValueAt(nombre, filaModelo, 0);
                        vista.modeloTabla.setValueAt(telefono, filaModelo, 1);
                        vista.modeloTabla.setValueAt(correo, filaModelo, 2);
                        vista.txtNombre.setText("");
                        vista.txtTelefono.setText("");
                        vista.txtCorreo.setText("");
                    });
                }
                logger.info("Contacto actualizado: {}", nombre);
                mostrarNotificacion("Contacto actualizado con éxito");
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } finally {
                bloqueoEdicion.unlock();
            }
        }).start();
    }

    // =========================================================================
    // REQUERIMIENTO 3a: Serialización y exportación de contactos a JSON
    // =========================================================================
    private void exportarJSON() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Guardar contactos en formato JSON");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Archivos JSON (*.json)", "json"));
        fileChooser.setSelectedFile(new File("contactos.json"));

        if (fileChooser.showSaveDialog(vista) == JFileChooser.APPROVE_OPTION) {
            File archivo = fileChooser.getSelectedFile();
            if (!archivo.getName().toLowerCase().endsWith(".json")) {
                archivo = new File(archivo.getAbsolutePath() + ".json");
            }
            final File archivoDestino = archivo;

            new Thread(() -> {
                synchronized (lockArchivo) {
                    try {
                        SwingUtilities.invokeLater(() -> vista.progressBar.setValue(40));
                        List<Contacto> listaContactos = new ArrayList<>();
                        synchronized (lockEdicion) {
                            for (int i = 0; i < vista.modeloTabla.getRowCount(); i++) {
                                String nom = vista.modeloTabla.getValueAt(i, 0).toString();
                                String tel = vista.modeloTabla.getValueAt(i, 1).toString();
                                String mail = vista.modeloTabla.getValueAt(i, 2).toString();
                                listaContactos.add(new Contacto(nom, tel, mail));
                            }
                        }

                        objectMapper.writeValue(archivoDestino, listaContactos);
                        SwingUtilities.invokeLater(() -> vista.progressBar.setValue(100));
                        Thread.sleep(250);
                        SwingUtilities.invokeLater(() -> vista.progressBar.setValue(0));

                        logger.info("Exportación JSON exitosa: {} contactos guardados en {}", listaContactos.size(), archivoDestino.getAbsolutePath());
                        mostrarNotificacion("Exportación JSON completada (" + listaContactos.size() + " contactos)");
                    } catch (Exception ex) {
                        SwingUtilities.invokeLater(() -> vista.progressBar.setValue(0));
                        logger.error("Error al serializar y exportar archivo JSON", ex);
                        mostrarNotificacion("Error al exportar JSON: " + ex.getMessage());
                    }
                }
            }).start();
        }
    }

    // =========================================================================
    // REQUERIMIENTO 3b: Importación y deserialización desde archivo JSON externo
    // =========================================================================
    private void importarJSON() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Seleccionar archivo JSON de contactos");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Archivos JSON (*.json)", "json"));

        if (fileChooser.showOpenDialog(vista) == JFileChooser.APPROVE_OPTION) {
            final File archivoOrigen = fileChooser.getSelectedFile();

            new Thread(() -> {
                synchronized (lockArchivo) {
                    try {
                        SwingUtilities.invokeLater(() -> vista.progressBar.setValue(40));
                        List<Contacto> contactosImportados = objectMapper.readValue(
                                archivoOrigen,
                                new TypeReference<List<Contacto>>() {}
                        );

                        SwingUtilities.invokeLater(() -> {
                            synchronized (lockEdicion) {
                                vista.modeloTabla.setRowCount(0);
                                for (Contacto c : contactosImportados) {
                                    vista.modeloTabla.addRow(new Object[]{
                                            c.getNombre(),
                                            c.getTelefono(),
                                            c.getEmail()
                                    });
                                }
                            }
                            vista.progressBar.setValue(100);
                        });

                        Thread.sleep(250);
                        SwingUtilities.invokeLater(() -> vista.progressBar.setValue(0));

                        logger.info("Importación JSON exitosa desde {}: {} contactos cargados", archivoOrigen.getName(), contactosImportados.size());
                        mostrarNotificacion("Se importaron " + contactosImportados.size() + " contactos desde JSON");
                    } catch (Exception ex) {
                        SwingUtilities.invokeLater(() -> vista.progressBar.setValue(0));
                        logger.error("Error al deserializar archivo JSON externo: {}", archivoOrigen.getName(), ex);
                        mostrarNotificacion("Error al leer el archivo JSON");
                    }
                }
            }).start();
        }
    }

    private void exportarCSV() {
        new Thread(() -> {
            synchronized (lockArchivo) {
                for (int i = 0; i <= 100; i += 20) {
                    final int progreso = i;
                    SwingUtilities.invokeLater(() -> vista.progressBar.setValue(progreso));
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }

                try (FileWriter fw = new FileWriter("contactos.csv")) {
                    StringBuilder datosCSV = new StringBuilder();
                    synchronized (lockEdicion) {
                        int filas = vista.modeloTabla.getRowCount();
                        for (int i = 0; i < filas; i++) {
                            datosCSV.append(vista.modeloTabla.getValueAt(i, 0)).append(",")
                                    .append(vista.modeloTabla.getValueAt(i, 1)).append(",")
                                    .append(vista.modeloTabla.getValueAt(i, 2)).append("\n");
                        }
                    }

                    fw.write(datosCSV.toString());
                    SwingUtilities.invokeLater(() -> vista.progressBar.setValue(0));
                    logger.info("Exportación CSV completada en contactos.csv");
                    mostrarNotificacion("Exportación CSV completada");
                } catch (IOException ex) {
                    logger.error("Error al exportar el archivo CSV", ex);
                    mostrarNotificacion("Error al exportar el archivo CSV");
                }
            }
        }).start();
    }

    private void mostrarNotificacion(String mensaje) {
        new Thread(() -> {
            SwingUtilities.invokeLater(() -> vista.lblNotificacion.setText(mensaje));
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            SwingUtilities.invokeLater(() -> {
                if (vista.lblNotificacion.getText().equals(mensaje)) {
                    vista.lblNotificacion.setText(" ");
                }
            });
        }).start();
    }
}