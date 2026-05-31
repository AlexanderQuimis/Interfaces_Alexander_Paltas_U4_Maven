package controlador;

import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.io.FileWriter;
import javax.swing.SwingWorker;
import vista.ventana;
import modelo.*;
import javax.swing.SwingUtilities;
import javax.swing.table.TableRowSorter;
import javax.swing.JFileChooser;
import java.io.File;

//Definición de la clase logica_ventana que implementa tres interfaces para manejar eventos.
public class logica_ventana implements ActionListener, ListSelectionListener, ItemListener {
    
	private ventana delegado; // Referencia a la ventana principal que contiene la GUI.
	private String nombres, email, telefono, categoria=""; // Variables para almacenar datos del contacto.
	private persona persona; // Objeto de tipo persona, que representa un contacto.
	private List<persona> contactos; // Lista de objetos persona que representa todos los contactos.
	private boolean favorito = false; // Booleano que indica si un contacto es favorito.
        private final Object bloqueoExportacion = new Object();
        private final Object bloqueoContactos = new Object();

        private boolean editando = false;
	// Constructor que inicializa la clase y configura los escuchadores de eventos para los componentes de la GUI.
           private void mostrarNotificacion(String mensaje) {

            SwingUtilities.invokeLater(new Runnable() {

                @Override
                public void run() {

                    JOptionPane.showMessageDialog(
                        delegado,
                        mensaje
                    );
                }
            });
        }
	public logica_ventana(ventana delegado) {
		  // Asigna la ventana recibida como parámetro a la variable de instancia delegado.
	    this.delegado = delegado;
	    // Carga los contactos almacenados al inicializar.
	    cargarContactosRegistrados(); 
	    // Registra los ActionListener para los botones de la GUI.
	    this.delegado.btn_add.addActionListener(this);
	    this.delegado.btn_eliminar.addActionListener(this);
	    this.delegado.btn_modificar.addActionListener(this);
	    // Registra los ListSelectionListener para la lista de contactos.
            this.delegado.tabla.getSelectionModel().addListSelectionListener(this);
	    // Registra los ItemListener para el JComboBox de categoría y el JCheckBox de favoritos.
	    this.delegado.cmb_categoria.addItemListener(this);
	    this.delegado.chb_favorito.addItemListener(this);
            this.delegado.btn_exportar.addActionListener(this);
            
            this.delegado.btn_exportarJson.addActionListener(this);
            this.delegado.btn_importarJson.addActionListener(this);
	}

	// Método privado para inicializar las variables con los valores ingresados en la GUI.
	private void incializacionCampos() {
		// Obtiene el texto ingresado en los campos de nombres, email y teléfono de la GUI.
		nombres = delegado.txt_nombres.getText();
		email = delegado.txt_email.getText();
		telefono = delegado.txt_telefono.getText();
	}

	// Método privado para cargar los contactos almacenados desde un archivo.
	private void cargarContactosRegistrados() {

            try {

                contactos = new personaDAO(new persona()).leerArchivo();

                SwingUtilities.invokeLater(() -> {

                    delegado.tabla.clearSelection();

                    delegado.modeloTabla.setRowCount(0);

                    for (persona contacto : contactos) {

                        delegado.modeloTabla.addRow(new Object[]{
                            contacto.getNombre(),
                            contacto.getTelefono(),
                            contacto.getEmail(),
                            contacto.getCategoria(),
                            contacto.isFavorito()
                        });
                    }

                    delegado.sorter = new TableRowSorter<>(delegado.modeloTabla);
                    delegado.tabla.setRowSorter(delegado.sorter);
                });

            } catch (IOException e) {

                JOptionPane.showMessageDialog(
                    delegado,
                    "Existen problemas al cargar todos los contactos"
                );
            }
        }


	// Método privado para limpiar los campos de entrada en la GUI y reiniciar variables.
	private void limpiarCampos() {
		// Limpia los campos de nombres, email y teléfono en la GUI.
	    delegado.txt_nombres.setText("");
	    delegado.txt_telefono.setText("");
	    delegado.txt_email.setText("");
	    // Reinicia las variables de categoría y favorito.
	    categoria = "";
	    favorito = false;
	    // Desmarca la casilla de favorito y establece la categoría por defecto.
	    delegado.chb_favorito.setSelected(favorito);
	    delegado.cmb_categoria.setSelectedIndex(0);
	    // Reinicia las variables con los valores actuales de la GUI.
	    incializacionCampos();
	    // Recarga los contactos en la lista de contactos de la GUI.
	    cargarContactosRegistrados();
	}

	// Método que maneja los eventos de acción (clic) en los botones.
	@Override
	public void actionPerformed(ActionEvent e) {
		incializacionCampos(); // Inicializa las variables con los valores actuales de la GUI.
        if (e.getSource() == delegado.btn_add) {

            if ((!nombres.equals("")) && (!telefono.equals("")) && (!email.equals(""))) {

                if ((!categoria.equals("Elija una Categoria")) && (!categoria.equals(""))) {
                    SwingWorker<Boolean, Void> worker = new SwingWorker<Boolean, Void>() {
                        @Override
                        protected Boolean doInBackground() throws Exception {
                            // Validación en segundo plano
                            return contactoExiste(nombres, telefono, email);
                }
                @Override
                protected void done() {
                    try {
                        boolean existe = get();
                        if (existe) {

                            JOptionPane.showMessageDialog(
                                delegado,
                                "El contacto ya está registrado"
                            );
                        } else {

                            persona = new persona(
                                nombres,
                                telefono,
                                email,
                                categoria,
                                favorito
                            );
                            new personaDAO(persona).escribirArchivo();

                            limpiarCampos();

                            mostrarNotificacion(
                                
                                "Contacto registrado correctamente"
                            );
                        }
                    } catch (Exception ex) {

                        ex.printStackTrace();

                    }
                }
            };

            worker.execute();

            } else {

                mostrarNotificacion(
                    "Elija una Categoria!!!"
                );
            }

            } else {

                mostrarNotificacion(
                    "Todos los campos deben ser llenados!!!"
                );
            }
        }else if (e.getSource() == delegado.btn_eliminar) {

            Thread hiloEliminar = new Thread(() -> {

                synchronized (bloqueoContactos) {

                    try {

                        int filaVista = delegado.tabla.getSelectedRow();

                        if (filaVista == -1) {

                            mostrarNotificacion(
                                "Seleccione un contacto"
                            );

                            return;
                        }

                        int filaModelo =
                            delegado.tabla.convertRowIndexToModel(filaVista);

                        contactos.remove(filaModelo);

                        new personaDAO(new persona())
                            .sobrescribirArchivo(contactos);

                        SwingUtilities.invokeLater(() -> {

                            cargarContactosRegistrados();

                            limpiarCampos();

                            mostrarNotificacion(
                                "Contacto eliminado correctamente"
                            );
                        });

                    } catch (Exception ex) {

                        ex.printStackTrace();
                    }
                }
            });

            hiloEliminar.start();
            }else if (e.getSource() == delegado.btn_modificar) {

            synchronized (bloqueoContactos) {
                    if (editando) {
                        mostrarNotificacion(
                            "Otro usuario está editando un contacto"
                        );
                        return;
                    }
                    editando = true;
                }
            Thread hiloModificar = new Thread(() -> {

                try {

                    int filaVista = delegado.tabla.getSelectedRow();

                    if (filaVista == -1) {

                        mostrarNotificacion(
                            "Seleccione un contacto"
                        );

                        return;
                    }

                    int filaModelo =
                        delegado.tabla.convertRowIndexToModel(filaVista);

                    synchronized (bloqueoContactos) {

                        persona contacto = contactos.get(filaModelo);

                        contacto.setNombre(nombres);
                        contacto.setTelefono(telefono);
                        contacto.setEmail(email);
                        contacto.setCategoria(categoria);
                        contacto.setFavorito(favorito);

                        new personaDAO(contacto)
                            .sobrescribirArchivo(contactos);
                    }

                    SwingUtilities.invokeLater(() -> {

                        cargarContactosRegistrados();

                        mostrarNotificacion(
                            "Contacto modificado correctamente"
                        );
                    });

                } catch (Exception ex) {

                    ex.printStackTrace();

                } finally {

                    synchronized (bloqueoContactos) {
                        editando = false;
                    }
                }
            });

            hiloModificar.start();
            }else if (e.getSource() == delegado.btn_exportar) {
            exportarCSV();
        }
        else if (e.getSource() == delegado.btn_exportarJson) {

            JsonDAO jsonDAO = new JsonDAO();

            try {

                jsonDAO.exportarJSON(contactos);

                mostrarNotificacion(
                    "Contactos exportados a JSON"
                );

            } catch (Exception ex) {

                ex.printStackTrace();

                mostrarNotificacion(
                    "Error al exportar JSON"
                );
            }
        }
        else if (e.getSource() == delegado.btn_importarJson) {

            JFileChooser selector =
                    new JFileChooser();

            int resultado =
                    selector.showOpenDialog(delegado);

            if (resultado ==
                    JFileChooser.APPROVE_OPTION) {

                File archivo =
                        selector.getSelectedFile();

                importarDesdeJson(archivo);
            }
        }
}

	// Método que maneja los eventos de selección en la lista de contactos.
@Override
        public void valueChanged(ListSelectionEvent e) {

            if (e.getValueIsAdjusting()) {
                return;
            }

            int filaVista = delegado.tabla.getSelectedRow();

            if (filaVista < 0) {
                return;
            }

            try {

                int filaModelo =
                    delegado.tabla.convertRowIndexToModel(filaVista);

                if (filaModelo >= contactos.size()) {
                    return;
                }

                cargarContacto(filaModelo);

            } catch (Exception ex) {

                System.out.println("Actualizando tabla...");
            }
        }

            
        private void exportarCSV() {
               if (contactos == null || contactos.isEmpty()) {
                mostrarNotificacion("No hay contactos para exportar");
                return;
            }   
            SwingWorker<Void, Integer> worker = new SwingWorker<Void, Integer>() {
                @Override
            protected Void doInBackground() throws Exception {

                synchronized (bloqueoExportacion) {

                    FileWriter writer = new FileWriter("contactos.csv");

                    int total = contactos.size();

                    delegado.progressBar.setMaximum(total);
                    delegado.progressBar.setValue(0);

                    writer.write("Nombre,Telefono,Email,Categoria,Favorito\n");

                    for (int i = 0; i < total; i++) {

                        persona p = contactos.get(i);

                        writer.write(
                            p.getNombre() + "," +
                            p.getTelefono() + "," +
                            p.getEmail() + "," +
                            p.getCategoria() + "," +
                            p.isFavorito() + "\n"
                        );

                        publish(i + 1);

                        Thread.sleep(100);
                    }

                    writer.close();
                }

                return null;
            }
                @Override
                protected void process(List<Integer> chunks) {
                    int valor = chunks.get(chunks.size() - 1);
                    delegado.progressBar.setValue(valor);
                }

                @Override
                protected void done() {
                    mostrarNotificacion("Exportación completada");
                }
            };

            worker.execute();
        }
        
        private void importarDesdeJson(File archivo) {

            SwingWorker<Void, Void> worker =
                    new SwingWorker<Void, Void>() {

                @Override
                protected Void doInBackground()
                        throws Exception {

                    JsonDAO jsonDAO =
                            new JsonDAO();

                    contactos =
                            jsonDAO.importarJSON(archivo);

                    return null;
                }

                @Override
                protected void done() {

                    try {

                        get();

                        delegado.modeloTabla.setRowCount(0);

                        for (persona p : contactos) {

                            delegado.modeloTabla.addRow(
                                new Object[]{

                                    p.getNombre(),
                                    p.getTelefono(),
                                    p.getEmail(),
                                    p.getCategoria(),
                                    p.isFavorito()
                                }
                            );
                        }

                        mostrarNotificacion(
                            "Contactos importados correctamente"
                        );

                    } catch (Exception ex) {

                        ex.printStackTrace();

                        mostrarNotificacion(
                            "Error al importar JSON"
                        );
                    }
                }
            };

            worker.execute();
        }

	// Método privado para cargar los datos del contacto seleccionado en los campos de la GUI.
	private void cargarContacto(int index) {
		// Establece el nombre del contacto en el campo de texto de nombres.
	    delegado.txt_nombres.setText(contactos.get(index).getNombre());
	    // Establece el teléfono del contacto en el campo de texto de teléfono.
	    delegado.txt_telefono.setText(contactos.get(index).getTelefono());
	    // Establece el correo electrónico del contacto en el campo de texto de correo electrónico.
	    delegado.txt_email.setText(contactos.get(index).getEmail());
	    // Establece el estado de favorito del contacto en el JCheckBox de favorito.
	    delegado.chb_favorito.setSelected(contactos.get(index).isFavorito());
	    // Establece la categoría del contacto en el JComboBox de categoría.
	    delegado.cmb_categoria.setSelectedItem(contactos.get(index).getCategoria());
	}
        
        private boolean contactoExiste(String nombre, String telefono, String email) {

            for (persona p : contactos) {

                if (
                    p.getNombre().equalsIgnoreCase(nombre) ||
                    p.getTelefono().equalsIgnoreCase(telefono) ||
                    p.getEmail().equalsIgnoreCase(email)
                ) {
                    return true;
                }
            }

            return false;
} 

	// Método que maneja los eventos de cambio de estado en los componentes cmb_categoria y chb_favorito.
	@Override
        public void itemStateChanged(ItemEvent e) {

            if (e.getSource() == delegado.cmb_categoria) {

                Object selected = delegado.cmb_categoria.getSelectedItem();

                if (selected == null) return;

                categoria = selected.toString(); // 🔥 aquí guardas bien la variable

            } else if (e.getSource() == delegado.chb_favorito) {

                favorito = delegado.chb_favorito.isSelected();
            }
        }
}