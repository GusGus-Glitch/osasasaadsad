package cl.duoc.viviendas.repository;

import cl.duoc.viviendas.model.Casa;
import cl.duoc.viviendas.model.Departamento;
import cl.duoc.viviendas.model.Vivienda;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// CAMBIO (SQL): esta clase se reescribió completa. Antes leía y escribía archivos JSON con Gson;
// ahora se conecta por JDBC a la base de datos MySQL/MariaDB que corre en XAMPP.
// Ya no trabaja con listas completas, sino con una operación por acción: listar, insertar y eliminar.
public class ViviendaRepository {

    // CAMBIO: la conexión la entrega la clase Conexion; el repositorio ya no guarda la URL, el usuario ni la clave
    private final Conexion conexionBD = new Conexion();

    public ViviendaRepository() {
    }

    // CAMBIO (SQL): reemplaza a leerDepartamentos() y leerCasas().
    // Con un solo SELECT y dos LEFT JOIN se traen las viviendas de ambos tipos en una sola lista.
    // Las columnas de la tabla que no corresponde al tipo (por ejemplo piso en una casa) vienen vacías.
    public List<Vivienda> listar() {
        List<Vivienda> viviendas = new ArrayList<>();
        String sql = "SELECT v.codigo, v.tipo, v.superficie, v.habitaciones, "
                + "d.piso, d.gasto_comun_al_dia, d.estacionamiento_asignado, c.tiene_patio "
                + "FROM vivienda v "
                + "LEFT JOIN departamento d ON d.codigo = v.codigo "
                + "LEFT JOIN casa c ON c.codigo = v.codigo "
                + "ORDER BY v.codigo";

        // try-with-resources: cierra solo la conexión, la consulta y el resultado al terminar
        try (Connection conexion = conexionBD.getConnection();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {

            while (resultado.next()) {
                String codigo = resultado.getString("codigo");
                String tipo = resultado.getString("tipo");
                double superficie = resultado.getDouble("superficie");
                int habitaciones = resultado.getInt("habitaciones");

                // Cada fila se convierte en un objeto del modelo según su tipo
                if (tipo.equals("Departamento")) {
                    Departamento departamento = new Departamento(codigo, superficie, habitaciones,
                            resultado.getInt("piso"), resultado.getBoolean("gasto_comun_al_dia"));
                    if (resultado.getBoolean("estacionamiento_asignado")) {
                        departamento.asignarEstacionamiento();
                    }
                    viviendas.add(departamento);
                } else {
                    viviendas.add(new Casa(codigo, superficie, habitaciones,
                            resultado.getBoolean("tiene_patio")));
                }
            }
        } catch (SQLException e) {
            throw errorGeneral(e);
        }
        return viviendas;
    }

    // CAMBIO (SQL): reemplaza a guardarDepartamentos() y guardarCasas().
    // Se inserta solo la vivienda nueva (antes se reescribían los dos archivos completos).
    // Son dos INSERT: uno en "vivienda" (datos comunes) y otro en "departamento" o "casa".
    public void insertar(Vivienda vivienda) {
        String sqlVivienda = "INSERT INTO vivienda (codigo, tipo, superficie, habitaciones) VALUES (?, ?, ?, ?)";
        String sqlDepartamento = "INSERT INTO departamento (codigo, piso, gasto_comun_al_dia, "
                + "estacionamiento_asignado) VALUES (?, ?, ?, ?)";
        String sqlCasa = "INSERT INTO casa (codigo, tiene_patio) VALUES (?, ?)";

        try (Connection conexion = conexionBD.getConnection()) {
            // Transacción: los dos INSERT se confirman juntos o no se guarda ninguno
            conexion.setAutoCommit(false);
            try {
                // Los "?" se reemplazan con setString, setDouble, etc. (así se evita la inyección SQL)
                try (PreparedStatement consulta = conexion.prepareStatement(sqlVivienda)) {
                    consulta.setString(1, vivienda.getCodigo());
                    consulta.setString(2, vivienda.getTipo());
                    consulta.setDouble(3, vivienda.getSuperficie());
                    consulta.setInt(4, vivienda.getHabitaciones());
                    consulta.executeUpdate();
                }

                if (vivienda instanceof Departamento) {
                    Departamento departamento = (Departamento) vivienda;
                    try (PreparedStatement consulta = conexion.prepareStatement(sqlDepartamento)) {
                        consulta.setString(1, departamento.getCodigo());
                        consulta.setInt(2, departamento.getPiso());
                        consulta.setBoolean(3, departamento.isGastoComunAlDia());
                        consulta.setBoolean(4, departamento.tieneEstacionamientoAsignado());
                        consulta.executeUpdate();
                    }
                } else if (vivienda instanceof Casa) {
                    Casa casa = (Casa) vivienda;
                    try (PreparedStatement consulta = conexion.prepareStatement(sqlCasa)) {
                        consulta.setString(1, casa.getCodigo());
                        consulta.setBoolean(2, casa.isTienePatio());
                        consulta.executeUpdate();
                    }
                }

                conexion.commit();
            } catch (SQLException e) {
                // Si falla el segundo INSERT se deshace también el primero
                conexion.rollback();
                throw e;
            }
        } catch (SQLException e) {
            // El código es clave primaria: la base de datos rechaza los duplicados (error 1062)
            if (e.getErrorCode() == 1062) {
                throw new RuntimeException("Ya existe una vivienda con el código " + vivienda.getCodigo(), e);
            }
            throw errorGeneral(e);
        }
    }

    // CAMBIO (SQL): se elimina solo la vivienda indicada, buscándola por su código.
    // El ON DELETE CASCADE de las tablas hijas borra automáticamente su fila en "departamento" o "casa".
    public void eliminar(String codigo) {
        String sql = "DELETE FROM vivienda WHERE codigo = ?";
        try (Connection conexion = conexionBD.getConnection();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, codigo);
            consulta.executeUpdate();
        } catch (SQLException e) {
            throw errorGeneral(e);
        }
    }

    // CAMBIO (SQL): convierte el error de SQL en un mensaje comprensible para el área de mensajes.
    // Los errores cuyo SQLState empieza con "08" son de conexión (por ejemplo, MySQL apagado en XAMPP).
    private RuntimeException errorGeneral(SQLException e) {
        String estado = e.getSQLState();
        if (estado != null && estado.startsWith("08")) {
            return new RuntimeException("No se pudo conectar con la base de datos. "
                    + "Revise que MySQL esté iniciado en XAMPP.", e);
        }
        return new RuntimeException(e.getMessage(), e);
    }
}
