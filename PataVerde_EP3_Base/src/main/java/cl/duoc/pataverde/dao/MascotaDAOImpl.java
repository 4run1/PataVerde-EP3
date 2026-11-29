
package cl.duoc.pataverde.dao;

import cl.duoc.pataverde.conexion.ConexionBD;
import cl.duoc.pataverde.model.Gato;
import cl.duoc.pataverde.model.Mascota;
import cl.duoc.pataverde.model.Perro;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class MascotaDAOImpl implements MascotaDAO {

    @Override
    public List<Mascota> obtenerTodos() throws PersistenciaException {

        List<Mascota> mascotas = new ArrayList<>();

        String sql = """
                SELECT m.id, t.descripcion AS tipo, m.nombre,
                       m.edad, m.peso, m.raza, m.vacunado,
                       m.disponible_adopcion, m.vive_exterior
                FROM mascota m
                INNER JOIN tipo_mascota t
                    ON m.id_tipo = t.id_tipo
                ORDER BY m.id
                """;

        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {

            while (resultado.next()) {

                int id = resultado.getInt("id");
                String tipo = resultado.getString("tipo");
                String nombre = resultado.getString("nombre");
                int edad = resultado.getInt("edad");
                double peso = resultado.getDouble("peso");

                Mascota mascota;

                if (Perro.TIPO.equals(tipo)) {

                    mascota = new Perro(
                            nombre,
                            edad,
                            peso,
                            resultado.getString("raza"),
                            resultado.getBoolean("vacunado"),
                            resultado.getBoolean("disponible_adopcion")
                    );

                } else if (Gato.TIPO.equals(tipo)) {

                    mascota = new Gato(
                            nombre,
                            edad,
                            peso,
                            resultado.getBoolean("vive_exterior")
                    );

                } else {
                    throw new SQLException("Tipo de mascota desconocido: " + tipo);
                }

                mascota.setId(id);
                mascotas.add(mascota);
            }

            return mascotas;

        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No fue posible obtener las mascotas: " + e.getMessage(), e
            );
        }
    }

    @Override
    public void insertar(Mascota mascota) throws PersistenciaException {

        String sql = """
                INSERT INTO mascota (
                    id_tipo, nombre, edad, peso, raza,
                    vacunado, disponible_adopcion, vive_exterior
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            configurarDatos(sentencia, mascota);

            sentencia.executeUpdate();

        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No fue posible registrar la mascota: " + e.getMessage(), e
            );
        }
    }

    @Override
    public void actualizar(Mascota mascota) throws PersistenciaException {

        String sql = """
                UPDATE mascota
                SET id_tipo = ?, nombre = ?, edad = ?, peso = ?,
                    raza = ?, vacunado = ?, disponible_adopcion = ?,
                    vive_exterior = ?
                WHERE id = ?
                """;

        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            configurarDatos(sentencia, mascota);
            sentencia.setInt(9, mascota.getId());

            int filas = sentencia.executeUpdate();

            if (filas == 0) {
                throw new PersistenciaException(
                        "No se encontró la mascota que intentas actualizar."
                );
            }

        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No fue posible actualizar la mascota: " + e.getMessage(), e
            );
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {

        String sql = "DELETE FROM mascota WHERE id = ?";

        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            sentencia.setInt(1, id);

            int filas = sentencia.executeUpdate();

            if (filas == 0) {
                throw new PersistenciaException(
                        "No se encontró la mascota que intentas eliminar."
                );
            }

        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No fue posible eliminar la mascota: " + e.getMessage(), e
            );
        }
    }

    /**
     * Configura los parámetros comunes y específicos de cada tipo de mascota.
     */
    private void configurarDatos(PreparedStatement sentencia, Mascota mascota)
            throws SQLException, PersistenciaException {

        sentencia.setInt(1, obtenerIdTipo(mascota));
        sentencia.setString(2, mascota.getNombre());
        sentencia.setInt(3, mascota.getEdad());
        sentencia.setDouble(4, mascota.getPeso());

        if (mascota instanceof Perro perro) {

            sentencia.setString(5, perro.getRaza());
            sentencia.setInt(6, perro.isVacunado() ? 1 : 0);
            sentencia.setInt(7, perro.isDisponibleAdopcion() ? 1 : 0);
            sentencia.setNull(8, Types.INTEGER);

        } else if (mascota instanceof Gato gato) {

            sentencia.setNull(5, Types.VARCHAR);
            sentencia.setNull(6, Types.INTEGER);
            sentencia.setNull(7, Types.INTEGER);
            sentencia.setInt(8, gato.isViveExterior() ? 1 : 0);

        } else {
            throw new PersistenciaException(
                    "El tipo de mascota no es válido."
            );
        }
    }

    /**
     * Obtiene el identificador del tipo registrado en la tabla tipo_mascota.
     */
    private int obtenerIdTipo(Mascota mascota) throws PersistenciaException {

        if (mascota instanceof Perro) {
            return 1;
        }

        if (mascota instanceof Gato) {
            return 2;
        }

        throw new PersistenciaException(
                "No se reconoce el tipo de mascota."
        );
    }
}
