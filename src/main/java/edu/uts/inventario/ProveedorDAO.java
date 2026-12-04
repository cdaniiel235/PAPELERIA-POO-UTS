package edu.uts.inventario;

import jakarta.persistence.*;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** CRUD de proveedores con JPA y transacciones locales de EclipseLink. */
public class ProveedorDAO implements AutoCloseable {
    private final EntityManagerFactory fabrica = Persistence.createEntityManagerFactory("Papeleria",
            Map.of("jakarta.persistence.jdbc.url", Conexion.url()));

    public List<Proveedor> listar() {
        try (EntityManager em = fabrica.createEntityManager()) {
            return em.createQuery("SELECT p FROM Proveedor p ORDER BY p.codigo", Proveedor.class).getResultList();
        }
    }

    public void guardar(Proveedor proveedor) {
        escribir(em -> {
            if (em.find(Proveedor.class, proveedor.getCodigo()) != null)
                throw new IllegalArgumentException("Ya existe un proveedor con ese código.");
            em.persist(proveedor);
        });
    }

    public void actualizar(Proveedor proveedor) {
        escribir(em -> {
            buscar(em, proveedor.getCodigo());
            em.merge(proveedor);
        });
    }

    public void eliminar(String codigo) { escribir(em -> em.remove(buscar(em, codigo))); }

    private Proveedor buscar(EntityManager em, String codigo) {
        Proveedor p = em.find(Proveedor.class, codigo);
        if (p == null) throw new IllegalArgumentException("El proveedor ya no existe.");
        return p;
    }

    private void escribir(Consumer<EntityManager> operacion) {
        try (EntityManager em = fabrica.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            tx.begin();
            try {
                operacion.accept(em);
                tx.commit();
            } catch (RuntimeException e) {
                if (tx.isActive()) tx.rollback();
                throw e;
            }
        }
    }

    @Override public void close() {
        if (fabrica.isOpen()) fabrica.close();
    }
}
