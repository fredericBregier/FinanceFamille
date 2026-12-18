package org.famille.finances.configuration;

import io.quarkus.logging.Log;
import io.quarkus.runtime.ShutdownEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.famille.finances.backend.ServiceSauvegardeH2;

import java.nio.file.Path;

@ApplicationScoped
public class FermetureSauvegardeObserver {

    private final ServiceSauvegardeH2 serviceSauvegardeH2;

    public FermetureSauvegardeObserver(final ServiceSauvegardeH2 serviceSauvegardeH2) {
        this.serviceSauvegardeH2 = serviceSauvegardeH2;
    }

    void onShutdown(@Observes final ShutdownEvent event) {
        try {
            final Path sauvegarde = serviceSauvegardeH2.sauvegarderAutoZipAvecRotation();
            Log.warnf("Sauvegarde effectuée dans %s", sauvegarde);
        } catch (final Exception ex) {
            Log.errorf(ex, "Erreur durant la sauvegarde automatique");
        }
    }
}