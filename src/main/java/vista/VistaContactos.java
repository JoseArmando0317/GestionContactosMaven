package vista;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;

public class VistaContactos extends JFrame {
    public JTabbedPane tabbedPane = new JTabbedPane();
    public JPanel panelContactos = new JPanel(new BorderLayout());
    public JPanel panelEstadisticas = new JPanel();

    public DefaultTableModel modeloTabla = new DefaultTableModel(new Object[]{"Nombre", "Teléfono", "Email"}, 0);
    public JTable tablaContactos = new JTable(modeloTabla);
    public TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(modeloTabla);

    public JProgressBar progressBar = new JProgressBar();
    public JLabel lblNotificacion = new JLabel(" ", SwingConstants.CENTER);
    public JTextField txtFiltro = new JTextField(15);
    public JButton btnExportar = new JButton("Exportar CSV");
    public JButton btnExportarJson = new JButton("Exportar JSON");
    public JButton btnImportarJson = new JButton("Importar JSON");

    public JPopupMenu popupMenu = new JPopupMenu();
    public JMenuItem menuEliminar = new JMenuItem("Eliminar Contacto");

    public JTextField txtNombre = new JTextField(10);
    public JTextField txtTelefono = new JTextField(10);
    public JTextField txtCorreo = new JTextField(10);
    public JButton btnGuardar = new JButton("Guardar");
    public JButton btnEditar = new JButton("Editar");

    public VistaContactos() {
        setTitle("Gestión de Contactos MVC - Maven");
        setSize(860, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        tablaContactos.setRowSorter(sorter);
        popupMenu.add(menuEliminar);
        tablaContactos.setComponentPopupMenu(popupMenu);

        JPanel panelTop = new JPanel();
        panelTop.add(new JLabel("Filtrar:"));
        panelTop.add(txtFiltro);
        panelTop.add(btnExportar);
        panelTop.add(btnExportarJson);
        panelTop.add(btnImportarJson);

        JPanel panelFormulario = new JPanel();
        panelFormulario.setBorder(BorderFactory.createTitledBorder("Nuevo Contacto"));
        panelFormulario.add(new JLabel("Nombre:"));
        panelFormulario.add(txtNombre);
        panelFormulario.add(new JLabel("Teléfono:"));
        panelFormulario.add(txtTelefono);
        panelFormulario.add(new JLabel("Email:"));
        panelFormulario.add(txtCorreo);
        panelFormulario.add(btnGuardar);
        panelFormulario.add(btnEditar);

        JPanel panelNorte = new JPanel(new GridLayout(2, 1));
        panelNorte.add(panelFormulario);
        panelNorte.add(panelTop);

        lblNotificacion.setForeground(new Color(0, 120, 215));
        lblNotificacion.setFont(new Font("SansSerif", Font.BOLD, 12));
        progressBar.setStringPainted(true);

        JPanel panelSur = new JPanel(new BorderLayout());
        panelSur.add(lblNotificacion, BorderLayout.NORTH);
        panelSur.add(progressBar, BorderLayout.SOUTH);

        panelContactos.add(panelNorte, BorderLayout.NORTH);
        panelContactos.add(new JScrollPane(tablaContactos), BorderLayout.CENTER);
        panelContactos.add(panelSur, BorderLayout.SOUTH);

        tabbedPane.addTab("Contactos", panelContactos);
        tabbedPane.addTab("Estadísticas", panelEstadisticas);

        add(tabbedPane);

        modeloTabla.addRow(new Object[]{"Juan Perez", "0991234567", "juan@test.com"});
        modeloTabla.addRow(new Object[]{"Maria Lopez", "0987654321", "maria@test.com"});
    }
}