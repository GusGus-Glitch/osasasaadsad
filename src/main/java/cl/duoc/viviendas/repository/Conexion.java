package cl.duoc.viviendas.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// CAMBIO: clase nueva, especializada solo en la conexión a la base de datos (como Datasource en BDD Implementada).
// Los datos de conexión están únicamente aquí; el repositorio ya no los conoce.
public class Conexion {

    // XAMPP usa por defecto el puerto 3306, el usuario root y sin contraseña.
    // "adminvivienda" es la base de datos que se crea con el script adminvivienda.sql
    private static final String URL = "jdbc:mysql://localhost:3306/adminvivienda";
    private static final String USUARIO = "root";
    private static final String CLAVE = "";

    public Conexion() {
    }

    // Entrega una conexión nueva cada vez que se llama; quien la pide la cierra (try-with-resources).
    // A diferencia de Datasource, no conecta en el constructor ni imprime el error en la consola:
    // si MySQL está apagado, la SQLException sube hasta el repositorio y se muestra en el área de mensajes.
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, CLAVE);
    }
}
