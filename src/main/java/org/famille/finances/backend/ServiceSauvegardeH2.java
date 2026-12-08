package org.famille.finances.backend;

import io.agroal.api.AgroalDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.persistence.Cache;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

@ApplicationScoped
public class ServiceSauvegardeH2 {

    public static final String FINANCES_FAMILLE_ROOT = ".finances-famille";
    public static final String SAUVEGARDE_FINANCES = "sauvegarde-finances";
    public static final String EXTENSION_BASE_SQL = ".sql";
    public static final String EXTENSION_SQL = "*" + EXTENSION_BASE_SQL;
    public static final String FICHIER_SQL_DEFAUT = SAUVEGARDE_FINANCES + EXTENSION_BASE_SQL;
    public static final String MESSAGE_FICHIER_SQL = "Fichiers SQL (*.sql)";
    public static final String ARCHIVES_ZIP_ZIP = "Archives ZIP (*.zip)";
    public static final String EXTENSION_BASE_ZIP = ".zip";
    public static final String EXTENSION_ZIP = "*" + EXTENSION_BASE_ZIP;
    public static final String SAUVEGARDE_FINANCES_ZIP = SAUVEGARDE_FINANCES + EXTENSION_BASE_ZIP;
    private final AgroalDataSource dataSource;
    private final EntityManager em;
    private final EntityManagerFactory emf;

    public ServiceSauvegardeH2(final AgroalDataSource dataSource, final EntityManager em,
                               final EntityManagerFactory emf) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource ne doit pas être null");
        this.em = em;
        this.emf = emf;
    }

    public Path exporterBackupZip(final Path fichierZipCible) throws SQLException, IOException {
        Objects.requireNonNull(fichierZipCible, "fichierZipCible ne doit pas être null");

        final Path normalise = fichierZipCible.toAbsolutePath().normalize();
        final Path dossierParent = normalise.getParent();
        if (dossierParent != null) {
            Files.createDirectories(dossierParent);
        }

        final String cheminZip = normalise.toString().replace("'", "''");
        final String sql = "BACKUP TO '" + cheminZip + "'";

        try (final Connection conn = dataSource.getConnection();
             final Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }

        return normalise;
    }

    public Path exporterScriptSql(final Path fichierSqlCible) throws SQLException, IOException {
        Objects.requireNonNull(fichierSqlCible, "fichierSqlCible ne doit pas être null");

        final Path normalise = fichierSqlCible.toAbsolutePath().normalize();
        final Path dossierParent = normalise.getParent();
        if (dossierParent != null) {
            Files.createDirectories(dossierParent);
        }

        final String cheminSql = normalise.toString().replace("'", "''");
        final String sql = "SCRIPT TO '" + cheminSql + "'";

        try (final Connection conn = dataSource.getConnection();
             final Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }

        return normalise;
    }

    @ActivateRequestContext
    public void importerScriptSql(final Path fichierSql) throws SQLException {
        Objects.requireNonNull(fichierSql, "fichierSql ne doit pas être null");

        final Path normalise = fichierSql.toAbsolutePath().normalize();
        if (!Files.isRegularFile(normalise)) {
            throw new IllegalArgumentException("Fichier SQL introuvable : " + normalise);
        }

        final String cheminSql = normalise.toString().replace("'", "''");
        final String sql = "RUNSCRIPT FROM '" + cheminSql + "'";

        try (final Connection conn = dataSource.getConnection();
             final Statement stmt = conn.createStatement()) {
            stmt.execute("DROP ALL OBJECTS");
            stmt.execute(sql);
        }
        em.clear();
        final Cache cache = emf.getCache();
        if (cache != null) {
            cache.evictAll();
        }
    }

    public Path construireCheminSql(final File fichierChoisi, final Path dossierRepli) {
        final Path normalise = fichierChoisi.toPath().toAbsolutePath().normalize();
        final Path parent = normalise.getParent() != null ? normalise.getParent() : dossierRepli;
        final String nom = normalise.getFileName().toString();
        final int idxPoint = nom.lastIndexOf('.');
        final String baseSansExtension = idxPoint > 0 ? nom.substring(0, idxPoint) : nom;
        final String nomPropre =
                baseSansExtension.isBlank() ? SAUVEGARDE_FINANCES : baseSansExtension.trim();
        return parent.resolve(nomPropre + ".sql");
    }


    public Path construireCheminZip(final File fichierChoisi, final Path dossierRepli) {
        final Path normalise = fichierChoisi.toPath().toAbsolutePath().normalize();
        final Path parent = normalise.getParent() != null ? normalise.getParent() : dossierRepli;
        final String nom = normalise.getFileName().toString();
        final int idxPoint = nom.lastIndexOf('.');
        final String baseSansExtension = idxPoint > 0 ? nom.substring(0, idxPoint) : nom;
        final String nomPropre =
                baseSansExtension.isBlank() ? SAUVEGARDE_FINANCES : baseSansExtension.trim();
        return parent.resolve(nomPropre + ".zip");
    }
}